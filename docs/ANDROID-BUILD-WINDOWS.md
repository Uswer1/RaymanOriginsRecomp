# Building the Android app on Windows

This is the sequence used for the build described in the fork's README. It is
long the first time (toolchain downloads) and a few minutes afterwards.

## Requirements

- Windows 10/11, ~35 GB free disk space
- Visual Studio 2022 Build Tools with the C++ workload (clang/CMake/Ninja)
- CMake 3.31+, Ninja, Python 3, Git
- JDK 17
- Android SDK: platform 35, build-tools 35.0.0, and **NDK 28.2.13676358**
- Your own copy of the game, extracted (see the main README: `tools/rayman_god.py`
  for Games-on-Demand containers, or a folder with `default.xex` + `.ipk` files)

Put the extracted game in `private/game` (that folder is git-ignored).

## 1. Recompiled game code and runtime code

Follow the upstream instructions: regenerate the config for your dump if needed
(`docs/ADAPTING-ANOTHER-DUMP.md`), run XenonRecomp, then `rexglue codegen`.
This fills `recomp/ppc` and `rex/generated` — both are local-only.

## 2. Shaders (native renderer)

```powershell
# extract the game's shader binaries into private/native/spirv/work/*.bin
# (upstream tools produce them from the game's bundles)
powershell -NoProfile -ExecutionPolicy Bypass -File tools/native_renderer/build_spirv.ps1
```

The script converts every `*.bin` with XenosRecomp + `hlsl_ubo.py` + `dxc` and
writes `private/native/spirv_ubo/*.spv`. Those `.spv` files are game-derived:
never commit them; the Android app ships them as assets only in a local build.

## 3. Android runtime and APK

1. Apply the patches in `android/rexglue-patches/` to the ReXGlue SDK checkout
   you build against (`git am`), then build ReXGlue for `android-arm64`.
2. Build the native library:
   ```powershell
   cmake --preset android-arm64      # inside rex/
   cmake --build out/build/android-arm64
   ```
3. Build the APK (Gradle 8.12, AGP 8.7.3). The build copies
   `private/native/spirv_ubo/*.spv` and the native libraries into the app:
   ```powershell
   cd android
   gradle assembleDebug
   ```
4. Install and give the app the game data. The app imports it itself:
   **Import game → Xbox 360 dump…** and pick the folder with the `DataNNNN`
   files (or a `.zip`/`.rdpk` pack). It packs the dump on the device into one
   `game.rdpk` inside the app's own storage (1.2 GB instead of 5.5 GB); deleting
   the app removes it again.

## Pitfalls seen while doing this

- **Use the official NDK zip.** An NDK from a third-party install produced
  "Permission denied" for every object file.
- **Antivirus false positives** on the ReXGlue Windows SDK zip are common; build
  ReXGlue from source if the archive gets quarantined.
- **Build-tools 35**: older `buildToolsVersion` pins fail on platform 35.
- The vendored ReXGlue checkout may have text-mode symlinks on Windows; convert
  them to real files or the build fails inside `libmspack`.
- A 64-bit Vulkan 1.1 driver is required at runtime (`minSdk 29`).
