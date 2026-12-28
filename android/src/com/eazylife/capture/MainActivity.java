package com.eazylife.capture;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.WindowManager;
import android.webkit.*;
import java.io.OutputStream;

public class MainActivity extends Activity {
  // Same address as GitHub Pages, but the two pages are served from inside the app.
  private static final String HOST = "eazylife-electronics.github.io";
  private static final String BASE = "/3dcameazy/";
  private WebView web;
  private ValueCallback<Uri[]> picker;

  @Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    web = new WebView(this);
    setContentView(web);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setMediaPlaybackRequiresUserGesture(false);
    web.addJavascriptInterface(new Bridge(), "AndroidApp");
    web.setWebViewClient(new WebViewClient() {
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
        Uri u = r.getUrl();
        if (!HOST.equals(u.getHost()) || u.getPath() == null || !u.getPath().startsWith(BASE)) return null;
        String file = u.getPath().substring(BASE.length());
        if (file.isEmpty()) file = "index.html";
        if (file.startsWith("model/")) return model(u);
        if (file.equals("feed")) return fetch("https://github.com/EazyLife-electronics/3dcameazy/releases.atom", "application/atom+xml");
        if (!file.equals("index.html") && !file.equals("crop.html")) return null;
        try { return new WebResourceResponse("text/html", "utf-8", getAssets().open(file)); }
        catch (java.io.IOException e) { return null; }
      }
      public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        if (HOST.equals(r.getUrl().getHost())) return false;
        try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception e) { }
        return true;
      }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public void onPermissionRequest(PermissionRequest r) {
        if (HOST.equals(r.getOrigin().getHost())) r.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
        else r.deny();
      }
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (picker != null) picker.onReceiveValue(null);
        picker = cb;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
        try { startActivityForResult(i, 1); }
        catch (Exception e) { picker = null; return false; }
        return true;
      }
    });
    if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED)
      requestPermissions(new String[]{Manifest.permission.CAMERA}, 2);
    web.loadUrl("https://" + HOST + BASE);
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    if (req != 1 || picker == null) return;
    picker.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
    picker = null;
  }

  @Override public void onBackPressed() {
    new AlertDialog.Builder(this).setMessage("Close the app? Unsaved photos will be lost.")
      .setNegativeButton("Stay", null)
      .setPositiveButton("Close", new DialogInterface.OnClickListener() {
        public void onClick(DialogInterface d, int which) { finish(); }
      }).show();
  }

  // fetches a finished model from this repo's releases (the page itself is not allowed to)
  private WebResourceResponse model(Uri u) {
      java.util.List<String> p = u.getPathSegments();
      String url = "https://github.com/EazyLife-electronics/3dcameazy/releases/download/"
          + Uri.encode(p.get(p.size() - 2)) + "/" + Uri.encode(p.get(p.size() - 1));
    return fetch(url, "model/gltf-binary");
  }

  private WebResourceResponse fetch(String url, String type) {
    try {
      java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
      if (c.getResponseCode() == 200)
        return new WebResourceResponse(type, null, c.getInputStream());
    } catch (Exception e) { }
    return new WebResourceResponse("text/plain", "utf-8", 404, "Not found", null,
        new java.io.ByteArrayInputStream(new byte[0]));
  }

  private class Bridge {
    @JavascriptInterface public String save(String name, String base64) {
      try {
        ContentValues v = new ContentValues();
        v.put("_display_name", name.replaceAll("[^A-Za-z0-9._-]", "-"));
        v.put("mime_type", name.endsWith(".zip") ? "application/zip" : "model/gltf-binary");
        Uri uri = getContentResolver().insert(Uri.parse("content://media/external/downloads"), v);
        OutputStream out = getContentResolver().openOutputStream(uri);
        try { out.write(Base64.decode(base64, Base64.DEFAULT)); } finally { out.close(); }
        return "Saved to your Downloads folder: " + name;
      } catch (Exception e) { return "Could not save: " + e.getMessage(); }
    }
  }
}
