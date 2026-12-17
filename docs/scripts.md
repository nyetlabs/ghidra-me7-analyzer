# Scripts

Ghidra scripts live in `ghidra-extension/ghidra_scripts/`. Headless:

```bash
me7ghidra run <image> <Script.java> [args...]
```

`me7ghidra run` passes `-readOnly`. Scripts marked **writes** below call
`createFunction` or otherwise change the program when Ghidra is not read-only.
In a read-only headless run those writes are discarded. Addresses below accept
a `0x` or `0X` prefix, or bare hex.

`me7twin` is a Python command, not a Ghidra script. It searches other bins for
a call after the immediate words in front of that call have changed. YAML
needles use a `??` byte wildcard. `me7twin` uses `X` per nibble (so `XX` is
one wildcard byte).

```bash
me7twin --window donor.bin 0x807856 16 other-bins/
me7twin --pat "E6 F4 XX XX" other.bin
```

## Setup, labels, and names

These three are also on the Tools > ME7 menu.

`ME7SetupScript.java` builds the memory map for an image loaded at `0x800000`.
It maps `flash_mirror` or a mask ROM only when the image supports that, and
it maps `kernel_ram` only when the `CALLS 0x38` sweep is confident. Details
are in [me7-memory-map.md](me7-memory-map.md) and the README import section.
**Writes.**

`ME7ImportLabelsScript.java` reads a TSV (`addr`, `name`, optional `size`,
optional `comment`). See [labels.md](labels.md). **Writes.**

```bash
me7ghidra labels headless
me7ghidra run 8D0907551M-0002 ME7ImportLabelsScript.java /path/to/labels.tsv
```

`labels` writes every program in `headless/` or `live/`. The `run` form above
is read-only, so those label writes are discarded.

`ME7NameFunctionsScript.java` renames functions that still have a default
name. Optional arguments are a module TSV and the word `dry`. **Writes**,
except `dry`, which only prints.

`ME7LocateScript.java` runs an installed `me7info` (`ME7INFO`, or `me7info`
on `PATH`) as `generate --labels` on the flash block and imports that TSV.
Without `me7info` it says so and leaves the program unchanged. **Writes**
when `me7info` is present.

## Query scripts

`ME7Decomp.java 0x8A3636` decompiles the function containing each address,
after disassembling and creating it when needed, and prints callers.
**Writes.**

`ME7DecompCut.java 0x8A3636 0x8A3700` decompiles a temporary body from the
first address through the second, inclusive. It removes the real function
first and creates a function again at the old entry afterwards. The old name,
plate comment, and body extent are not restored. **Writes.**

`ME7CreateFunc.java 0x8A3636` disassembles each address and creates a function
there. `ME7Decomp` already does this for its own arguments. **Writes.**

`ME7Calls.java 0x804902` lists every `CALLS` to those targets: function entry,
byte distance, call address, target, and the instructions in front of the
call. A target inside a `flash_mirror` block (below `0x8000`) is printed as
the flash copy at `0x800000` plus that word. `entry:0x82E47C` disassembles
that address and creates the function before the search. **Writes** when an
argument uses `entry:`.

`ME7CallsIn.java 0x879C9A` lists the calls inside that function. It
disassembles and creates the function when needed. A `flash_mirror` target
below `0x8000` is printed as the flash copy. **Writes.**

`ME7Func.java 0x879C9A` prints the function as address, bytes, and
instruction, up to 500 instructions. It disassembles and creates the function
when needed. **Writes.**

`ME7Bytes.java 0x807856 16` prints flash bytes. The address does not have to
be a function. Length defaults to 16. Read-only.

`ME7Pat.java "5E BC ?? ??"` searches flash for that byte pattern. `??` or
`XX` is a wildcard byte. This is a separate search from the YAML needles.
Read-only.

`ME7Cmp.java /path/to/other.bin 0x807856 16` compares that window with the
same file offset in a second image and prints `??` where a byte differs.
Read-only.

`ME7Imm.java 0x1be4` lists instructions whose scalar operand is that
immediate. Read-only.

`ME7FarRef.java 0x818000` lists `MOV Rn,#lo` / `MOV Rm,#hi` pairs that form
that address, with the function entry. `ME7Imm` only sees one half.
Read-only.

`ME7MapUse.java 0x1be4` lists each 16-bit immediate and the next call within
16 instructions. A `flash_mirror` target below `0x8000` is printed as the
flash copy. Read-only.

`ME7Xref.java 0x807856` lists references to that address and to the next byte.
Read-only.

`ME7ExportGzf.java /path/to/dir` writes `<dir>/<program>.gzf`. `me7ghidra sync`
runs this. **Writes** the GZF file. It does not edit the program.

`ME7BridgeScript.java` is the read-only HTTP bridge described in the README.
Headless, it serves until `GET /stop`.
