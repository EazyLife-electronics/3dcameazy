# EazyLife 3D Capture

## Setup
1. Create a public repository and add `index.html`.
2. Add file > Create new file, name it `.github/workflows/build3d.yml`, paste in build3d.yml.
3. Settings > Pages > Deploy from a branch > main / root.
4. Create a fine-grained token limited to this repository, with Contents: read and write.

## Use
1. Open the Pages link on your phone and scan the product.
2. Tap Finish, then "Upload and build".
3. In the Actions tab, open the finished run and download the `-3d` artifact (a .glb file).

## Good results
- Matte, textured objects work best. Glossy, clear or plain single-colour items usually fail.
- Keep the object and background still. Do not use a turntable.
- Fill about two thirds of the frame and keep the same distance.

Captured zips are public in a public repository. Never commit your token.
