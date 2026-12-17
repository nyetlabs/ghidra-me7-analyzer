# Labels and function names

`ME7ImportLabelsScript.java` (Tools > ME7 > Import Labels, or
`-postScript ME7ImportLabelsScript.java labels.tsv`) applies a TSV:

- `addr`, hex CPU address
- `name`
- `size`, optional. 1 or 2 types the address as a byte or a word
- `comment`, optional

The first name at an address becomes the primary symbol. A name already at
that address is kept, and a reference that already points at the same target
is not added again. A comment containing
`me7info function` or `me7info caller` comes from `me7info generate --labels`.
The script treats that row as a needle entry: it disassembles the address and
creates a function, splitting it out of a function that already contains the
address. It then adds references from map-pointer immediates (`MOV Rn,#imm`,
paged by a following `MOV Rm,#page` or by DPP) to the imported labels in
flash. ME7 passes maps to its lookup routines that way.

A directory argument is the `data/` tree. The script uses
`data/<program>/labels.tsv`, then `data/<part>/labels.tsv` after stripping a
trailing `-digits` suffix from the program name. A missing file skips that
program.

`me7ghidra labels headless` and `me7ghidra labels live` run that import with
`-noanalysis` and without `-readOnly`, one project at a time. `me7ghidra run`
is read-only, so it discards the same script.

`ME7NameFunctionsScript.java` (Tools > ME7 > Name Functions, or
`-postScript ME7NameFunctionsScript.java [modules.tsv] [dry]`) names
functions that still have a default Ghidra name. The names you will see:

- A non-function label at the entry becomes the function name. A
  `me7info caller` label is the exception: it is a caller needle named for a
  map it reads, and a module name from the outputs replaces it when the
  module TSV attributes those outputs.
- A function that writes labeled RAM is `set_var`, or `MODULE_var` when a
  module TSV is loaded. The variable is the one read by the most functions.
  Bit flags rank last. The module is the one with the most votes among the
  outputs, not a requirement that every output share one module. A RAM write
  weighs more than a map read. Ties follow the module name.
- A function that only reads labeled flash maps is `uses_MAP`, or
  `MODULE_uses_MAP`.
- A function called only from a named function becomes `caller_subN`.
- A function whose named callees carry module votes becomes `MODULE_caller`,
  using the module with the most votes.
- Without a module TSV, writers stay `set_var` and readers stay `uses_MAP`.

The optional TSV has columns `name` and `module`. Several modules in one cell
are comma-separated. The plate comment records the outputs and maps used.
Reruns rename only functions that still carry that comment, so names set by
hand are kept. `dry` is case-sensitive. It prints the proposed names and the
functions left unnamed, and it does not change the program. Any other
argument is a filesystem path.

## Building the TSVs

DAMOS and Funktionsrahmen documents are usually confidential. Write their TSVs
outside this repo, for example next to the Ghidra projects. `.ecu`-only
output from [ME7L](https://github.com/nyetwurk/ME7L) is public.
Check that repo out at `../ME7L` when you use those files. It is not
required to build this toolkit.

```bash
me7labels [--dam image.dam | --xdf image.xdf] [--ecu *.ecu ...] \
    [--me7info labels.tsv] [--probe image.probe] [--labels DIR/labels.tsv] -o DIR
me7modules fr.txt -o DIR/modules.tsv
```

`me7labels` writes `labels.tsv`. With `--dam` it also writes `maps.tsv` and
`ram.tsv`. It does not search a bin for names. It merges records that already
have addresses. DAMOS or XDF is the base. Later sources only add names that
are not already present. `--labels` keeps an existing `labels.tsv` and appends
new names.

Sources:

- An ASAP2 DAMOS export, code page 850. Maps come from `/SPZ` and are labeled
  at the first `/SPZ` address (the variant pointer for `_0_A` / `_1_A` maps).
  RAM measurements come from `/UMP`. Bit flags are typed size 0, with the mask
  in the comment. The `bit` field used while sorting is not a TSV column.
- A TunerPro XDF. The address is the file offset plus `0x800000`. An axis
  with its own address is `name_x` / `name_y`.
- ME7Logger `.ecu` files, which only add names the definition lacks.
- The TSV from `me7info generate --labels` in
  [me7-logger](https://github.com/nyetlabs/me7-logger)
  (checkout `../me7-logger`): needle function
  entries, RAM items, and map bodies and axes located on that image. With no
  DAMOS or XDF, Import Labels can read this TSV directly.
- `me7probe` or `me7info probe` output. Each `hit NAME @ file+0xADDR` line is
  a function entry. A trailing `delta +N` is ignored for the address and does
  not cause the line to be skipped.

`me7modules` reads the Funktionsrahmen ABK tables from `pdftotext -layout`
output. A parameter gets every module that lists it. A variable gets the
majority of its `Quelle` column.
