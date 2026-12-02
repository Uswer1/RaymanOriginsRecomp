# What may be published, and what may not

The upstream project states the rule this fork follows: the repository holds
original code, configuration values (addresses, function boundaries and similar
facts about the executable) and third-party code only. Nothing derived from the
game itself is published.

## Published here

- The port's own source code and this fork's changes to it:
  - the present pass, format handling, GPU diagnostics and the material fallback
    in `tools/native_renderer/`;
  - the Android launcher: importing a Games-on-Demand dump on the device, packing
    it into `game.rdpk` (`GodDump`, `XdvdFs`, `Ipk`, `RdpkWriter`, `DumpImporter`,
    `SafDump`, `SafSource`), the Options screen, credits;
  - shader sources of the present pass (`present_vs.hlsl`, `present_ps.hlsl`);
  - build/adaptation notes in `docs/`.
- `dump-53533AE1/`: configuration values (addresses, boundaries, hints) for the
  retail build this fork was adapted to — facts about an executable, in the same
  form the upstream project publishes its own.

## Not published, ever

- Game data: `default.xex`, `.ipk` bundles, videos, the extracted folder, a packed
  `game.rdpk`.
- The recompiled game code (`recomp/ppc`, `rex/generated`) and the converted
  shaders (`private/native/spirv*`): they are translations of the game's own code.
- **The APK / `librayman.so`.** They contain that translated code, so a built app
  is not distributable; everyone builds their own from their own copy of the game.

## License and attribution

The upstream project is GPL-3.0; this fork keeps that license and the upstream
attribution. The port is by BelmanteGu (`XDanfr/RaymanOriginsRecomp`), built on
ReXGlue and XenonRecomp. This fork's changes are an unofficial adaptation for a
second retail dump and for Android devices where the original GPU-emulation path
cannot run.
