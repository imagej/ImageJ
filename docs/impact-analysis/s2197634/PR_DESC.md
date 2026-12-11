# CR: Export and import ImageJ preferences

Khaira Nafisa (s2197634), branch `assignment_khaira`, on krup13/ImageJ-SME (fork of imagej/ImageJ 1.54u, commit `a376e43f`).

## A1. Describe and classify the CR

My CR is to add two commands under Edit > Options, "Export Preferences..." and "Import Preferences...". With them, a user can save all their ImageJ settings (`IJ_Prefs.txt`) to a file and load that file on another computer or after a fresh install. Right now the only way to do this is to find the hidden preferences folder and copy the file by hand. I wrote this CR myself, so there is no upstream issue link.

I classify it as perfective. It does not fix a fault, so it is not corrective. Nothing in the environment (OS, Java version) has changed, so it is not adaptive. It adds a new feature that makes ImageJ easier to use, and ISO/IEC 14764 calls that perfective. It is not preventive, because the goal is a new feature for users, not easier maintenance later.

Current behaviour in the fork: the Edit > Options menu ends at "Fresh Start" and "Reset...", so there is no way to export or import settings.

![Edit > Options menu ending at Fresh Start and Reset...](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/a1%20-%20edit%20options.png?raw=true)

The settings are stored in `IJ_Prefs.txt`, in a hidden folder that most users never see. Plugins > Utilities > ImageJ Properties shows where it is:

![ImageJ Properties window with the Prefs dir line marked](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/a1%20-%20prefs%20dir%20%28blue%20arrow%29.png?raw=true)

An export would save this file and an import would replace it. Every setting is one key=value line:

![IJ_Prefs.txt written when ImageJ quits, opened in Notepad](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/a1%20-%20IJ_Prefs%20file%20after%20quitting%20ImageJ.png?raw=true)

## A2. Position impact analysis in the maintenance process

In ISO/IEC 14764, impact analysis is done in the Problem and Modification Analysis activity (called the Analysis phase in IEEE 1219). It happens after the modification request has been received and classified, and before anything is implemented.

The input to this phase is the modification request (this CR and its classification), the current source code of the fork, and any documentation. For ImageJ that is mostly Javadoc comments and `IJ_Props.txt`, because there are no design documents.

The phase supports the decision on whether to approve the CR and how to implement it. For this CR, my analysis shows three things. The risk is medium because `Prefs` is a hub class. The design must stop the save on quit from overwriting an imported file (B4). And I can see how many components need to be changed and retested (B5).

## A3. Define the impact sets

Impact analysis has three steps. First I analyse the CR and the documentation to get the SIS. Then I trace the possible impacts to get the CIS. Last, once the change is implemented, the AIS, DIS and FPIS can be found. This assignment stops before implementation, so the last three sets are only my predictions.

| Set | What it means | For this CR |
|---|---|---|
| SIS (Starting Impact Set) | The first components I expect the CR to change, based on reading the CR and the code | `ij/Prefs.java`, `ij/plugin/Options.java`, `IJ_Props.txt` |
| CIS (Candidate Impact Set) | The components I estimate will be impacted, starting from the SIS | The SIS plus the level 1 and level 2 items in B3, e.g. `ImageJ`, `ImageJ_Updater`, `Menus`, `IJ`, `OtherInstance`, `Commands`, `Functions` |
| AIS (Actual Impact Set) | The components that really get changed when the CR is implemented | Predicted to be only the 3 SIS files; the rest of the CIS should only need retesting |
| DIS (Discovered Impact Set) | Components that are not in the CIS but turn out to be impacted during implementation | Possibly third-party plugins and user macros that store their own `pref.` keys (B4) |
| FPIS (False Positive Impact Set) | Components I estimated as impacted that are not really impacted, i.e. (CIS ∪ DIS) \ AIS | e.g. `ij/ImageJApplet.java` and the inner class `BrushTool.Options` (B4) |

The aim is to keep the CIS as close to the AIS as possible, by removing false positives and finding the real impacts.

## A4. Traceability versus dependency analysis

Traceability analysis follows the links between artefacts such as requirements, design, code and tests, forwards and backwards through the life cycle. Horizontal traceability links artefacts in different models (for example, a requirement and the class that implements it). Vertical traceability links artefacts within the same model. It is usually drawn as a traceability graph or a Software Lifecycle Objects (SLO) graph, and it only works when those artefacts and links exist.

Dependency analysis follows the syntactic dependencies in the code, such as one method calling another or one class using another's data, to see what a change can reach. It is drawn as a call graph or a program dependency graph (PDG).

I mainly rely on dependency analysis. ImageJ has no requirements specification, design documents or traceability matrix. Its commit messages are only version stamps (e.g. `2026.10.23 (1.54u9; Multi-point tool)`), so there is nothing to trace from. The source code is the only reliable description of the system.

## B1. Identify the SIS

| Component | Expected change | How I found it |
|---|---|---|
| `ij/Prefs.java`: `savePreferences()` (line 491), `savePrefs()` (683), `loadPrefs()` (479), `resetPreferences` flag (215) | Split `savePreferences()` into a "collect settings" step and a "write to file" step, add `exportPreferences(path)` and `importPreferences(path)`, and add a flag so the save on quit doesn't overwrite an imported file | Keyword search for `IJ_Prefs.txt` / `PREFS_NAME`, which is used in code only in `Prefs.java` and `OtherInstance.java` (other files only mention it in comments), then the Javadoc "Saves user preferences in the IJ_Prefs.txt properties file" |
| `ij/plugin/Options.java`: `run()` (lines 15–30), next to `reset()` (258) | Add "export" and "import" branches that open a save/open dialog and call the new `Prefs` methods | Traced from the UI: Edit > Options > Reset... runs `ij.plugin.Options("reset")`, so the new commands fit in the same class |
| `IJ_Props.txt`: Edit/Options menu entries (lines 97–118) | Add `options22` and `options23` for the two new menu items | Searched `IJ_Props.txt` for the menu label "Reset..." (line 118) |

## B2. Dependency analysis with tools

**1. jdeps (static analysis, class level)**

I compiled the fork with javac and ran `jdeps -verbose:class -filter:none` on the compiled classes.

![jdeps output listing the classes that depend on ij.Prefs](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/b2%20-%20jdeps%20pref.png?raw=true)

![jdeps line count 124 and unique top-level class count 121](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/b2%20-%20jdeps%20count.png?raw=true)

121 classes depend on `ij.Prefs`. jdeps prints 124 lines because it lists inner classes like `ScrollbarWithLabel$Icon` separately. This confirms that `Prefs` is a hub class. In the other direction, `Prefs` depends on 20 ImageJ classes, including `Menus`, `ImageJ`, `Analyzer`, `ParticleAnalyzer`, `ImportDialog`, `PlotWindow` and `NewImage`. Each of these has a `savePreferences(Properties)` method that adds its own keys to the preferences file, so their data ends up in an exported file.

jdeps found 0 classes that depend on `ij.plugin.Options`. That does not mean nothing uses it. `Options` is loaded by name from `IJ_Props.txt` through `IJ.runPlugIn()` (`Class.forName`, `ij/IJ.java` line 213), and jdeps can't see that.

**2. VS Code Call Hierarchy (static analysis, method level)**

![VS Code call hierarchy of Prefs.savePreferences()](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/b2%20-%20call%20hierarchy.png?raw=true)

`Prefs.savePreferences()` has exactly two callers: `ImageJ.run()` (line 868, the quit thread started by `ImageJ.quit()`) and `ImageJ_Updater.run()` (line 78, which saves preferences before it replaces `ij.jar`). One level further out, `ImageJ.quit()` is called by `Commands.run("quit")` (`ij/plugin/Commands.java` line 45), which is File > Quit. Find All References on `getPrefsDir()` also showed that `OtherInstance` reads `IJ_Prefs.txt` directly with its own `loadPrefs()` (line 225), instead of going through `Prefs`.

This is a backward search on the call graph: I start from the method that changes and follow its callers outwards. The call graph below puts these results together with the reflection path I found by reading the code. Dashed red boxes are methods the CR would add.

![Call graph around Prefs.savePreferences(); dashed red boxes are what the CR would add](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/b2%20-%20call%20graph.png?raw=true)

**3. Git history (co-change)**

![Files that co-change with Prefs.java (166 commits)](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/b2%20-%20CoChange%20prefs%20.png?raw=true)

![Files that co-change with Options.java (94 commits)](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/b2%20-%20CoChange%20options.png?raw=true)

These are the files most often changed in the same commits as `Prefs.java` (166 commits) and `Options.java` (94 commits):

| With `Prefs.java` | % of commits | With `Options.java` | % of commits |
|---|---|---|---|
| `ij/ImageJ.java` | 95% | `ij/ImageJ.java` | 81% |
| `ij/macro/Functions.java` | 42% | `ij/Prefs.java` | 55% |
| `ij/plugin/Options.java` | 31% | `ij/plugin/frame/RoiManager.java` | 48% |
| `ij/IJ.java` | 29% | `ij/plugin/frame/Recorder.java` | 43% |
| `ij/Menus.java` | 24% | | |

`Prefs` and `Options` often change together (55%), which supports putting both in the SIS. `Functions.java` is the macro language. It changes with `Prefs` 42% of the time because it gives macros access to preferences, a coupling that the static tools don't make obvious. The top two results, `release-notes.html` (96%) and `ImageJ.java` (95%), are mostly noise, because every release updates the notes and bumps the version number in `ImageJ.java`.

**4. Keyword search**

`git grep -n "ij.Prefs" -- macros/` found macros that read and write preferences by string, e.g. `macros/FloodFillTool.txt` line 1: `call("ij.Prefs.get", "tool.flood", "8-connected")`. Neither jdeps nor the call hierarchy can see these.

![git grep results for ij.Prefs in macros/ and new Options() in ij/](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/git%20grep%20results.png?raw=true)

**AI use:** I used Claude Code to help read the code, how to checke the hierarchy of how each function and classes are called, mostly asking for methods on how I want to achieve a specific thing. I checked every suggestion against the code, and items that came from the AI rather than a tool are marked (AI) in the CIS table. The prompts themselves were drafted in another AI chat. Example of the prompt I used:

> **Prompt 1 (build and tools):** "I'm doing an individual impact analysis assignment (WIF3005, Software Maintenance, UM) on our group's fork of ImageJ (this repo, krup13/ImageJ-SME), graphs/screenshots committed to `docs/impact-analysis/s2197634/`. My change request: "Add Edit > Options > Export Preferences and Import Preferences, so users can save their settings (IJ_Prefs.txt) to a file and load them on another computer." I have decided to classified as perfective. What I have done so far is, Compile the ij/ sources with javac into a separate folder (build-jdeps) so jdeps can see every class. Then, Run: jdeps -verbose:class -filter:none build-jdeps, filtered to lines ending "-> ij.Prefs", and it gave me the count. After that, I ran the git co-change analysis for ij/Prefs.java and ij/plugin/Options.java (files that change in the same commits, with percentage of commits)"


## B3. CIS with ripple levels

| Component | Dependency type | Level | How found | Action |
|---|---|---|---|---|
| `ij/Prefs.java` | – | 0 (SIS) | Keyword search, Javadoc | Modify |
| `ij/plugin/Options.java` | – | 0 (SIS) | UI trace | Modify |
| `IJ_Props.txt` | – | 0 (SIS) | UI trace | Modify |
| `ij/ImageJ.java`, `run()` line 868 | Call (`savePreferences()`) | 1 | Call hierarchy, jdeps | Retest |
| `ij/plugin/ImageJ_Updater.java`, `run()` line 78 | Call (`savePreferences()`) | 1 | Call hierarchy | Retest |
| `ij/Menus.java`, `addSubMenu()` lines 482–505 | Configuration (reads `options01` to `options99` until the first gap) | 1 | Reading how `IJ_Props.txt` is loaded | Retest |
| `ij/IJ.java`, `runPlugIn()` line 203 | Call by reflection (`Class.forName`) | 1 | Reading the code (jdeps showed 0 dependents) | Retest |
| `Menus`, `ImageJ`, `Analyzer`, `ParticleAnalyzer`, `ImportDialog`, `PlotWindow`, `NewImage` | Data (their keys are written on export and read back on import) | 1 | jdeps | Retest |
| `ij/OtherInstance.java`, `isRMIEnabled()` | Data (reads the "single instance listener" option straight from `IJ_Prefs.txt`) | 1 | Find All References on `getPrefsDir()` (AI) | Retest |
| 55 classes that read keys with `Prefs.get...` | Data (their values change after an import) | 1 | Keyword search | Retest a sample |
| `ij/plugin/Commands.java`, `run("quit")` line 45 | Call (`ImageJ.quit()`) | 2 | Call hierarchy | Retest |
| `ij/macro/Functions.java` | Call / co-change | 2 | Git co-change, 42% (AI) | Retest |
| `macros/FloodFillTool.txt`, `macros/Overlay Editing Tools.txt` | Data (`call("ij.Prefs.get", ...)` by string) | 2 | Keyword search | Retest |

The ripple graph shows how the change spreads from the SIS (red) to level 1 (yellow) and level 2 (blue). Grey dashed boxes are false positives and the purple dotted box is a possible DIS.

![Ripple graph from the SIS (red) to level 1 (yellow) and level 2 (blue), with false positives (grey dashed) and a possible DIS (purple dotted)](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/b3%20-%20ripple%20graph.png?raw=true)

All three graphs (call graph, ripple graph and PDG) were drawn with Mermaid (mermaid.live).

## B4. Check your estimate

I traced the File > Quit path by hand from level 2 down to the SIS:

1. `ij/plugin/Commands.java` line 45: `run("quit")` calls `ij.quit()` (level 2).
2. `ij/ImageJ.java` line 704: `quit()` starts a thread called "Quit", which runs `ImageJ.run()` (line 828). At line 868 it calls `Prefs.savePreferences()` (level 1).
3. `ij/Prefs.java` line 491: `savePreferences()` gathers every setting held in memory. At lines 527–534 it either deletes the file (if `resetPreferences` is set) or calls `savePrefs(prefs, path)`, which overwrites `IJ_Prefs.txt` (SIS).

This trace showed me a problem that none of the tools pointed out. If Import just copied a file over `IJ_Prefs.txt`, quitting ImageJ would overwrite it with the old settings still in memory, and the import would be lost without any warning. Most settings are also loaded into static fields at startup, so an import can only take effect after a restart. So the implementation needs an "imported" flag, checked in the same place as `resetPreferences`, and a message that asks the user to restart.

I confirmed this by running ImageJ from the fork. With ImageJ open, I appended the line `test.import=hello` to `IJ_Prefs.txt` from PowerShell (`Add-Content`):

![IJ_Prefs.txt with the test.import=hello line added while ImageJ is running](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/b4%20-%20test%2C%20before%20quitting.png?raw=true)

After File > Quit, the line was gone, because `savePreferences()` rewrote the file from memory:

![IJ_Prefs.txt after File > Quit, with the test.import line gone and a new timestamp](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/b4%20-%20test%2C%20after%20quitting.png?raw=true)

The program dependency graph of `savePreferences()` shows where that check has to go. Solid edges are data dependencies and dashed edges are control dependencies. The write at S7 depends on `path` from S3 and S4, and the only thing that controls it is P1, so the new check has to go on the false branch of P1.

![Program dependency graph of Prefs.savePreferences() with the new importPending check on the false branch of P1](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/b4%20-%20pdg%20savePreferences.png?raw=true)

Likely false positives:

- `ij/plugin/tool/BrushTool.java` and `OverlayBrushTool.java` contain `new Options()`, which a keyword search for "Options" picks up. It is really an unrelated inner class (`BrushTool.java` line 245: `class Options implements DialogListener`), and jdeps lists it separately as `BrushTool$Options`:

  ![jdeps listing the inner classes BrushTool.Options and OverlayBrushTool.Options as separate classes](https://github.com/krup13/ImageJ-SME/blob/assignment_khaira/docs/impact-analysis/s2197634/b4%20-%20jdeps%20brush%20tool%20option.png?raw=true)
- `ij/ImageJApplet.java` also calls `ij.quit()`, so it looks like a level 2 dependent of the quit path. Browsers and recent Java versions no longer support applets, so this path never runs.
- Most of the 121 classes that jdeps lists only read unrelated static fields like `Prefs.blackBackground`, so export and import don't affect them.

Possible missing items (DIS):

- Third-party plugins and user macros that store their own `pref.` keys. `savePluginPrefs()` (line 674) copies all of these into the file, so they will be exported and imported too. Their code lives outside this repository (e.g. Fiji plugins), so none of the tools I ran can find them.
- Other files in the preferences folder. Macros can get that folder with `getDirectory("preferences")` (`ij/IJ.java` line 1885) and save their own files there. A user might expect these to move with an export, but they are not part of `IJ_Prefs.txt`.

## B5. Effort, risk and tool reflection

The change needs 3 components modified (`Prefs.java`, `Options.java`, `IJ_Props.txt`) and 14 named components retested (10 at level 1, 4 at level 2), plus a sample of the 55 classes that read preference keys.

I used the Chapter 6 metrics, with a predicted AIS of 3 and 17 named components in the CIS:

- ChangeRate = |CIS| / |System| = 17 / 441 Java files (355 in `ij/`, 85 tests and `module-info.java`), about 3.9%, so the change only reaches a small part of the system.
- S-Ratio = |AIS| / |CIS| = 3 / 17, about 0.18, and the predicted precision is the same. It is low because most CIS items only need retesting, which is normal for a hub class like `Prefs`.
- Predicted recall = |CIS ∩ AIS| / |AIS| = 3 / 3 = 1, but only if the DIS turns out to be empty. The possible DIS items above make that uncertain.

I rate the risk as medium. It is not low for three reasons. `Prefs` has 121 dependents. The change refactors `savePreferences()`, which runs on every quit and before every update. And the trace in B4 found a way to lose data silently if the design is wrong. Imported files could also come from older ImageJ versions, or not be preference files at all. It is not high because the change is mostly additive: the existing keys and the file format stay the same, and `Prefs.get()` already falls back to defaults when a key is missing.

In terms of Hassan and Holt's change propagation heuristics, jdeps and the call hierarchy use entity information (call/use/define), git co-change uses historical information, and keyword search uses textual information. The repository has very little developer information to use, because 97% of the commits are by the original author.

| Tool | Strength | Limitation |
|---|---|---|
| jdeps | Exact class dependencies from compiled code, for the whole codebase in seconds. It isn't fooled by name clashes like `BrushTool.Options` | Only works at class level, so it can't say which method is used. It misses reflection (0 dependents for `Options`) and non-Java files like `IJ_Props.txt` and macros |
| VS Code Call Hierarchy | Method-level precision (exactly 2 callers of `savePreferences()`) and easy to follow level by level | Misses calls made by string, like macros and `IJ.runPlugIn`. It also over-reports for `Runnable.run()`, listing every JDK caller under `ImageJ.run()` while missing the real trigger, `ImageJ.quit()` starting a thread |
| Git co-change | Shows coupling that the static tools don't, like `Functions.java` at 42% | Noisy here because one maintainer commits large release snapshots, and `ImageJ.java` changes in 95% of commits only because of the version number |
| Keyword search | Searches config files and macros as well as Java code | Matches names, not meaning, so it gives false positives like `BrushTool.Options` |
| AI assistant | Quickly suggests hidden paths to check, like `OtherInstance` and the overwrite on quit | Can be wrong or make things up, so every suggestion had to be checked against the code |
