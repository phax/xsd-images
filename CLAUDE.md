# xsd-images - notes for Claude

Command line tool that renders PNG diagrams (XMLSpy style) of XML Schema element fragments. User documentation, the
diagram notation and the "News and noteworthy" section are in `README.md`.

- Build: `mvn clean install` with JDK 21 (`java.version` 21). Parent `com.helger:parent-pom`, ph-commons BOM imported,
  JUnit 4. The shaded executable JAR is `target/xsd-images-<version>-shaded.jar` (main class `XsdImagesCli`).
- Schema model: `phoxtrot-xsd` (`../phoxtrot`, version in the `phoxtrot.version` property). Diagrams are built only from
  its read-only view API (`XsdSchema.getView ()`, `XsdSchemaView`, `Xsd*View`); never from internals. Compilation uses
  `XsdFileAccess.LOCAL_FILES`. phoxtrot is strict: unresolved components and UPA violations fail compilation; an import
  without `schemaLocation` needs the schema as an extra command line argument.
- Identity matters: one `XsdSchemaView` instance per run. `FragmentLocator.isGlobal` (reference arrow) compares the
  element view with `getElement (name)` by identity, `DiagramBuilder` detects recursive types by identity of
  `XsdComplexTypeView`; both rely on the view caching its element and type views.
- Pipeline (package `com.helger.xsdimages`): `FragmentLocator` (path -> `XsdFragment`) -> `DiagramBuilder` (view ->
  `DiagramNode` tree, depth limited by `DiagramOptions.depth`, recursion stops at a type already on the path) ->
  `DiagramLayout` (measure + place, writes the package private layout fields of `DiagramNode`) -> `DiagramRenderer`
  (Java2D, PNG via ImageIO). `DiagramStyle` holds sizes, fonts and colours shared by layout and renderer; a size used
  by both belongs there. Layout and renderer must agree on what is drawn below a box (`DiagramLayout.getExtraLines`).
- Variants are presets of `DiagramOptions` in `EDiagramVariant`; the variant ID is the file name suffix. A new variant
  needs the README table and the `--variant` description updated.
- Tests: `src/test/resources/xsd/main.xsd` (imports `other.xsd`) covers the constructs the diagrams distinguish; keep it
  a valid schema (phoxtrot checks UPA). The CLI is tested in-process via `XsdImagesCli.createCommandLine ()`. Real
  world schemas for manual checks: `../ph-ebinterface` (single file), `../ph-ubl` (its UBL 2.1-2.5 XSD copies have the
  CCTS, xmldsig and XAdES schemas removed - a ph-ubl choice, not a UBL property - so pass them from `../ph-xsds`, see
  README).
- Exit codes: `XsdImagesCli.EXIT_*` (0/1/2/3), documented in README.
