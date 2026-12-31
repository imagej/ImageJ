# ImageJ Copilot Instructions

## Build, Test, and Lint Commands

### Maven
```bash
# Compile and package ImageJ into a JAR file
mvn

# Compile and run ImageJ
mvn -Pexec

# Generate Javadoc
mvn javadoc:javadoc

# Run tests (note: tests are skipped by default in pom.xml)
mvn test
```

### Ant
```bash
# Compile the source code
ant compile

# Build ij.jar
ant build

# Build and run ImageJ
ant run

# Run unit tests
ant run-tests

# Clean build artifacts
ant clean

# Generate Javadoc
ant javadocs
```

### Manual Compilation (without Maven/Ant)
If Maven or Ant are not available, you can compile directly with javac:
```bash
# Requires JDK 8+ (JDK 21+ needs -source 8 -target 8 instead of 1.6)
mkdir build
javac -d build -source 8 -target 8 -encoding utf-8 `
  ij\*.java ij\gui\*.java ij\io\*.java ij\macro\*.java `
  ij\measure\*.java ij\process\*.java ij\text\*.java ij\util\*.java `
  ij\plugin\*.java ij\plugin\filter\*.java ij\plugin\frame\*.java ij\plugin\tool\*.java
```

**Note:** JDK 21+ produces warnings about deprecated Applet API and obsolete source/target options, but compilation succeeds.

### Running Individual Tests
Tests use JUnit 4. To run a specific test class:
```bash
# With Maven (after enabling tests in pom.xml)
mvn test -Dtest=ArrowTest

# With Ant (runs all tests)
ant run-tests
```

**Note:** Tests are located in `tests/` directory and follow the package structure of `ij/`. Test classes end with `Test.java`.

## High-Level Architecture

### Core Packages

- **`ij/`** - Core utility classes including `IJ` (static utilities), `ImagePlus` (image wrapper), `ImageStack` (stack data), `Macro` (macro engine), `Prefs` (preferences), and `WindowManager`
- **`ij/gui/`** - GUI components: `ImageWindow`, `ImageCanvas`, `Roi` (regions of interest), `Plot`, `GenericDialog`, and ROI types (EllipseRoi, PolygonRoi, etc.)
- **`ij/process/`** - Image processing: `ImageProcessor` hierarchy (`ByteProcessor`, `ShortProcessor`, `FloatProcessor`, `ColorProcessor`), `ImageStatistics`, `AutoThresholder`, `FHT` (Fourier)
- **`ij/io/`** - File I/O: `Opener`, `FileSaver`, `ImageReader`, `ImageWriter`, format-specific decoders/encoders
- **`ij/measure/`** - Measurement: `ResultsTable`, `Calibration`, `CurveFitter`, `Measurements`
- **`ij/macro/`** - Macro interpreter: `Interpreter`, `MacroRunner`, `Functions`, `Tokenizer`
- **`ij/plugin/`** - Plugin implementations: readers/writers, converters, tools, and frames (RoiManager, ThresholdAdjuster, etc.)
- **`ij/plugin/filter/`** - Image filters implementing `PlugInFilter`: `Filters`, `ParticleAnalyzer`, `GaussianBlur`, `Binary`, etc.
- **`ij/util/`** - Utilities: `Tools`, `ArrayUtil`, `IJMath`, `ThreadUtil`

### Plugin System

ImageJ uses a plugin-based architecture:

1. **`PlugIn` interface** (`ij.plugin.PlugIn`) - For plugins that acquire/display images
   - `run(String arg)` - Main entry point
   - Used by: importers, exporters, utilities, dialog-based tools

2. **`PlugInFilter` interface** (`ij.plugin.filter.PlugInFilter`) - For image processing filters
   - `setup(String arg, ImagePlus imp)` - Returns capability flags
   - `run(ImageProcessor ip)` - Process the image
   - Capability flags: `DOES_8G`, `DOES_16`, `DOES_32`, `DOES_RGB`, `SUPPORTS_MASKING`, `STACK_REQUIRED`, etc.

Plugins are registered via:
- **`IJ_Props.txt`** - Menu configuration file (in root, included in ij.jar)
- Format: `menu01="Command Name",ClassName("argument")`
- Supports popup menus, File/New, File/Import, File/Save As, Edit, Image, Process, Plugins, etc.

### Image Data Flow

1. **`ImagePlus`** - Main image container (holds `ImageProcessor` + metadata)
2. **`ImageStack`** - Multi-slice data (for stacks)
3. **`ImageProcessor`** - Abstract base for pixel operations
   - `ByteProcessor` - 8-bit grayscale/indexed
   - `ShortProcessor` - 16-bit grayscale
   - `FloatProcessor` - 32-bit float
   - `ColorProcessor` - RGB color

### Key Design Patterns

- **Static-heavy codebase** - Many utility methods in `IJ` class
- **Event listeners** - `IJEventListener`, `CommandListener`, `ImageListener`
- **Undo support** - `Undo` class manages undo/redo stack
- **Preferences** - `Prefs` class handles user preferences (stored in `IJ_Props.txt` format)

## Key Conventions

### Java Version Targeting
- **Target**: Java 1.6 compatibility (source/target 1.6)
- **Build**: Requires JDK 8 or 11 for building
- **Module info**: `module-info.java` present for Java 9+ compatibility

### Security: Path Validation
ImageJ includes path validation to prevent path traversal attacks:

- **`PathValidator` class** (`ij/io/PathValidator.java`) provides:
  - `validateReadPath(String path)` - Validates paths for file reading
  - `validateWritePath(String path, String allowedBaseDir)` - Validates paths for writing within a base directory
  - `isAccessibleDirectory(String dirPath)` - Checks directory accessibility
  - `ensureDirectoryExists(String dirPath)` - Creates directories if needed
  
- **Integration points**:
  - `OpenDialog` - Validates all file paths before opening
  - `SaveDialog` - Validates save paths against allowed base directory
  - `FileSaver` - Validates paths before saving
  - `Opener` - Validates paths when opening files

When implementing new file I/O operations, always use `PathValidator` to sanitize paths:
```java
String validatedPath = PathValidator.validateReadPath(userPath);
if (validatedPath == null) {
    IJ.error("Invalid path", "The specified path is invalid or inaccessible.");
    return;
}
// Use validatedPath for file operations
```

### Naming Conventions
- Plugin classes often end with descriptive suffixes: `_Reader`, `_Writer`, `Tool`, `Dialog`, `Filter`
- Test classes end with `Test.java`
- Constants are `UPPER_CASE` with descriptive names

### Testing Conventions
- Tests are in `tests/` directory mirroring `ij/` package structure
- `ij.Assert` helper class provides `assertFloatArraysEqual()`, `assertDoubleArraysEqual()`, `assertArraysSame()`
- `ij.IJInfo` has flags for controlling test execution:
  - `RUN_GUI_TESTS` - Set to `true` to enable GUI-dependent tests
  - `RUN_ENHANCED_TESTS` - Set to `true` to enable enhanced tests
- Tests use JUnit 4 (`org.junit.*`)

### Plugin Development
- Plugins must be public classes with a no-arg constructor
- Plugin arguments come from `IJ_Props.txt` or `plugins.config` in JARs
- Filters should declare supported image types via `setup()` return flags
- Use `GenericDialog` or `NonBlockingGenericDialog` for plugin dialogs

### Image Processing
- Image processors lock pixels during processing
- `ImageProcessor.getPixels()` returns the raw pixel array
- ROI operations use `Roi` class and its subclasses
- Stack operations iterate through slices via `ImageStack`

### Macro System
- Macro language is JavaScript-like
- `Macro` class compiles and executes macros
- Startup macros in `macros/StartupMacros.txt`
- Macro functions extend via `MacroExtension` interface
