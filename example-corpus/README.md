# Example corpus

A small public stand-in for the private ecu-corpus. Same layout: `corpus.tsv`
and `images/<part>/PART-VERSION.bin`. `<part>` is the first 9 characters of
the part number. Definitions stay in the private corpus, so `def` is `-`.

One external image per family, plus images whose K-line connect shape is not
the same as the rest of that family. `07K906032AA-8837-018000.bin` is the
on-chip image at CPU `0x18000`. It is not a `corpus.tsv` row.
[`kwp-shape`](https://github.com/nyetlabs/ecu-shape) reads it beside the
external file. That repo is not required here. Check it out at
`../ecu-shape` when you want the connect catalog.

`8D0907558E` (M3.82) and `8D0907558M` (M5.92) are 87C196 images. Their
disassembly is in
[ghidra-m5-analyzer](https://github.com/nyetlabs/ghidra-m5-analyzer),
checked out at `../ghidra-m5-analyzer`, not in this toolkit.

<!-- markdownlint-disable MD013 -->

| Image | Family | Why it is here |
| --- | --- | --- |
| `06A906032NL-0003` | ME7.5 | Handoff. Needle reference. |
| `4B0906018DQ-0060` | ME7.5 | Direct. Same bytes as the unversioned DQ reference. |
| `022906032CT-0003` | ME7.1 | Handoff. |
| `4Z7907551S-0020` | ME7.1.1 | Handoff. Needle reference. F27x, not C167. |
| `022906032EG-5626` | ME7.1.1 | Direct. Checksum stays silent until erase. |
| `07K906032AA-8837` | ME7.1.1 | Internal. K-line table is in the on-chip file. |
| `07K906032B-7615` | ME7.1.1 | Direct. Session predicate is not the flash engine-speed byte. |
| `4B0907551D-0002` | ME71 | Handoff. |
| `8D0907558E-D03` | M3.82 | No address table. 87C196 at 12 MHz. Analyzed in `ghidra-m5-analyzer`. |
| `8D0907558M-D01` | M5.92 | First-wake for this image only. Family M5.92 does not select it. 87C196 at 16 MHz. Analyzed in `ghidra-m5-analyzer`. |

<!-- markdownlint-enable MD013 -->

```bash
kwp-shape example-corpus -o kwp-shape-catalog.tsv
```
