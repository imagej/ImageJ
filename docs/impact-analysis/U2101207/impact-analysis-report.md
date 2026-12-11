# CR: "Scale Bar..." called from a macro should use the user's saved defaults instead of hard-coded ones

**Issue:** [imagej/ImageJ#283](https://github.com/imagej/ImageJ/issues/283)
**Repository:** [krup13/ImageJ-SME](https://github.com/krup13/ImageJ-SME), branch `assignment_alysha`
**Evidence folder:** `docs/impact-analysis/U2101207/`

> Screenshots are referenced as **[[S1]](#s1)**, **[[S2]](#s2)**, … and saved in the same folder as this file, named `s<number>-<short description>.jpg` (e.g. `s1-menu-dialog-overlay-ticked.jpg`). Click any **[S#]** to jump to its image.

---

## Part A: Impact Analysis in the Maintenance Process

### A1. Describe and classify the CR

**CR:** When a macro runs `run("Scale Bar...")` without parameters, ImageJ ignores the user's usual settings and uses fixed values. Most importantly, **"Overlay" is turned off**, so the scale bar is drawn permanently into the image pixels instead of on a removable overlay layer. A user who forgets to re-tick "Overlay" changes their image data by accident.

After this change, users can save their own defaults in ImageJ's preferences (`scalebar.useOverlay`, `scalebar.boldText`, `scalebar.fontSize`, `scalebar.thickness`), and a macro call without parameters uses them. An optional `scalebar.macroPersistent` preference makes a macro reuse the last values the user chose instead. Values passed in the macro still take priority, and if no preference is set, the old built-in values stay, so existing macros behave the same unless a user opts in.

**Classification: Perfective** (ISO/IEC 14764).
The current behaviour is deliberate (it is coded on purpose in `ScaleBar.java` L230–234), so it is not a fault. The change improves usability and protects data by making behaviour configurable, which is perfective maintenance. It does not adapt to a new environment (adaptive) or fix a defect (corrective).

**Behaviour before vs. expected after:**

| Situation | Before | After |
|---|---|---|
| Menu: Analyze › Tools › Scale Bar... | Overlay ✔, Bold ✔ **[[S1]](#s1)** | Unchanged |
| Macro: `run("Scale Bar...")` | Overlay ✘, Bold ✘, so the bar is burned into the pixels **[[S2]](#s2) [[S3]](#s3)** | Uses saved preferences, e.g. Overlay ✔, so the bar is removable |
| Macro with parameters, e.g. `run("Scale Bar...", "width=50 font=20 overlay")` | Uses the parameters | Unchanged (parameters still win) |

<a id="s1"></a>

**[S1]** Scale Bar opened from the menu: Bold Text and Overlay are ticked.

![S1: Scale Bar dialog opened from the menu, with Bold Text and Overlay ticked](s1-menu-dialog-overlay-ticked.jpg)

<a id="s2"></a>

**[S2]** The same dialog opened by the macro `run("Scale Bar...");`: Bold Text and Overlay are unticked.

![S2: Scale Bar dialog opened by run("Scale Bar..."), with Bold Text and Overlay unticked](s2-macro-dialog-overlay-unticked.jpg)

<a id="s3"></a>

**[S3]** After the macro run, the bar is burned into the pixels: it is still there after Image › Overlay › Remove Overlay.

![S3: Image > Overlay > Remove Overlay menu; the scale bar drawn by the macro stays in the image](s3-remove-overlay-bar-stays-in-pixels.jpg)

**Upstream status (checked 2026-12-11):** issue #283 is still **open**, and **no pull request** for it exists in imagej/ImageJ, open or closed. The issue author describes a fix (the `scalebar.*` preferences and a `scalebar.macroPersistent` option) in the issue text but has not submitted it as a PR. Only three issues in the repository mention the scale bar: #283, #284 and #180 **[[S14]](#s14)**.

| Item | Status | How it relates to this CR | Link |
|---|---|---|---|
| Issue #283 (this CR) | Open, no linked PR | The CR itself | https://github.com/imagej/ImageJ/issues/283 |
| PR search for "scale bar" | No results **[[S13]](#s13)** | Shows no PR exists | https://github.com/imagej/ImageJ/pulls?q=is%3Apr+%22scale+bar%22 |
| Issue #284 "Some problems with ScaleBar (second issue)" | Open | **Strongly related.** Same author, same day. Saves the scale-bar settings (font size, thickness, `useOverlay`, …) in the image as `hidden.scalebar.*` properties and adds a "load settings from another image" option to the Scale Bar dialog. It changes the same code as the SIS (`ScaleBarConfiguration`, `BarDialog`) and also `ImageInfo.java`. If both are implemented, the two changes overlap and default values gain a third source (see B4) | https://github.com/imagej/ImageJ/issues/284 |
| Issue #180 "Scale bar length off by 1 pixel due to not rounding" | Closed 2022-10-06 | **Loosely related.** A different bug in `ScaleBar.java` (bar width rounding), so not in the impact set. The reporter could not send a PR; the maintainer fixed it himself in commit `dab50bb9`, whose message ("Rotated rectangles") does not mention the scale bar (see A4) | https://github.com/imagej/ImageJ/issues/180 |

This also explains why #283 has no PR: in ImageJ 1.x the maintainer usually fixes reported issues with his own commits rather than by merging pull requests (as with #180).

<a id="s13"></a>

**[S13]** Pull request search in imagej/ImageJ: no PR for issue #283.

![S13: imagej/ImageJ pull request search showing no PR for the Scale Bar issue](s13-github-pr-search-no-results.jpg)

<a id="s14"></a>

**[S14]** Issue search in imagej/ImageJ for "scale bar": only #283, #284 and #180.

![S14: imagej/ImageJ issue search for "scale bar" showing issues 283, 284 and 180](s14-github-issue-search-scale-bar.jpg)

### A2. Position impact analysis in the maintenance process

In **ISO/IEC 14764**, impact analysis belongs to the **Problem and Modification Analysis** process, after Process Implementation and before Modification Implementation. In **IEEE 1219**, it is the **Analysis** phase, after Problem Identification and before Design.

**Input for this CR:**
- The modification request: issue #283 and my classification (perfective).
- The current system: `ij/plugin/ScaleBar.java`, `ij/Prefs.java`, `ij/plugin/frame/Recorder.java`, `IJ_Props.txt` and the bundled macros.
- The existing documentation and history: the README, release notes and `git log`.
- My reproduction of the current behaviour **[[S1]](#s1)–[[S4]](#s4)**.

**Decision it supports:** whether to approve the change and how. That covers which preference keys to add, the priority order (macro parameter, then preference, then built-in value), which components must be modified and which only retested, and the effort and risk. A key finding that changes the design: the macro **Recorder** assumes the built-in defaults (B4), so it must be modified too.

### A3. Define the impact sets

| Set | Definition | For this CR |
|---|---|---|
| **SIS:** Starting Impact Set | The parts I first expect to change, based on the CR and reading the code, before tracing dependencies | `ScaleBar.askUserConfiguration()` (macro defaults, L230–234), `ScaleBar.ScaleBarConfiguration` (default values, L773–788), `ScaleBar.run()` (when settings are saved, L66–68) |
| **CIS:** Candidate Impact Set | The SIS plus everything that might be affected through dependencies, as estimated with tools | The SIS plus `Recorder`, `Prefs`, `IJ_Prefs.txt`, `BarDialog`/`BarDialogListener`, `Macro`, `IJ_Props.txt` menu entry, `updateScalebar()` overlay-vs-pixels path, `MagicMontageTools.txt` macro, `ImageJ` (saves prefs on quit), and others (table in B3) |
| **AIS:** Actual Impact Set | What really changes or is really affected once implemented | Expected: `ScaleBar` and `Recorder` modified; `Prefs` and `IJ_Prefs.txt` gain new keys; dialog and overlay paths retested |
| **FPIS:** False Positive Impact Set | Items in the CIS that turn out not to be affected | e.g. `MagicMontageTools.txt` (runs Scale Bar through `doCommand`, which behaves like the menu, to be confirmed), `OverlayCommands` (co-change only) |
| **DIS:** Discovered Impact Set | Items affected in reality that the CIS missed | e.g. users' own **recorded macros**, which rely on omitted default values, and the same macro giving different results on two computers with different preferences |

### A4. Traceability versus dependency analysis

**Traceability analysis** links *different kinds of artefacts*, such as a requirement → design → code → test, and answers "where is this requirement implemented and tested?" **Dependency analysis** links *parts of the code to each other* through calls, shared data (fields, settings), inheritance and configuration, and answers "if I change this, what else uses it?"

**For this CR I rely mainly on dependency analysis.** ImageJ has no requirements or design documents and no tests for `ScaleBar` (`git grep ScaleBar -- tests` returns nothing **[[S8]](#s8)**). Commit messages are mostly a date and version (e.g. "2023.06.28 (1.54f34; Scale Bar)") **[[S10]](#s10)**. The only trace link is issue #283. History confirms how weak the links are: issue #180 (a scale-bar rounding bug) was fixed in commit `dab50bb9`, whose message is "Rotated rectangles", so neither the issue nor the scale bar can be found from the commit message. The source code, however, is complete, so call, data and configuration dependencies can be traced with tools.

---

## Part B: Performing the Impact Analysis

### B1. Identify the SIS

| # | Component | Path (lines) | Why it changes | How found |
|---|---|---|---|---|
| 1 | `ScaleBar.askUserConfiguration()`, macro branch | `ij/plugin/ScaleBar.java` L224, L230–234 | Under `IJ.isMacro()` it resets to `new ScaleBarConfiguration()` and forces `boldText = false`, `useOverlay = false`. The change reads the `scalebar.*` preferences here instead | Read issue #283, then searched for `IJ.isMacro` in `ScaleBar.java` **[[S11]](#s11)** |
| 2 | `ScaleBar.ScaleBarConfiguration` (inner class) | `ij/plugin/ScaleBar.java` L749–815 (defaults at L773–788) | Holds the built-in values (bold, overlay, font 14, thickness 4); needs a way to apply preference values on top | Followed `new ScaleBarConfiguration()` from row 1 **[[S11]](#s11)** |
| 3 | `ScaleBar.run()`, save-settings logic | `ij/plugin/ScaleBar.java` L66–68 | Settings are only remembered when *not* in a macro (`if (!IJ.isMacro()) persistConfiguration()`). The optional "macro persistent" setting changes this | Read `run()` **[[S11]](#s11)** |

### B2. Dependency analysis with tools

**Tool 1: VS Code (Extension Pack for Java), Find All References and Call Hierarchy (static analysis)** **[[S5]](#s5) [[S6]](#s6)**

*Result:*
- `useOverlay` is read in `updateScalebar()` (L593), which decides **overlay vs. pixels**, and in the dialog (`BarDialog` L672, `BarDialogListener` L714).
- `askUserConfiguration()` is called only from `run()` (L60).
- **No Java class calls `ScaleBar` directly.** It is started by name from the menu, which is a configuration dependency the IDE cannot follow.

<a id="s5"></a>

**[S5]** Find All References on `ScaleBarConfiguration.useOverlay`: 9 references, all in `ScaleBar.java`.

![S5: References to useOverlay, 9 results in ScaleBar.java](s5-vscode-references-useOverlay.jpg)

<a id="s6"></a>

**[S6]** Call Hierarchy (Callers Of) of `askUserConfiguration(boolean)`: called only from `run(String)`, which is reached through the plugin-loading methods `runPlugIn` / `runUserPlugIn` / `runCompiledPlugin`.

![S6: Callers of askUserConfiguration, with the macro branch at L230-234](s6-vscode-callers-askUserConfiguration.jpg)

**Tool 2: `git grep` (text search across code, config and macros)** **[[S7]](#s7) [[S8]](#s8)**

```
git grep -n "Scale Bar\.\.\."
git grep -n "ScaleBar" -- tests
git grep -n -F "bs.background" -- ij/plugin/filter/BackgroundSubtracter.java
```

*Result:* found three dependencies the IDE missed, because each is a text match on the command name rather than a Java reference:
- `IJ_Props.txt` L364 (`tools06="Scale Bar...",ij.plugin.ScaleBar`): the menu entry, a configuration dependency.
- `ij/plugin/frame/Recorder.java` L627–635: special handling of "Scale Bar..." when recording macros.
- `macros/MagicMontageTools.txt` L16, L231: a bundled macro that launches the command.

No test references `ScaleBar`. `BackgroundSubtracter` L51 and L120 show the existing pattern for remembering a setting with `Prefs.get` / `Prefs.set`, which the fix can follow.

<a id="s7"></a>

**[S7]** `git grep -n "Scale Bar\.\.\."` finds `IJ_Props.txt` L364, `Recorder.java` L627 and `MagicMontageTools.txt` L16, L231.

![S7: git grep output for "Scale Bar..."](s7-git-grep-scale-bar-command.jpg)

<a id="s8"></a>

**[S8]** `git grep -n "ScaleBar" -- tests` returns nothing; `BackgroundSubtracter.java` L51 and L120 show the `Prefs.get` / `Prefs.set` pattern.

![S8: git grep showing no ScaleBar tests and the bs.background preference pattern](s8-git-grep-tests-and-bs-background.jpg)

**Tool 3: jdeps (static class-level dependencies from bytecode)** **[[S9]](#s9)**

```
jdeps -verbose:class ij.jar | findstr "ScaleBar"      (Windows)
jdeps -verbose:class ij.jar | grep "ScaleBar"         (macOS/Linux)
```

*Result:* lists what `ScaleBar` depends on (e.g. `ij.IJ`, `ij.Macro`, `ij.gui.GenericDialog`, `ij.gui.Overlay`, `ij.process.ImageProcessor`). No class depends on `ScaleBar`, which confirms it is only reached through configuration and reflection.

<a id="s9"></a>

**[S9]** `jdeps -verbose:class ij.jar | findstr "ScaleBar"`: every line has `ScaleBar` on the left (outgoing dependencies only).

![S9: jdeps output filtered to ScaleBar](s9-jdeps-scalebar.jpg)

**Tool 4: git log / git show / git blame (version history and co-change)** **[[S10]](#s10) [[S11]](#s11)**

```
git log --date=short --format="%h %ad %s" -- ij/plugin/ScaleBar.java
git show --stat 5fec257c
git show --stat 858a8759
git blame -L 224,235 ij/plugin/ScaleBar.java
```

*Result:*
- `ScaleBar.java` has 56 commits.
- Commit `5fec257c` (2023-06-28, "Scale Bar") changed `ScaleBar.java` **together with `Recorder.java`**. That's real co-change and confirms the Recorder link.
- Commit `858a8759` (2023-06-25, "Toggle Overlay") co-changed `ImagePlus.java` and `OverlayCommands.java`.
- Counting all co-changes is noisy: `ImageJ.java` appears in 44 of the 56 commits only because every release bumps the version number.
- `git blame` shows who last changed the hard-coded macro defaults, and when.

<a id="s10"></a>

**[S10]** Version history, in three screenshots:

*(a)* `git log` of `ScaleBar.java`: date-and-version commit messages, including `5fec257c` (Scale Bar) and `858a8759` (Toggle Overlay).

![S10a: git log of ij/plugin/ScaleBar.java](s10a-git-log-scalebar.jpg)

*(b)* `git show --stat 5fec257c`: the "Scale Bar" commit changed `ScaleBar.java` and `Recorder.java` together (plus `ImageJ.java`, `EDM.java` and `release-notes.html`).

![S10b: git show --stat 5fec257c showing ScaleBar.java and Recorder.java changed together](s10b-git-show-5fec257c.jpg)

*(c)* `git show --stat 858a8759`: the "Toggle Overlay" commit changed `ScaleBar.java` together with `ImagePlus.java` and `OverlayCommands.java`.

![S10c: git show --stat 858a8759 showing ScaleBar.java, ImagePlus.java and OverlayCommands.java changed together](s10c-git-show-858a8759.jpg)

<a id="s11"></a>

**[S11]** `git blame` of `askUserConfiguration()`: the macro branch (L228, L230–233) was added in `5fec257c` on 2023-06-28.

![S11: git blame of ScaleBar.java L224-235](s11-git-blame-askUserConfiguration.jpg)

**Tool 5 (AI-assisted): Claude.** I used Claude chat to check my understanding of the CR (A1), and Claude Code to run and explain one `git grep` (Tool 2, [[S8]](#s8)). It did not suggest any item in the CIS, so every row in B3 is marked "No". See the [AI declaration](#ai-declaration) at the end.

### B3. Candidate Impact Set with ripple levels

| Component | Path | Dependency type | Ripple level | How found | Action | AI-suggested? |
|---|---|---|---|---|---|---|
| `ScaleBar.askUserConfiguration()` macro branch | `ij/plugin/ScaleBar.java` L230–234 | (SIS) | 0 | Reading code and AI assistance | **Modify** | Yes |
| `ScaleBar.ScaleBarConfiguration` defaults | `ij/plugin/ScaleBar.java` L773–788 | (SIS) | 0 | Reading code and AI assistance | **Modify** | Yes |
| `ScaleBar.run()` save logic | `ij/plugin/ScaleBar.java` L66–68 | (SIS) | 0 | Reading code and AI assistance | **Modify** | Yes |
| `Recorder`: strips default values from recorded "Scale Bar..." commands | `ij/plugin/frame/Recorder.java` L627–635 | Data (assumes the built-in default values) + co-change | 1 | git grep, git log (`5fec257c`) | **Modify** | No |
| `Prefs.get()` / `Prefs.set()` (new `scalebar.*` keys) | `ij/Prefs.java` L226–291 | Data | 1 | VS Code Find All References, git grep | Retest | No |
| `BarDialog` / `BarDialogListener` (dialog shows and reads the values) | `ij/plugin/ScaleBar.java` L657–735 | Data (reads `config`) | 1 | VS Code Find All References | Retest | No |
| `Macro.getOptions()` / `getValue()` (macro parameters must still win) | `ScaleBar.computeDefaultBarWidth()` L150, L165–192 → `ij/Macro.java`; `ij/gui/GenericDialog.java` | Call | 1 | VS Code Call Hierarchy, jdeps | Retest | No |
| `updateScalebar()`: overlay vs. drawing into pixels | `ij/plugin/ScaleBar.java` L578, L593–606 | Data (`useOverlay`) | 1 | VS Code Find All References | Retest | No |
| Menu entry "Scale Bar..." | `IJ_Props.txt` L364 | Configuration | 1 | git grep | Retest | No |
| `IJ_Prefs.txt` (where preferences are stored) | user's ImageJ folder, saved by `Prefs.savePreferences()` (`ij/Prefs.java` L491) | Configuration | 2 | Reading `Prefs.java` | Retest | No |
| `ImageJ.run()` saves preferences on quit | `ij/ImageJ.java` L868 | Call | 2 | VS Code Call Hierarchy on `savePreferences` | Retest | No |
| `ImagePlus.setOverlay()` / `drawOverlayOnProcessor()` | `ij/plugin/ScaleBar.java` L596, L614 → `ij/ImagePlus.java` | Call | 2 | VS Code Call Hierarchy, jdeps | Retest | No |
| `MagicMontageTools.txt` macro | `macros/MagicMontageTools.txt` L16, L231 | Call (by command name) | 2 | git grep | Retest (likely false positive) | No |
| `OverlayCommands` (Toggle Overlay) | `ij/plugin/OverlayCommands.java` | Co-change (`858a8759`) | 2 | git log | Retest (likely false positive) | No |
| Users' recorded and batch macros | outside the repo | Configuration / data | 2 | Reasoning from Recorder | Retest (possible DIS) | No |

**Ripple graph:** drawn with a diagram tool (Lucidchart), see **[[S12]](#s12)**.

<a id="s12"></a>

**[S12]** Ripple graph from the SIS (level 0) through level 1 to level 2. Arrow labels give the dependency type.

![S12: Ripple graph of the Scale Bar CR, levels 0 to 2](s12-ripple-graph.jpg)

### B4. Check the estimate

**Hand-traced path from the SIS to a level-1 item** (macro call → pixels changed):

1. A macro calls `run("Scale Bar...")`. ImageJ looks up the menu entry in `IJ_Props.txt` L364 and loads `ij.plugin.ScaleBar` by name.
2. `ScaleBar.run(String arg)` (L49) calls `askUserConfiguration(userRoiExists)` (L60).
3. In `askUserConfiguration()` (L224), because `IJ.isMacro()` is true, L231 creates `new ScaleBarConfiguration()` (defaults L773–788), then L232–233 set `config.boldText = false` and `config.useOverlay = false`. **This is the SIS.**
4. The dialog (`BarDialog`, L657) is built from `config`, so the Overlay box starts unticked (L672). If the macro passes **no parameters**, the dialog still opens with these values (`GenericDialog` L121 only skips it when macro options exist), which is what [[S2]](#s2) shows. If the macro **does** pass parameters, the dialog is skipped and `GenericDialog` reads them; the bar width and height are read by `computeDefaultBarWidth()` (L150) through `Macro.getOptions()` (L165). Anything not passed keeps the forced values from step 3.
5. Back in `run()`, `updateScalebar(!config.labelAll)` (L69) → `updateScalebar()` (L578) → at L593 `config.useOverlay` is false, so the `else` branch calls `drawOverlayOnProcessor(scaleBarOverlay, ip)` (L600 or L606), which **writes the bar into the image pixels**.
6. Because of L66–67 (`if (!IJ.isMacro())`), these macro settings are never saved for next time.

So `updateScalebar()` depends directly on the SIS through the `useOverlay` field (level 1). This trace matches what I saw in **[[S3]](#s3)**.

**A hidden dependency found while checking: the Recorder.** `Recorder.java` L627–635 removes `thickness=4`, `location=[Lower Right]`, `font=14`, `color=White` and `background=None` from recorded "Scale Bar..." commands, because it assumes these are the defaults **[[S4]](#s4)**. After the change, a recorded macro without `font=14` would pick up the user's preferred font size instead, so replaying the same macro could give a different result. That's why `Recorder` moved from "retest" to **"modify"**. It must stop stripping a value when a preference has changed that default.

<a id="s4"></a>

**[S4]** The Recorder output for a menu run: only `width=50 height=50 bold overlay` is recorded; thickness, font, color, background and location are left out.

![S4: Recorder showing run("Scale Bar...", "width=50 height=50 bold overlay")](s4-recorder-strips-default-values.jpg)

**Likely false positives:**
- **`MagicMontageTools.txt`** runs the command through `doCommand` (L231–232), which starts it like a menu click, so `IJ.isMacro()` is likely false and the macro branch is never reached. To confirm by running it.
- **`OverlayCommands`** only co-changed with `ScaleBar` in one commit about toggling overlays, and does not use the scale-bar settings.
- **`ImageJ.java` co-change** (44 of 56 commits) is version-number noise, not a real dependency.

**Possible missing items (DIS):**
- **Users' own recorded and batch macros**, outside the repository, which depend on the omitted default values.
- **Reproducibility across computers:** the same macro could produce different images on machines with different `IJ_Prefs.txt` settings. That matters for scientific work.
- **Plugins or scripts** (e.g. in Fiji) that call `IJ.run("Scale Bar...")` and expect the old pixel-drawing behaviour.
- **Issue #284, if implemented as well:** it adds a third source of default values (settings copied from another image) and changes the same `ScaleBarConfiguration` and `BarDialog` code, plus `ImageInfo.java`. The priority order in A1 (macro parameter, then preference, then built-in value) would have to include it, and the two changes would need to be merged and retested together.

### B5. Effort, risk and tool reflection

**Size of change:**
- **Modify: 2 classes.** `ScaleBar` (3 places, about 20–30 lines: read 4–5 preference keys and apply the priority order) and `Recorder` (about 5–10 lines: only strip values that match the current defaults).
- **Retest: about 10 components.** The dialog, macro parameters, overlay and pixel drawing, `Prefs`, `IJ_Prefs.txt` saving, the menu entry, `MagicMontageTools.txt`, `OverlayCommands`, and recorded macros.
- **Effort:** about 1 day to implement and 1–2 days to retest by hand. There are no existing tests for `ScaleBar`, so a small regression test should be added.

**Risk: Medium.** The change is local to two classes and is opt-in (no preference set means old behaviour). But:
- There are **no unit tests** for `ScaleBar`.
- The **Recorder coupling** is hidden: no tool shows it as a call.
- Because preferences differ between machines, the **same macro could give different images**, which matters for reproducible science.

**Tool reflection:**

| Tool | Strength | Limitation |
|---|---|---|
| VS Code Find All References / Call Hierarchy | Precise for fields and methods; showed every read of `useOverlay` | Can't see that the menu loads `ScaleBar` by name, or the Recorder's assumption about default *values* |
| git grep | Searches code, `.txt` config and macros together; found `IJ_Props.txt`, `Recorder` and the Magic Montage macro | Text only, so it can't tell a real call from a string or comment; needs manual checking |
| jdeps | Works on compiled bytecode, independent of the IDE | Class-level only; shows nothing depends on `ScaleBar` because reflection is invisible to it |
| git log / show / blame | Revealed the `ScaleBar`–`Recorder` co-change (`5fec257c`) that confirms the hidden link | Noisy: version bumps make `ImageJ.java` look related, and date-only messages hide intent |
| Claude (AI) | Quickly confirmed my understanding of the CR and explained why a command was hanging | Can be wrong about lines or behaviour, so I checked its answers against the code myself; not used to find impact-set items |

---

<a id="ai-declaration"></a>

## AI declaration

I used **Claude** (Anthropic) as a helper. All analysis decisions are my own: the SIS, every CIS row, the ripple levels, the screenshots and the ripple graph (Lucidchart). I checked everything Claude said against the code.

- **Claude chat (claude.ai):** to check my understanding of the CR (A1): why the Overlay box is ticked from the menu but unticked from a macro, and why "Remove Overlay" doesn't remove the bar.
- **Claude Code:** to run and explain one `git grep` on `BackgroundSubtracter.java` (Tool 2, [[S8]](#s8)) and to help format this document: adding the clickable [S#] links and checking the text against the screenshots.

The prompt I used:
- what are some CR suggestions suitable to do for this project? try to look into issues or open pr first, then suggest an action plan 
- i tried the command git grep -n "ScaleBar" -- tests is empty, but the second command git grep -n "Prefs.get(\"bs\." ij/plugin/filter/BackgroundSubtracter.java it keeps on loading for too long and nothing shows up till now still loading
- basically does my CR say the scale bar does not have default settings, as overlay button is ticked from one menu but from another menu it is unticked, but then when 'overlay removed' is selected, the scale bar is still on the photo?
- i want in the md file, when any [S1] etc is there, we can click on it and then it jumps to the image
