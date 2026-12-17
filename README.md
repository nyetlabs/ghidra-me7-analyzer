# ME7 Ghidra Toolkit

Static analysis for Bosch ME7 flash on the Infineon C166 and C167. A Ghidra
extension maps memory and labels functions from signatures. The `me7tools`
commands do the same match without Ghidra, and they build the label files the
extension imports. This toolkit does not write an image or EEPROM to an ECU.

After a successful import the program is loaded at `0x800000` with the C166
processor. `ME7SetupScript` builds the memory map when the image matches the
expected layout. The ME7 Pattern Namer analyzer then labels signature hits.
`me7probe image.bin` prints that same layout and those same hits with no Ghidra.

The measured layout, reference images, and addresses are in
[docs/me7-memory-map.md](docs/me7-memory-map.md). This tree covers the C166
instruction set on C167 and F27x. `4Z7907551S` is F27x (clears P6.3, does
not clear P4.7), is a needle reference, and is in scope. ST10 is not a
class name.

## Requirements and build

- JDK 21 for Ghidra 12.1.x, JDK 25 for Ghidra 12.2
- Python 3.11+
- Ghidra 12.x
- [keyhana/c166-ghidra-module](https://github.com/keyhana/c166-ghidra-module)
  installed in that Ghidra

```bash
echo "GHIDRA_INSTALL_DIR=/path/to/ghidra" >> ~/.gradle/gradle.properties
make
```

`make` creates `tools/me7tools/.venv`, runs pytest, and writes
`ghidra-extension/dist/ME7Ghidra-<version>-ghidra_<ghidra>.zip`. The venv's
`bin` directory is not on `PATH`.

Call the tools as `tools/me7tools/.venv/bin/me7probe`, or activate the venv.

Install the zip with File > Install Extensions, and install the C166 module
the same way.

`make help` lists the targets.

```bash
make GHIDRA_INSTALL_DIR=download GHIDRA_VERSION=12.2 extension
```

That downloads Ghidra into `build/ghidra/`. Signatures in the installed
extension come from the zip. Edit `patterns/*.yaml`, then rebuild the
extension, before Ghidra sees the change. `me7probe` reads `patterns/` in the
working tree.

Image tests read [ME7Sum](https://github.com/nyetlabs/ME7Sum) `bins/`.
They skip when that directory is missing, so a green `make` does not mean the
images were checked.

If the decompiler fails with an empty `decompile failed:` message, the native
`decompile` binary is not runnable. On macOS clear quarantine and re-import:

```bash
xattr -dr com.apple.quarantine "$GHIDRA_INSTALL_DIR"
```

## Images and projects

Clone siblings into the parent of this repository. Paths below are relative
to this repo.

Required for image tests, and for `me7ghidra` to find a bin by name:

- [ME7Sum](https://github.com/nyetlabs/ME7Sum) at `../ME7Sum`.
  The tools read `../ME7Sum/bins`. Override with `ME7_BINS` or
  `ME7SUM_BINS`.

Required to run `me7ghidra`. Create the directory. It is not a git repo.
`me7ghidra` opens `headless/` inside it. Leave `live/` closed while headless
runs. Ghidra locks a project that is open.

- Ghidra project at `../ghidra-projects/ME7`, or set `ME7_PROJECT`.
  Label and module TSVs, when you have them, go in `data/` under that
  directory.

`GHIDRA_INSTALL_DIR` is required when Ghidra is not under `/usr/local`,
`/opt`, or `$HOME`.

These checkouts are not required to build or test this toolkit:

- [me7-logger](https://github.com/nyetlabs/me7-logger) at `../me7-logger`
- [ME7L](https://github.com/nyetwurk/ME7L) at `../ME7L`
- [ecuxplot](https://github.com/nyetlabs/ecuxplot) at `../ecuxplot`
- [NefMotoOpenSource](https://github.com/NefMoto/NefMotoOpenSource)
  at `../NefMotoOpenSource`
- [ecu-shape](https://github.com/nyetlabs/ecu-shape) at `../ecu-shape`
- [ghidra-m5-analyzer](https://github.com/nyetlabs/ghidra-m5-analyzer)
  at `../ghidra-m5-analyzer`

`me7ghidra init` with no arguments imports these images:

- `8D0907551M-0002`
- `8E0909518AK-0004`
- `06A906032NL`
- `4B0906018DQ`
- `4B0906018CH`

A path to an existing file is imported from that path. A bare name is looked
up in the bins directory. After import, init applies `data/<part>/labels.tsv`
and `modules.tsv` from the project directory when those files exist. The
lookup tries the full image name, then the part number with the version
suffix removed.

`8D0907551M-0002` is the focus image. Its MD5, and the four reference-image
MD5s, are in the memory map. Check an image's MD5 before trusting an address
taken from that page.

## Import an image

`ME7SetupScript` finds DPP0-3 from the init code. It maps the 32 KB flash
mirror at `0x0` when segment-0 `CALLS` targets match the start of flash, and
it maps `kernel_ram` at `0x380000` when the `CALLS 0x38` sweep is confident
(at least 10 targets, and at least twice the runner-up). A low-confidence
sweep is printed and left unmapped. Pass a 32 KB mask-ROM file as a script
argument to map that file at `0x0` instead. `no-mirror` skips the mirror.
The script then seeds the vector table, the matched kernel targets, and flash
`CALLS` targets that follow a `RET` or `RETS`.

The analyzer labels needle hits during auto-analysis.

```bash
"$GHIDRA_INSTALL_DIR/support/analyzeHeadless" "$PROJECT_DIR" ME7 \
    -import image.bin -loader BinaryLoader -loader-baseAddr 0x800000 \
    -processor C166:LE:16:default -cspec tasking \
    -scriptPath ghidra-extension/ghidra_scripts -preScript ME7SetupScript.java
```

`me7ghidra init` runs that import for the default images into
`../ghidra-projects/ME7/headless`, then applies `data/<part>/labels.tsv` and
`modules.tsv` from that project. An argument that is an existing file is
imported from that path; a bare name still comes from the bins directory.

`me7ghidra run <image> <script> ...` runs one script read-only:

- `me7ghidra run 06A906032NL ME7Decomp.java 0x8A3636` decompiles that address.
- `me7ghidra run 8D0907551T ME7Calls.java 0x804902` lists every `CALLS` to those
  targets: the function entry, the byte distance, and the moves in front of
  the call. A target inside a `flash_mirror` block, below `0x8000`, is printed
  as the flash copy at `0x800000` plus that word. `entry:0x82E47C` defines
  that function first.
- `ME7CallsIn.java 0x879C9A` lists the calls inside that function, creating it
  when needed.
- `ME7Func.java 0x879C9A` prints the function as address, bytes, and
  instruction.
- `ME7Bytes.java 0x807856 16` prints flash bytes when the address is not a
  function.
- `ME7Pat.java "5E BC ?? ??"` searches flash for that pattern.
- `ME7Cmp.java /path/to/other.bin 0x807856 16` compares that window with the
  same file offset in a second image and prints `??` where a byte differs.
- `ME7Imm.java 0x1be4` lists instructions whose operand is that immediate.
- `ME7FarRef.java 0x818000` lists `MOV Rn,#lo` / `MOV Rm,#hi` pairs that form
  that address, with the function entry. `ME7Imm` only sees the low half.
- `ME7Xref.java 0x807856` lists references to that address.

`me7ghidra labels {headless,live}` applies `data/<part>/labels.tsv` to every
program already in that project. It writes. Leave the other project closed.

`me7ghidra sync` exports the headless programs as GZFs to `headless/gzf/` for
File > Import in the GUI. It never opens the live project.

Environment:

- `GHIDRA_INSTALL_DIR` if Ghidra is not under `/usr/local`, `/opt`, or `$HOME`.
- `ME7_BINS` (or `ME7SUM_BINS`) if the images are not in `../ME7Sum/bins`.
- `ME7_PROJECT` if the Ghidra project is not `../ghidra-projects/ME7`.
  `live/` and `headless/` are Ghidra 12.2 projects. The `*-12.1.2`
  directories are the pre-upgrade copies. Opening those copies with 12.2
  upgrades them, and Ghidra 12.1 cannot open an upgraded database.

`me7probe image.bin` prints the same layout and needle hits.

`example-corpus/` is a few images covering each family and connect shape.
The first-wake bench row is the image `8D0907558M-D01`. Family `M5.92` does
not select it. Connect catalogs are `kwp-shape` in the ecu-shape repo.
See [example-corpus/README.md](example-corpus/README.md).

```bash
tools/me7tools/.venv/bin/me7ghidra init
tools/me7tools/.venv/bin/me7ghidra labels headless
tools/me7tools/.venv/bin/me7ghidra run 06A906032NL ME7Decomp.java 0x8A3636
tools/me7tools/.venv/bin/me7ghidra sync
```

`labels` writes `data/` labels into `headless/` or `live/`. `run` executes one script with `-readOnly` and `-noanalysis`. `sync` exports
headless programs as GZFs under `headless/gzf/` for File > Import in the GUI.
It does not open the live project.

## Where to read next

- [docs/me7-memory-map.md](docs/me7-memory-map.md): measured memory model and addresses
- [docs/scripts.md](docs/scripts.md): each Ghidra script and `me7twin`
- [docs/labels.md](docs/labels.md): label TSVs and function names
- [docs/maps.md](docs/maps.md): decoding calibration maps
- [docs/releasing.md](docs/releasing.md): versions, tags, and CI
- [patterns/me7-core.yaml](patterns/me7-core.yaml): needle field reference,
  in the file header

Needle matching is implemented twice, in `tools/me7tools/me7tools/patterns.py`
and `ME7PatternAnalyzer.java`. Layout discovery is implemented twice, in
`tools/me7tools/me7tools/layout.py` and `ME7SetupScript.java`. Change both
copies together.

## Agent bridge

In Script Manager, add `ghidra-extension/ghidra_scripts`, open a program, and
run Tools > ME7 > Start Agent Bridge (`ME7BridgeScript`). It serves read-only
views of the open program on `127.0.0.1` and writes the port and token to
`me7-bridge.json` in the Ghidra project directory. Run the script again to
restart. Headless, it serves until `GET /stop`. `GET /` lists the endpoints.
Send the token in the `X-Token` header.

## References

- [me7-logger](https://github.com/nyetlabs/me7-logger): runs these
  scripts on the headless project to locate measurements and tuner maps.
  Checkout: `../me7-logger`.
- [ME7Sum](https://github.com/nyetlabs/ME7Sum): checksum needles
  (ROMSYS, CRC, multipoint, RSA). Checkout: `../ME7Sum`.
- [ME7L](https://github.com/nyetwurk/ME7L): RAM variable maps
  (`me7_std.map`, `me7_alias.map`). Checkout: `../ME7L`.
- [ecuxplot](https://github.com/nyetlabs/ecuxplot) `data/`: WinOLS map
  packs with generated XDF and CSV definitions. Checkout: `../ecuxplot`.
- [NefMotoOpenSource](https://github.com/NefMoto/NefMotoOpenSource):
  KWP2000, flash layouts, and fault-path notes.
  Checkout: `../NefMotoOpenSource`.
- [ecu-shape](https://github.com/nyetlabs/ecu-shape): `kwp-shape` reads
  `example-corpus/`. Checkout: `../ecu-shape`.
- [ghidra-m5-analyzer](https://github.com/nyetlabs/ghidra-m5-analyzer):
  Bosch M5.9.2 and M3.82 on the 80C196. The M5.92 and M3.82 rows in
  `example-corpus/` are here for the connect catalog. Their disassembly
  is in that repo. Checkout: `../ghidra-m5-analyzer`.
- [nihilus/IDAProBoschME7](https://github.com/nihilus/IDAProBoschME7): IDA
  segment and DPP defaults, CRC seed needle
- [s4wiki Tuning](https://s4wiki.com/wiki/Tuning)
