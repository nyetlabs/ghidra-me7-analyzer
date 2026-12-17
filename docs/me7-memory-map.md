# ME7 memory map and reference images

Measured layout this toolkit relies on. Fault-path background (`P0602` / `P1681`)
is in `docs/P1681-P0602.md` in
[NefMotoOpenSource](https://github.com/NefMoto/NefMotoOpenSource),
checked out at `../NefMotoOpenSource`.

Check an image MD5 before trusting an address below. `NL` in this page is
`06A906032NL`. The kernel flash addresses in the handler table are `NL` and
`CH`. They are not the M-box addresses. `8D0907551M-0002` is the focus image.
Its kernel deltas are in the 39-image row of the delta table.

M5.9.2 and M3.82 are a different CPU. Their analysis is in
[ghidra-m5-analyzer](https://github.com/nyetlabs/ghidra-m5-analyzer),
checked out at `../ghidra-m5-analyzer`. This toolkit does not require
that checkout.

## Images

From [ME7Sum](https://github.com/nyetlabs/ME7Sum) `bins/`, checked out
at `../ME7Sum`.

<!-- markdownlint-disable MD013 -->

| Image | MD5 | Kernel delta vs `NL` |
| --- | --- | --- |
| `06A906032NL.bin` | `5c9047c68349946005fa09adcc40b28e` | 0 |
| `4B0906018CH.bin` | `85412cd972e93d4c44b4d02383150a3c` | 0 |
| `4B0906018DQ.bin` | `72a1e7d46162c91b2f28866ed9376bb3` | -2 |
| `4Z7907551S.bin` | `f298f584b27898d95d959b233619c8ba` | -10 |
| `8D0907551M-0002` | `d56d9801e27145a77fc7bab1164e54eb` | per handler, see below |

<!-- markdownlint-enable MD013 -->

## Memory model

File offset `F` is CPU address `0x800000 + F`.

On the VAG images, segment `0x00` (`CALLS 0x00:xxxx`) hits a mirror of the
first 32 KB of flash at `0x000000`. Map only 32 KB. `0xE000` and up is C167
internal RAM and SFRs. On the Porsche ME7.2 image, segment `0x00` is the
on-chip 32 KB mask ROM. See below.

DPP physical address is `(DPP << 14) | (off & 0x3FFF)`. Runtime values on all
94 ME7Sum images:

| Register | Value |
| --- | --- |
| DPP0 | `0x0204` |
| DPP1 | `0x0205` |
| DPP2 | `0x00E0` |
| DPP3 | `0x0003` |

The value is the most common full `MOV DPP0..DPP3,#imm` block with DPP0 not
0. Two nonzero blocks with the same count take the later one. ME7Sum image
`0261208376` writes `0x0202` early and `0x0204` later. The reset-path block
(`0x8064A6` on `NL`) sets DPP0 to `0x0000`. `0x0204` comes from later blocks
(`0x80DC08` and `0x8A42F2` on `NL`).

External RAM is at `0x38xxxx`. The application mirrors 95040 EEPROM pages
there.

The flash programming kernel runs from that external RAM. On `NL` and `CH`,
RAM `0x38XXXX` is a copy of file offset `XXXX + 0x5DE6`. Worked example:
`0x3844EE` is file offset `0x44EE + 0x5DE6 = 0xA2D4`, CPU `0x80A2D4`. The
copy loop has not been found, so this offset is inferred from the `CALLS`
sweep below.

A sweep counts `CALLS 0x38:xxxx` targets that land immediately after a
`RETS` (`DB 00`). It reports matched/targets and the runner-up match count.
The offset is confident when matched is at least 10 and at least twice the
runner-up. Setup maps `kernel_ram` only then. On all four reference images
the match count is 35 and the runner-up is 10-12. On the Porsche image the
sweep is 7 matched of 10 targets, which is below that rule, so `kernel_ram`
stays unmapped.

## C166 constants

- `ZEROS` is `0xFF1C` and `ONES` is `0xFF1E`. Code loads these words when it
  wants a constant 0 or 1.
- `CALLS` pushes the return address on the system stack. The user stack is
  `R0`. A return address in the decompiler is the system stack, not `R0`.

## Kernel handlers

Flash-copy addresses on `NL` and `CH`. Add the kernel delta for other images.
Located by signature (`patterns/me7-core.yaml`), never by a fixed address in
the plugin.

<!-- markdownlint-disable MD013 -->

| Function | Flash | RAM |
| --- | --- | --- |
| KWP `0x31` StartRoutine (`C4` tool code, `C5` start) | `0x80A2D4` | `0x3844EE` |
| KWP `33 C5` results (match streak in this build) | `0x80A49C` | `0x3846B6` |
| KWP `0x35` RequestUpload (sets upload latch) | `0x80A77E` | `0x384998` |
| KWP `0x27` SecurityAccess (sets flag) | `0x80AF5C` | `0x385176` |
| KWP `0x37` TransferExit | `0x80A9FA` | `0x384C14` |
| Upload exit (clears latch) | `0x80BB28` | `0x385D42` |

<!-- markdownlint-enable MD013 -->

`0x31` is reached by dispatch, not `CALLS`. `33 C5` and `0x27` are
`CALLS 0x38` targets on all four reference images.

Across all 94 ME7Sum images no kernel signature hits more than once, and
every label follows a `RETS` or erased padding. `0x27`, `33 C5`, and `0x31`
hit on all 94. `0x35` hits on 87. A dash in the delta table means that needle
missed. Deltas are `0x27`, `33 C5`, `0x35`, `0x31`, added to the `NL` flash
address.

<!-- markdownlint-disable MD013 -->

| Images | `0x27` | `33 C5` | `0x35` | `0x31` |
| --- | --- | --- | --- | --- |
| 38 images, `NL` layout. One delta for the image: 0, -2, or -10 | same | same | same | same |
| 39 images, including `8D0907551M` | -1388 | -1200 | -1312 | -1216 |
| 7 images with part prefix `4D1907558` | +404 | +90 | +120 | -2 |
| `4D0907558S`, `4D0907559D`, `8D0907551D-0001` | -1396 | -1208 | -1320 | -1216 |
| `4B0906018`, `4B0907551D`, `4B0907551E`, `8D0907551C`, `8D0907551E` | -1934 | -1194 | — | -1216 |
| `006410010A0`, `4E0910559E` | -1704 | -1624 | — | -1734 |

<!-- markdownlint-enable MD013 -->

On the 39-image row, the `33 C5` handler has no match-streak check, and
`0x27` skips a `MOV`/`JMPR` before the arm step.

Application fault test (bit 7 of page 30 byte 8): `NL` `0x87FCD0`, `DQ`
`0x87FC86`, `S` `0x86C0AE`. No match on `CH`. Hits on 10 of 94 images.

`eeprom_page30_flag` is the kernel read of EEPROM `0x1E8`, `0x1E9`, and
`0x1EA` (page 30 bytes 8, 9, and 10) with page `0xE0`. The RAM shorts and the
`CALLS` target are wildcards, so it does not follow the kernel delta. One
word-aligned hit on the reference images.

| Image | File | RAM | Bytes 8-10 |
| --- | --- | --- | --- |
| `NL`, `CH` | `0xC56E` | `0x386788` | `0x381BA4`-`0x381BA6` |
| `DQ` | `0xC6C2` | `0x3868DC` | `0x381BA8`-`0x381BAA` |
| `S` | `0xC6BA` | `0x3868D4` | `0x381BA8`-`0x381BAA` |

On `NL`, `0x3869A6` reloads `0x381BA4`, `0x381BA5`, and `0x381BA6`. `0x386A1C`
calls `0x38651C` with offset 8 and length 6, so the store covers page bytes 8
through 13. The call after the fault test writes a RAM status word. `DQ` path
`0x32` writes `0x3838CE`. `S` path `0x38` writes `0x383BD6`. `CH` has no fault
test. `0x83B034` changes bit 3 of the copied byte.

## Session 0x85

`kwp85_speed_byte` is the predicate `StartDiagnosticSession` `0x85` calls
before it accepts the session. It returns 1 when the engine-speed byte is 0,
and 0 otherwise. The handler compares the result with 1 and sends NRC `0x22`
otherwise. On `NL` the byte is `nmot` at `0xF8A2` and the function is
`0x8394A2`. On `4B0906018DQ-0010` the byte is `nmot` at `0xF8A6` and the
function is `0x835FC2`. Session `0x86` does not call this predicate.
`4B0906018DQ-0010` is a different file from the unversioned `4B0906018DQ.bin`
reference row above.

## Checksum code

`CrcTableRef`, `CrcTableRef_B`, and `CrcPreBlockRef` are ME7Sum's `FindCRCTab`
/ `FindMainCRCPreBlk` needles with its masks. They agree with `me7sum` on all
94 images (CRC table on 94, pre block on 21). `XORChkSumGenerate` (the IDA
CRC seed with a leading wildcard byte so the hit is word aligned) hits once,
right after a `RETS`, on 65 of 94. On `CH` it is at `0x88CDEE`. ROMSYS is at
file offset `0x8000`.

## Porsche ME7.2 (512 KiB)

Verified on the Porsche 986 Boxster S ME7.2 image (file `y966ohc`, 512 KiB
flash, C167). DPP0-3 are the same four values as the VAG images.

Segment `0x00` (`0x000000`..`0x007FFF`) is the on-chip 32 KB C167 mask ROM.
That ROM is not in the `.ori` flash dump. Of 93 `CALLS 0x00:xxxx` targets, 0
land after `RET` or `RETS` in `flash[0..0x7FFF]`, so setup does not map
`flash_mirror`. Pass an external 32 KB mask-ROM file to `ME7SetupScript.java`
to map it at `0x0`.

There is no RAM-uploaded VAG programming kernel. Service IDs `0x33`, `0x35`,
and `0x36` are absent. The `CALLS 0x38` sweep is 7 matched of 10 targets.

Flash-resident KWP2000 and checksums are in `patterns/me72.yaml`. Addresses
on `y966ohc`:

- Two-tier KWP dispatcher `me72_kwp_dispatch` at `0x84E984`
- SID `0x10` `me72_kwp_10_session` at `0x8249FC`
- SID `0x27` SecurityAccess LFSR `me72_kwp_27_lfsr` at `0x824FFE`
- Resident `0x31` / `0x34` / `0x37` ladder `me72_kwp_prog_ladder`
  at `0x8411E0`
- Flash session `0x85` integrity check `me72_flash_85_integrity` at `0x821DCA`
- Boot magic checks `me72_boot_magic_check` at `0x80BED0` and `0x83BED0`

The calibration-region CRC-32 (`u32` little-endian at file `0x1FC0E`) covers
`0x10000`..`0x1FC03`.
