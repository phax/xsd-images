# xsd-images - notes for Claude

Command line tool that renders PNG and SVG diagrams (XMLSpy style) of XML Schema element fragments. User
documentation, the diagram notation and the "News and noteworthy" section are in `README.md`.

- Build: `mvn clean install` with JDK 21 (`java.version` 21). Parent `com.helger:parent-pom`, ph-commons BOM imported,
  JUnit 4. The shaded executable JAR is `target/xsd-images-<version>-shaded.jar` (main class
  `com.helger.xsdimages.cli.XsdImagesCli`).
- Schema model: `phoxtrot-xsd` (`../phoxtrot`, version in the `phoxtrot.version` property). Diagrams are built only from
  its read-only view API (`XsdSchema.getView ()`, `XsdSchemaView`, `Xsd*View`); never from internals. Compilation uses
  `XsdFileAccess.LOCAL_FILES`. phoxtrot is strict: unresolved components and UPA violations fail compilation; an import
  without `schemaLocation` needs the schema as an extra command line argument.
- Identity matters: one `XsdSchemaView` instance per run. `FragmentLocator.isGlobal` (reference arrow) compares the
  element view with `getElement (name)` by identity, `DiagramBuilder` detects recursive types by identity of
  `XsdComplexTypeView`; both rely on the view caching its element and type views.
- Packages below `com.helger.xsdimages` (dependencies only point downwards in this list, never back up):
  - `cli`: `XsdImagesCli` (picocli), the only place that knows all other packages; the root package only has
    `XsdImagesVersion` and `ControlCharHelper`.
  - `render.png` / `render.svg`: one sub package per image format, each with its `IDiagramCanvas` implementation
    (`Graphics2DCanvas`, `SvgCanvas`) and a writer (`PngDiagramWriter`, `SvgDiagramWriter`). A new format is a new sub
    package plus an `EImageFormat` constant and a `case` in the CLI.
  - `render`: `DiagramStyle` (sizes, fonts, colours shared by layout and renderer; a size used by both belongs there),
    `DiagramLayout` (measure + place) producing a `DiagramGeometry` (one package private `NodeGeometry` per node, by
    identity), `DiagramRenderer` (draws a geometry on an `IDiagramCanvas`), `EImageFormat`. The renderer must only
    use the canvas operations, so all formats stay identical; SVG text gets the Java2D measured width as
    `textLength`. Layout and renderer must agree on what is drawn below a box (`DiagramLayout.getExtraLines`).
  - `diagram`: the layout free model `DiagramNode` (+ `ENodeKind`) and `DiagramBuilder` (view -> node tree, depth
    limited by `DiagramOptions.depth`, recursion stops at a type already on the path), `EDiagramVariant`.
  - `schema`: `FragmentLocator` (path -> `XsdFragment`) on the phoxtrot view. A path starts at a global element
    (`locate`) or a named complex type (`locateType`); a fragment is either an element or a type (exactly one set) and
    a type root is drawn as a `TYPE_FRAME` root node. Type paths get the file name prefix `type.`.
  Keep layout state out of `DiagramNode` and format specifics out of `render`.
- Variants are presets of `DiagramOptions` in `EDiagramVariant`; the variant ID is the file name suffix. A new variant
  needs the README table and the `--variant` description updated.
- Tests: `src/test/resources/xsd/main.xsd` (imports `other.xsd`) covers the constructs the diagrams distinguish
  (`xsd11.xsd` is valid only as XSD 1.1); keep it
  a valid schema (phoxtrot checks UPA). Test packages mirror the main packages; `schema.TestSchemas` compiles the test
  schema for all of them. The CLI is tested in-process via `XsdImagesCli.createCommandLine ()`. Real world schemas for
  manual checks: `../ph-ebinterface` (single file), `../ph-ubl` (its UBL 2.1-2.5 XSD copies have the
  CCTS, xmldsig and XAdES schemas removed - a ph-ubl choice, not a UBL property - so pass them from `../ph-xsds`, see
  README).
- Exit codes: `XsdImagesCli.EXIT_*` (0/1/2/3), documented in README. A PNG over the pixel limit
  (`PngDiagramWriter`, default half the heap, `--max-pixels`) throws `DiagramTooLargeException` before the image is
  allocated; the CLI skips that file, writes the rest and exits with 3.
- Security (README "Security"): phoxtrot never loads external entities, external DTDs or network resources; the CLI
  sets `XsdFileAccess.LOCAL_FILES` and `setKeepDocumentation (false)` explicitly (the entity settings are not
  configurable in phoxtrot 0.6.0). `DiagramBuilder` counts nodes (`DEFAULT_MAX_NODES`, `--max-nodes`) and throws
  `DiagramTooLargeException`, like the PNG pixel limit; the CLI skips such diagrams and exits with 3. Text from schema
  values goes through `ControlCharHelper.getEscaped` (builder: `_getDisplayLine`, wildcard label; CLI: `_safe` for every
  error message). Keep that for any new schema derived text. `controlchars*.xsd` (XML 1.1) test it.
- Release: Maven Central via the parent POM like the other `com.helger` projects (repository `phax/xsd-images`), CI in
  `.github/workflows` (copied from phoxtrot). The shaded JAR is attached to the GitHub release by hand - the Docker
  image needs it. Only the CLI is public interface (README says so); the Java classes are not a stable API.
- Docker: `docker/Dockerfile` follows the phoxtrot/ph-schematron images (Temurin 25 JRE, blocked eMudhra certificates,
  AOT training run, `/data` workdir, same JVM options in training run and `ENTRYPOINT`). It only downloads the shaded JAR
  of the GitHub release tag `xsd-images-<version>` and the training schemas (`src/test/resources/xsd`) of that tag -
  moving or renaming those test files, the repository or the tag format breaks the image build. `docker/.dockerignore`
  excludes the whole context. Text rendering needs fonts: the Temurin image has DejaVu via fontconfig.
