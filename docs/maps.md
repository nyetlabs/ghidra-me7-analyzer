# Maps

`me7map` decodes calibration maps into physical units, with their axes.

```bash
me7map --dam image.dam --bin image.bin KFMIOP LDRXN
me7map --xdf image.xdf --bin image.bin KFMIOP
me7map --xdf image.xdf -s 'boost|LDR'
me7map --dam image.dam --bin stock.bin --bin tuned.bin KFMIRL
me7map --check --dam image.dam --xdf image.xdf --bin image.bin
```

The first command uses Bosch conversions and prints every named map. The
second reads a TunerPro XDF. `-s` searches names and descriptions. Two
`--bin` arguments print the second table as differences. `--check` prints
XDF entries that disagree with DAMOS.

With `--dam`, map layout follows the DAMOS record type. The numbers are the
ASAP2 characteristic kinds `decode_damos` switches on:

- 1, a scalar
- 2, a curve with its own axis
- 3, a map with its own axes. Counts are words only when both axes
  are words
- 4, a fixed-length curve with a linear axis
- 5, a fixed-length map with linear axes
- 6, a shared axis distribution (`Stützstellenverteilung`): a point
  count, then the values
- 7, a curve on a shared axis
- 8, a map on shared axes
- 12, text
- 13, a raw block of `fkx` by `fky`

An odd file offset is padded by one byte before a word-sized value. Variant
maps (`_0_A`, `_1_A`) are read at their data address, not the pointer table.
`Label` addresses elsewhere in `me7labels` are CPU addresses. A decoded
`Table.addr` is a file offset.

XDF definitions often round their equation coefficients (for example
`0.001526` for 100/65536), so their values can differ in the last digits. An
XDF name matches its first word, and `LDRXN` also finds `LDRXN_1_A`.

`--check` decodes every XDF entry both ways and prints one line per
difference:

- data address
- shape, including a swapped rectangle, which is transposed before the
  cells are compared
- a one-column table, which is treated as a row before the cells are compared
- values
- axes

The name match tries four candidates and keeps the first non-empty list:
exact name, underscores collapsed, `name_*`, then a trailing `_digits_A`
stripped. Text maps (type 12) are skipped.

Values count as equal within half a raw count or 0.2%. Entries off by exactly
2 or 0.5 everywhere are listed separately. XDFs for a 5.12 bar boost sensor
("5120") scale pressures that way on purpose. The exit status is 1 if anything
else differs.
