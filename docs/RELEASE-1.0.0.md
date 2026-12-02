# 1.0.0 — second retail dump, on-device import, Mali present pass

This is an unofficial fork of [RaymanOriginsRecomp](https://github.com/XDanfr/RaymanOriginsRecomp)
by BelmanteGu, adapted for Android GPUs where the port's GPU-emulation path cannot
run, and with the configuration to build it for a second retail dump. As with the
original port, an APK runs only the dump it was compiled from.

## What works

- The game runs on the native Vulkan renderer on Mali-G57 (tested on a TECNO LH7n,
  Android 12, 2460x1080) at 60 fps in menus and the first level: correct
  orientation, full-screen picture, correct colours, on-screen controller, audio.
- **Import game → Xbox 360 dump…**: pick your own Games on Demand folder on the
  phone and the app packs it on the device into one deduplicated `game.rdpk`
  (1.32 GB instead of 5.5 GB, about two minutes). It checks that the dump is the
  build this app was made for and says so if it is not.
- Game data lives in the app's storage: uninstalling removes it.
- Materials whose shader did not convert are drawn simplified instead of
  disappearing (**Options → Unknown materials**).

## Requirements

- Your own legally obtained Xbox 360 copy of Rayman Origins, build
  `53533ae1e2017cfbd20d954f0c04452bba915697fc5308271b30c9a02c07b8dd`
  (the app tells you if yours differs).
- Android 10+, arm64, Vulkan 1.1 driver.
- ~1.4 GB free space for the packed game.

## Not included

No game data, no recompiled game code, no APK. Everything derived from the game
is generated locally from your own copy; see `docs/PUBLISHING.md`.
Building from source: `docs/ANDROID-BUILD-WINDOWS.md`; adapting another dump:
`docs/ADAPTING-ANOTHER-DUMP.md`.

## Known limitations

- 35 of 99 shaders convert; affected materials show with the fallback (simplified),
  and a few draw types are still skipped (rare).
- Only tested on one GPU family (Mali-G57) and one device; Adreno is untested.
- The app is tied to the dump it was built for.
