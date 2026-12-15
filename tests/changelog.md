
# Unit tests: change log

This file records every pull request that changes the unit tests or how they are built and run.
Add a new entry **at the top** each time such a PR is merged.


## Summary

| Version | Date | PR | Title | Tests run | Failures | Errors |
|---|---|---|---|---:|---:|---:|
| 2.4.0 | 15/12/2026 | #14 | Fix ImagePlus, ImageStack and LookUpTable Unit Tests | 1078 | 30 | 0 |
| 2.3.0 | 14/12/2026 | #13 | CI: run unit tests on every pull request | 1078 | 43 | 0 |
| 2.2.0 | 14/12/2026 | #11 | Improve ROI, Line, and TextRoi Unit Tests | 1078 | 43 | 0 |
| 2.1.0 | 12/12/2026 | #9 | Fix CompositeImage, VirtualStack, ResultsTable and CurveFitter Issues | 1074 | 63 | 0 |
| 2.0.0 | 12/12/2026 | #8 | Enable unit tests in Maven build | 1074 | 75 | 3 |
| 1.0.0 | 23/03/2022 | – | Tests skipped in Maven (maven.test.skip=true) | 0 | – | – |

---

## [2.4.0] – Fix ImagePlus, ImageStack and LookUpTable Unit Tests

**PR:** https://github.com/krup13/ImageJ-SME/pull/14 · **Author:** izzatulfilzah122

### Changed
- tests/ij/ImagePlusTest.java: Updated locking, short title, image type, histogram and overlay expectations. The image listener test now waits for the notification. Ignored testSetDisplayRangeDoubleDouble because of the bug below.
- tests/ij/ImageStackTest.java: Smaller slices are now expected to be padded, and invalid slice numbers to return null.
- tests/ij/LookUpTableTest.java: Updated expected pixels for the colour bar, now drawn inside a border.

### Bug found (not fixed, ij/ unchanged)
- ImagePlus.setDisplayRange(min, Double.MAX_VALUE) on an 8-bit image sets the maximum to -1. ByteProcessor.setMinAndMax rounds the value and casts it to int, which overflows. Test: testSetDisplayRangeDoubleDouble (@Ignore).

### Test results

| Test class | Tests run | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| ij.ImagePlusTest | 123 | 0 | 0 | 1 |
| ij.ImageStackTest | 27 | 0 | 0 | 0 |
| ij.LookUpTableTest | 8 | 0 | 0 | 0 |
| **Total** | **158** | **0** | **0** | **1** |

Full suite on this branch (JDK 11, macOS and Windows): 1078 tests, 30 failures, 0 errors, 2 skipped.

---

## [2.3.0] – CI: run unit tests on every pull request

**PR:** https://github.com/krup13/ImageJ-SME/pull/13  · **Author:** Khaira Nafisa

> **Notice for all members:** from now on, every pull request will show **1 red check** ("JUnit Test Report ❌").
> This is expected: it comes from the tests that are still failing, not from your PR. It does **not** block merging.
> The number of failing tests in that check should go down as each test task is merged, until it reaches 0 and the check turns green.
> Before merging, compare the failure count with the latest entry here: it should not go up.

### Added
- .github/workflows/tests.yml: new GitHub Actions workflow that runs the unit tests (`mvn -B clean test`, JDK 11, Ubuntu, with a virtual screen via `xvfb-run`) on every pull request, on pushes to master, and on manual start.
- The workflow posts a JUnit Test Report on each PR (Checks tab) with the number of tests run, passed, failed and skipped, and a note on each failing test.
- The raw test reports (target/surefire-reports) are uploaded as a downloadable artifact called surefire-reports.

### Not changed
- No tests or ImageJ code were changed. build.yml (the release workflow) is unchanged.

### Test results after merge
Tests run: 1078, Failures: 43, Errors: 0, Skipped: 1 (JDK 11, Ubuntu, GitHub Actions)

| | Before (#11) | After | Change |
|---|---:|---:|---:|
| Tests run | 1078 | 1078 | 0 |
| Failures | 43 | 43 | 0 |
| Errors | 0 | 0 | 0 |

- No change in results: this PR only adds the CI workflow and does not change any tests.

### Still open
- 43 failures remain in other test classes (see the JUnit Test Report on any PR, or the list in [2.2.0] below).

---

## [2.2.0] – Improve ROI, Line, and TextRoi Unit Tests

**PR:** https://github.com/krup13/ImageJ-SME/pull/11 · **Author:** uhhshaif

### Changed
- tests/ij/gui/RoiTest.java: Expanded Feret-value assertions to check the documented values and maximum- and minimum-diameter endpoint coordinates. Added convex-hull point-set checks and improved restoration of shared ROI and ImageJ state. Added a calibration-related test for FeretX and FeretY, which remains ignored because the current implementation returns pixel coordinates instead of calibrated coordinates.
- tests/ij/gui/LineTest.java: Strengthened line-bound, polygon, pixel and length assertions. Added zero-length and reversed-endpoint tests. Improved restoration of shared ImageJ and line settings after tests.
- tests/ij/gui/TextRoiTest.java: Improved text-bound and font/antialiasing assertions. Added setText() tests for empty and multiline text. Improved restoration of shared font settings after tests.

### Test results

**Targeted test classes on the PR branch:**

| Test class | Tests run | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| ij.gui.RoiTest | 53 | 0 | 0 | 1 |
| ij.gui.LineTest | 18 | 0 | 0 | 0 |
| ij.gui.TextRoiTest | 13 | 0 | 0 | 0 |
| **Total** | **84** | **0** | **0** | **1** |

**Full GitHub Actions test suite:**

Tests run: 1078, Failures: 43, Errors: 0, Skipped: 1.

Maven reported BUILD SUCCESS because the project is configured with maven.test.failure.ignore=true. This means the build can succeed even when some tests fail.

The 43 reported failures occurred in other test classes:

| Test class | Failures |
|---|---:|
| ij.ImagePlusTest | 12 |
| ij.gui.ShapeRoiTest | 11 |
| ij.process.ImageProcessorTest | 5 |
| ij.process.ShortProcessorTest | 4 |
| ij.gui.PolygonRoiTest | 4 |
| ij.util.ToolsTest | 2 |
| ij.ImageStackTest | 2 |
| ij.process.FloatProcessorTest | 1 |
| ij.gui.OvalRoiTest | 1 |
| ij.LookUpTableTest | 1 |
| **Total** | **43** |

### Still open
- The calibration-related Feret test remains ignored until Roi.getFeretValues() is corrected to return calibrated FeretX and FeretY coordinates as specified in its documentation.
- The 43 failures reported by the full CI suite remain unresolved. Their causes have not been investigated as part of this change.
- No production source code or official pom.xml changes were made in this PR.

---

## [2.1.0] – Fix CompositeImage, VirtualStack, ResultsTable and CurveFitter Issues

**PR:** https://github.com/krup13/ImageJ-SME/pull/9 · **Author:** Oi Zhen Hau

### Changed
- tests/ij/measure/CurveFitterTest.java (3 errors fixed): Made the input and output lists the same length.
- tests/ij/VirtualStackTest.java (4 failures fixed): Updated the expected labels, folder path and result of deleting from an empty stack.
- tests/ij/measure/ResultsTableTest.java (3 failures fixed): Updated the expected results for adding a value, rounding 4.5 and opening files.
- tests/ij/CompositeImageTest.java (5 failures fixed): Updated the channel limit from 7 to 8, and created the image directly because no window is open.

### Test results after merge
Tests run: 1074, Failures: 63, Errors: 0, Skipped: 0 (JDK 11, Windows, mvn clean test)

| | Before | After | Change |
|---|---:|---:|---:|
| Tests run | 1074 | 1074 | 0 |
| Failures | 75 | 63 | -12 |
| Errors | 3 | 0 | -3 |

### Still open
- 63 failures remain in other test classes.

---

## [2.0.0] – Enable unit tests in Maven build

**PR:** https://github.com/krup13/ImageJ-SME/pull/8 · **Author:** alysha

### Changed
- tests/ij/process/DataConstants.java: data path src/test/resources/data/ → tests/data/ (the folder that exists).
- tests/ij/measure/CalibrationTools.java: field name units → unit (Calibration has no units field).
- pom.xml: exclude ij/io/** from test compilation (TEMP; those tests need Bio-Formats, which the POM does not include).
- pom.xml: compile tests as Java 8 (<release>8</release> on default-testCompile only). This avoids the For input string: "" crash caused by the empty maven.compiler.release. Main code stays Java 1.6.
- pom.xml: maven.test.skip=true → maven.test.failure.ignore=true (tests run; failures are reported but don't fail the build).

### Test results after merge
Tests run: 1074, Failures: 75, Errors: 3, Skipped: 0 (JDK 11, Windows, mvn clean test)

| | Before | After | Change |
|---|---:|---:|---:|
| Tests run | 0 | 1074 | +1074 |
| Failures | – | 75 | |
| Errors | – | 3 | |
| Test files compiled | 0 of 85 | 49 of 85 | +49 |
| Classes not compiled | all | ij/io (36 files) | |

<details>
<summary>Results per class (43 classes)</summary>

| Test class | Tests run | Failures | Errors |
|---|---:|---:|---:|
| ij.ImagePlusTest | 123 | 12 | 0 |
| ij.gui.ShapeRoiTest | 22 | 11 | 0 |
| ij.gui.RoiTest | 52 | 9 | 0 |
| ij.gui.LineTest | 16 | 7 | 0 |
| ij.process.ImageProcessorTest | 181 | 7 | 0 |
| ij.CompositeImageTest | 29 | 5 | 0 |
| ij.VirtualStackTest | 22 | 4 | 0 |
| ij.gui.PolygonRoiTest | 24 | 4 | 0 |
| ij.process.ShortProcessorTest | 86 | 4 | 0 |
| ij.measure.CurveFitterTest | 24 | 0 | 3 |
| ij.measure.ResultsTableTest | 37 | 3 | 0 |
| ij.ImageStackTest | 27 | 2 | 0 |
| ij.gui.TextRoiTest | 12 | 2 | 0 |
| ij.util.ToolsTest | 13 | 2 | 0 |
| ij.LookUpTableTest | 8 | 1 | 0 |
| ij.gui.OvalRoiTest | 9 | 1 | 0 |
| ij.process.FloatProcessorTest | 81 | 1 | 0 |
| 26 other classes | 308 | 0 | 0 |
| **Total** | **1074** | **75** | **3** |

</details>

### Still open
- ij/io tests excluded until Bio-Formats is added (only 25 of the 36 files actually need it).
- Failures don't fail the build yet (maven.test.failure.ignore).
- 3 errors in CurveFitterTest (ArrayIndexOutOfBoundsException).
- ant run-tests runs 0 tests on Windows (build.xml L116 regex).

---

## [1.0.0] – 2022-03-23 – Starting point

Commit 77506e47 ("Add a POM for Maven support", Curtis Rueden) added maven.test.skip=true with the comment TEMP: Until unit tests errors are all resolved. From then on, Maven and CI built ImageJ without compiling or running any test.
