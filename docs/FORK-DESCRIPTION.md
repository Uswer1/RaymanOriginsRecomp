# Texts for publishing this fork

Each APK is tied to the retail dump it was built from - that is a property of the
port itself (the game code is recompiled from one `default.xex`), not of this
fork. This fork adds the *configuration and procedure* for a second retail dump;
it does not make one app run both.

## GitHub repository description ("About", one field)

```
Unofficial fork of RaymanOriginsRecomp: adds building for a second retail dump (53533ae1) and Android GPUs where the port's GPU emulation cannot run. Imports your own dump on the phone into one 1.2 GB pack; Mali-safe present pass. No game data or APK included.
```

(260 characters.)

## Topics (repository tags)

```
rayman-origins  xbox360  static-recompilation  xenonrecomp  rexglue
android  vulkan  mali  game-port  recompilation
```

## Announcement (short, under 350 characters)

```
Rayman Origins recompilation now runs on Mali Android phones and can be built for a second retail dump. Import your own Xbox 360 dump in the app: it verifies the build and packs 5.5 GB into 1.32 GB inside the app, 60 fps. No game data or APK distributed - build it yourself from your own copy.
```

(293 characters.)

Even shorter:

```
Rayman Origins recompilation runs on Mali Android phones and can be built for a second retail dump. Import your own dump in the app: 5.5 GB becomes 1.32 GB inside the app, 60 fps. No game data or APK distributed - build from source.
```

(232 characters.)

In Russian:

```
Сборка Rayman Origins для Xbox 360 теперь идёт на Mali-телефонах и умеет собираться под вторую розничную сборку. Выберите свой дамп в приложении: 5.5 ГБ сжимаются в 1.32 ГБ внутри приложения, 60 fps. Игровые данные и APK не распространяются — сборка из исходников.
```

(264 characters.)

## "About this fork" (README top section or pinned discussion)

> **This is an unofficial fork of
> [RaymanOriginsRecomp](https://github.com/XDanfr/RaymanOriginsRecomp) by
> BelmanteGu**, adapted for Android GPUs where the port's GPU-emulation path
> cannot run (tested on Mali-G57), with the configuration needed to build it for a
> second retail dump. Upstream is GPL-3.0 and the attribution is kept; this fork
> is not endorsed by the original author.
>
> What is different here:
>
> - **The game data is imported on the phone.** Pick your own Xbox 360 dump in
>   the app and it packs it on the device into one deduplicated `game.rdpk`
>   (1.32 GB instead of 5.5 GB, about two minutes). The app checks the dump's
>   `default.xex` against the build the recompiled code was made from and says so
>   when it does not match.
> - **A Mali-safe present pass.** `vkCmdBlitImage` into a swapchain image and a
>   negative-height viewport both render nothing on Mali-G57, so the frame is
>   composited by a small shader; the channel order follows the surface format
>   instead of a hard-coded swizzle.
> - **Materials that did not convert are drawn simplified** instead of
>   disappearing, with the pairs learned at run time (Options -> Unknown
>   materials).
> - **The game lives in the app's storage**, so uninstalling the app removes it.
> - **A second retail dump can be built**: `dump-53533AE1/` holds its
>   configuration, and the procedure is documented for anyone adding a third one.
>   Each APK still runs only the dump it was compiled from, exactly as upstream.
>
> What it needs: your own legally obtained Xbox 360 copy of Rayman Origins, Android
> 10+ on arm64 with a Vulkan 1.1 driver, and about 1.4 GB of space. For the build
> shipped in this fork's release notes the dump's `default.xex` must be
> `53533ae1e2017cfbd20d954f0c04452bba915697fc5308271b30c9a02c07b8dd`; the app says
> so if it is not.
>
> What it does **not** contain: game data, recompiled game code, or an APK.
> Everything derived from the game is generated locally from your own copy - see
> [docs/PUBLISHING.md](docs/PUBLISHING.md). Build instructions:
> [docs/ANDROID-BUILD-WINDOWS.md](docs/ANDROID-BUILD-WINDOWS.md); building for
> another dump: [docs/ADAPTING-ANOTHER-DUMP.md](docs/ADAPTING-ANOTHER-DUMP.md).
>
> Status: runs at 60 fps in menus and the first level on a TECNO LH7n (Mali-G57
> MC2, 2460x1080), with audio and the on-screen controller; only that one GPU
> family was tested. 35 of the game's 99 shaders convert, which is what the
> material fallback is for.
