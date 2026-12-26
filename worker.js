name: Build 3D model
on:
  push:
    paths: ['captures/*.zip']
  workflow_dispatch:

permissions:
  contents: write

jobs:
  build:
    runs-on: ubuntu-latest
    timeout-minutes: 350
    steps:
      - uses: actions/checkout@v4

      - name: Unpack the newest capture
        run: |
          ZIP=$(ls captures/*.zip | sort | tail -1)
          echo "NAME=$(basename "$ZIP" .zip)" >> "$GITHUB_ENV"
          mkdir -p work/project/images
          unzip -q "$ZIP" -d work/project/images

      - name: Reconstruct with OpenDroneMap
        run: |
          docker run --rm -v "$PWD/work:/datasets" opendronemap/odm \
            --project-path /datasets project \
            --use-3dmesh --feature-quality high --pc-quality medium \
            --mesh-size 300000 --mesh-octree-depth 11 \
            --skip-orthophoto --skip-report

      - name: Keep the raw model as a backup
        uses: actions/upload-artifact@v4
        with:
          name: raw-model
          path: work/project/odm_texturing

      - name: Convert to GLB for the web
        run: |
          mkdir -p out
          OBJ=$(ls work/project/odm_texturing/*.obj | head -1)
          npx --yes obj2gltf@3.2.0 -i "$OBJ" -o "out/$NAME.glb"

      - name: Publish the model
        env:
          GH_TOKEN: ${{ github.token }}
        run: |
          gh release create "$NAME" "out/$NAME.glb" --title "$NAME" --notes "3D model" \
            || gh release upload "$NAME" "out/$NAME.glb" --clobber
