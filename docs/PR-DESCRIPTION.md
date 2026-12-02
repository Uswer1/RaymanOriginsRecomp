# Pull request: a second retail dump, on-device dump import, and a Mali-safe present pass

## What this changes

Three things, all of them found while running the port on a device where the
GPU-emulation path cannot work (Mali-G57: no `vertexPipelineStoresAndAtomics`),
so only the native renderer is available.

### 1. Present pass that works on Mali (and keeps channel order on any GPU)

`vkCmdBlitImage` into a swapchain image leaves it black on Mali-G57, and a
negative-height viewport renders nothing there either. The frame is now
composited by a small fullscreen-shader pass (`present_vs.hlsl`,
`present_ps.hlsl`, embedded as SPIR-V in `vk_renderer.h`), which also carries
the vertical flip and the letterbox.

Two bugs found on the way, worth fixing independently:

- the present pass was created **before** the swapchain format was stored, so it
  used a default `B8G8R8A8` while the images were `R8G8B8A8`; that mismatch is
  what made the colours look swapped (the workaround was a hard-coded
  `.bgra` in the shader, now removed);
- the frame image can be larger than the region the game drew into, so the shader
  samples only that region (`uvScale` through push constants) instead of
  stretching the whole image.

Surface format selection now prefers a plain 32-bit UNORM surface, then sRGB
variants (both sides use the same format, so the conversions cancel), then
10-bit, and only then whatever the driver offers.

### 2. Import the game on the device, and store it in one pack

The Android app could only take a `.zip`/`.rdpk` made on a PC, and game data
lived in `Android/data` — 5.5 GB, left behind after uninstalling.

The launcher now has **Import game → Xbox 360 dump…**: it reads a Games on Demand
dump through the Storage Access Framework, walks the XDVDFS tree, splits IPK
bundles at entry boundaries and writes the deduplicated pack `game.rdpk` in one
streaming pass (`GodDump`, `XdvdFs`, `Ipk`, `RdpkWriter`, `DumpImporter`,
`SafDump`, `SafSource`). It also checks `default.xex` against the build the
recompiled code was made from and tells the player when a dump does not match.

Game data now lives in the app's own files directory: it shows up as app storage,
and uninstalling removes it — no manual cleanup, and no "where do I install"
option to get wrong.

### 3. Material fallback instead of disappearing geometry

When a draw's shader has no SPIR-V, the renderer previously skipped it, so the
object vanished. It now reuses the pipeline this game uses most with the same
vertex stride, so the object is drawn (approximate material, correct position).
The pairs are learned at run time, so only combinations the game actually uses are
substituted. `RAYMAN_FALLBACK=0` restores the old behaviour; the launcher exposes
it as **Options → Unknown materials**.

### 4. Second retail dump support

The port is tied to one `default.xex`, so an APK runs only the dump it was
compiled from — this branch does not change that. What it adds is the
configuration for a second retail build (SHA-256 `53533ae1…b8dd`) under
`dump-53533AE1/`, kept separate from the default so upstream keeps working as-is,
plus the procedure (regenerated jump tables/boundaries/hints, recompilation,
codegen, and the handful of rebased addresses) in
`docs/ADAPTING-ANOTHER-DUMP.md`.

Also here: `gpu_info.txt` diagnostics written next to the app's files (GPU,
Vulkan version, driver, chosen format, extent, transform), renderer stats that
count fallbacks, and a `vkrender` report of skip reasons and per-frame shader
coverage.

## Testing

- Retail dump `53533ae1…b8dd`, extracted: 127 files, 5,935,764,431 bytes,
  `default.xex` hash matches.
- Pack built on the device from the dump: 1,320,385,068 bytes, SHA-256
  `1DF65A0C…00B4B` — identical to the pack the Python tool produces, verified
  byte for byte.
- Import time on the device: ~114 s for 5.96 GB read + 1.32 GB written.
- Device: TECNO LH7n, Mali-G57 MC2, Vulkan 1.1, 2460x1080, Android 12 — 60 fps in
  menus and the first level; colours verified against a reference screenshot.
- A level frame dumped on the device and replayed offline: 117 draws, 0 skipped,
  11 shaders, all with SPIR-V. Forcing the fallback for every draw substituted
  113/117 and kept the scene composition, which is what the fallback is for.
- Uninstalling the app removes the pack (data is in app storage).

## Notes for review

- The present pass is used for every Android surface (it is the only path that
  works on Mali); it is plain Vulkan 1.1 and should behave on Adreno too, but I
  could only test on Mali.
- 35 of the game's 99 shaders convert; the rest crash XenosRecomp with
  `0xC0000409`. That is why the fallback exists. A follow-up could investigate
  those crashes.
- No game code, assets or APK are included in this branch — the ignored paths are
  unchanged, and `dump-53533AE1/` contains only configuration values.
