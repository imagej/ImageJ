# Impact Analysis: Binner should keep leftover slices when Z-binning (#38)

Issue: imagej/ImageJ#38
Repository: krup13/ImageJ-SME, branch `assignment_filzah`
Evidence folder: docs/impact-analysis/24068905/



## Summary
When a stack is Z-binned and its slice count is not divisible by the Z factor,
Binner silently discards the leftover slices. This CR adds an option so the
user can keep them as one extra, partly averaged slice.

## A1. Describe and classify the CR
**Type:** new feature (optional behaviour).

**Current behaviour:** An 11-slice stack binned with x=3 y=3 z=3 gives 3 slices;
slices 10 and 11 are lost [S2]. The "Image Shrink" dialog has no option for this [S1].
Cause: `int d2 = d/zshrink;` in `Binner.shrinkZ()` uses integer division [S3].

**Requested behaviour:** A checkbox in the dialog. When ticked, the result has
4 slices, and the 4th is computed from slices 10 and 11. Default is unticked,
so existing behaviour does not change [S4].

## A2. Impact set
| Code | Impact | Why |
|---|---|---|
| `ij/plugin/Binner.java` | Changed | New dialog checkbox; `shrinkZ()` builds the extra slice; `shrink(ImagePlus…)` handles the new slice count |
| `ij/process/ImageProcessor.java` | Checked, probably unchanged | `bin()` calls the 2D `Binner.shrink(ip, f, f, 0)`, which has no Z step |
| `IJ_Props.txt` | Not affected | Only the menu entry `Bin...` → `ij.plugin.Binner` |
| Hyperstack handling in `Binner` | Affected | `slices /= zshrink` and `frames /= zshrink` truncate, so they must round up when the option is on |
| Calibration | Affected | `pixelDepth *= zshrink` is not exact for a shorter last slice |
| Macros and recorder | Affected | The new checkbox adds a keyword to the recorded `run("Bin...")` string; old macros (like the one in #38) have no keyword and must behave as before |
| Tests | Gap | No tests for `Binner` exist in `tests/` |

## A3. Ripple effects and risks
- **Sum method:** the last slice sums fewer planes, so its values are lower.
  The `setMinAndMax(... * zshrink)` scaling would not match that slice.
- **Median:** Z-binning with Median already falls back to Average.
- **Backward compatibility:** the option defaults to off, so existing macros and results stay the same.

## Evidence
- [S1] <img width="582" height="405" alt="Screenshot 2026-12-14 at 1 26 14 AM" src="https://github.com/user-attachments/assets/efca037f-69fd-4149-be42-6ffe18789786" />
: Image Shrink dialog, no leftover-slice option
- [S2] <img width="574" height="393" alt="s1-bin-dialog" src="https://github.com/user-attachments/assets/d75fd2e7-24fe-4dc1-ab3d-f781d15744a6" />: result after binning an 11-slice stack
- [S3] <img width="1440" height="900" alt="Screenshot 2026-12-14 at 1 06 29 AM" src="https://github.com/user-attachments/assets/44517cbb-9009-4d32-b41f-14133895afbe" />
: `d2 = d/zshrink` in `Binner.java`
- [S4] <img width="1440" height="900" alt="Screenshot 2026-12-14 at 1 07 44 AM" src="https://github.com/user-attachments/assets/ede32e3b-5233-4ce1-806c-76102b9183a4" />
s4-issue-38.png`: the original issue

## Limitations
- Impact set found by reading the code, not by running the change.
- Hyperstack cases (channels, frames) were not tested.
