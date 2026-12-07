# xsd-images

Command line tool that renders PNG or SVG diagrams of XML Schema element and type fragments, in the style
of the XMLSpy schema diagrams used in specification documents (e.g. the ebInterface documentation).

The source is the compiled XML Schema itself: the schema is compiled with
[phoxtrot](https://github.com/phax/phoxtrot) (`phoxtrot-xsd`), `xs:import` and `xs:include` of local
files are followed, and the diagrams are drawn from the resulting component model. Nothing is read
from the network.

## Diagram notation

| Element | Meaning |
|---------|---------|
| Solid box | Mandatory (`minOccurs` &ge; 1) |
| Dashed box or connector | Optional (`minOccurs="0"`) |
| Double box with `min..max` below | Repeating (`maxOccurs` &gt; 1, `∞` for `unbounded`) |
| Octagon with a line and three dots | `xs:sequence` |
| Octagon with a switch | `xs:choice` |
| Octagon with three parallel lines | `xs:all` |
| Dashed grey frame with title | The named complex type of the element left of it |
| Three lines top left in a box | The element has text content (simple or mixed content) |
| Small arrow bottom left in a box | Reference to a global element declaration |
| `[+]` / `[-]` | Element or attributes that have content, collapsed / expanded |
| `any ...` box | Element wildcard (`xs:any`) with its namespace constraint |
| `attributes` box | The attributes of the type; solid rows are required, dashed rows optional |
| Italic element name | Abstract element |
| `(recursive)` | Not expanded because the type is already expanded on the path |

Content models are shown as compiled: a type derived by extension shows the base type's content
model followed by its own, each as a nested sequence.

## Image variants

Each fragment is rendered in one or more variants; the variant is the suffix of the file name.

| Variant | Content |
|---------|---------|
| `collapsed` | The element, its type frame and its direct children (collapsed) |
| `expanded` | Expanded up to `--depth` element levels |
| `attributes` | Like `collapsed`, with the attribute list (name, type, default/fixed value) |
| `types` | Like `collapsed`, with type name, built-in base, facets and enumerations below each element |
| `full` | Expanded up to `--depth` levels, with attributes, types and facets |

Default: `collapsed,expanded,attributes,types`.

## Usage

Released versions are on Maven Central as `com.helger:xsd-images`; the executable JAR is the one with
the classifier `shaded` (`xsd-images-<version>-shaded.jar`), which is also attached to every GitHub
release. To build it yourself, use JDK 21 and Maven: `mvn clean install` creates
`target/xsd-images-<version>-shaded.jar`. Only the command line is a public interface; the Java classes
may change in any version.

```
java -jar xsd-images-<version>-shaded.jar [options] XSD...
```

| Option | Description |
|--------|-------------|
| `XSD...` | The schema documents; the first is the entry document. Further documents add their components, which is needed for imports without `schemaLocation` |
| `-e`, `--element PATH` | Element path of a fragment, repeatable. The first name is a global element, every further one a child element of the previous one's type, e.g. `Invoice/Delivery/Address`. A name is a local name or `{namespace}local` |
| `-t`, `--type PATH` | Path of a fragment that starts with a named complex type, repeatable. The first name is the type, every further one a child element like for `--element`, e.g. `AddressType` or `AddressType/Street`. This reaches content that no global element leads to |
| `-a`, `--all` | Render every global element that has child elements or attributes |
| `--all-types` | Render every named complex type that has child elements or attributes (simple types have no structure to draw) |
| `--variant V[,V...]` | The image variants, see above |
| `-f`, `--format F[,F...]` | The image formats: `png`, `svg` or both. Default: `png` |
| `-d`, `--depth N` | Element levels expanded by `expanded` and `full`. Default: 3 |
| `-o`, `--output-dir DIR` | Output directory, created if missing. Default: current directory |
| `-s`, `--scale FACTOR` | Scale factor of PNG images (0 &lt; FACTOR &le; 10); SVG images have their natural size. Default: 2 |
| `--max-nodes N` | Maximum number of nodes (boxes) of one diagram. Larger diagrams are skipped with an error, the other diagrams are written. Default: 100000 (a UBL invoice expanded four levels deep has about 10000) |
| `--max-pixels N` | Maximum number of pixels (width &times; height) of a PNG image. Larger images are skipped with an error, the other images are written. Default: as many as fit into half of the maximum Java heap |
| `--background RRGGBB` | Background colour. Default: `E6F0FA` (light blue); e.g. `E8F5E9` for light green |
| `--xsd-version 1.0\|1.1` | XSD version used to compile the schema. Default: 1.0 |

The files are named `<path with "." as separator>-<variant>.<format>`, e.g.
`Invoice.Delivery.Address-collapsed.png`. Paths that start with a type get the prefix `type.`, e.g.
`type.AddressType-collapsed.png`, so that an element and a type with the same name do not collide.
Names that would collide nevertheless get a numeric suffix.

The diagram of a type starts with the type frame; its child elements are the first element level, so
`--depth` counts the element levels below the type.

SVG images contain the same drawing as the PNG images, with real text. The font is chosen by the
viewer (Arial, Helvetica or another sans serif font), so every text carries the width measured when
laying out the diagram (`textLength`) and always fits its box.

Exit codes: 0 success, 1 invalid schema or element path not found, 2 invalid command line,
3 technical error (e.g. a missing file, or a diagram or PNG image that was too large and was skipped).

Very large diagrams (e.g. UBL documents expanded several levels deep) are better created as SVG: a
PNG image of hundreds of thousands of pixels in height is not only too large for the Java heap but
also for most image viewers.

### Docker

`docker/Dockerfile` builds the image `phelger/xsd-images` with the client (Eclipse Temurin 25 JRE); the arguments of
`docker run` after the image name are passed to the client. Mount the files to work on to `/data`, the working
directory of the image:

```
docker run --rm -v "$PWD:/data" phelger/xsd-images ebinterface-6.1.xsd --all --format png,svg -o images
docker run --rm -v "$PWD:/data" phelger/xsd-images ebinterface-6.1.xsd -e Invoice/Details --variant full -o images
```

Only files below the mounted folder are visible, so imported and included schemas must be inside it too, and the output
directory is relative to it. Add `--user "$(id -u):$(id -g)"` to create the images with your own user instead of root.
The exit code of the client is the exit code of `docker run`.

`docker/build-all.sh [version]` (run from `docker/`) builds the image of a released version for linux/amd64 and
linux/arm64 and pushes it, tagged `<version>` and `latest`; without the parameter, the version set in the script is
used. The `Dockerfile` (build argument `VERSION`, required) always downloads `xsd-images-<version>-shaded.jar` from the
GitHub release of the tag `xsd-images-<version>`. A local build is never used, so that no local files end up in the
image. Pushing needs a `docker login` first. The image contains an AOT cache of JDK 25 (classes loaded and linked ahead
of time), created when the image is built by a training run (all diagrams of the test schema of the release) - every
run starts considerably faster.

### Examples

ebInterface 6.1:

```
java -jar xsd-images.jar ebinterface-6.1.xsd -e Invoice -e Invoice/Details/ItemList/ListLineItem -o images
```

UBL 2.4 from [ph-ubl](https://github.com/phax/ph-ubl): its XSD copies do not contain the CCTS
module, XML Digital Signature and XAdES schemas (they are taken from the
[ph-xsds](https://github.com/phax/ph-xsds) artefacts instead), and import them without
`schemaLocation`. These schemas must therefore be passed as additional documents. The official
OASIS distribution contains them and needs no extra documents:

```
java -jar xsd-images.jar UBL-Invoice-2.4.xsd CCTS_CCT_SchemaModule.xsd xmldsig-core-schema.xsd \
  XAdES01903v132-201601.xsd XAdES01903v141-201601.xsd \
  -e Invoice/AccountingSupplierParty/Party/PostalAddress --variant collapsed,types
```

## Example images

Created from the ebInterface 6.1 schema (`ebinterface-6.1.xsd` of
[ph-ebinterface](https://github.com/phax/ph-ebinterface)) with the default scale and background,
stored in the [examples](examples) folder:

```
java -jar xsd-images.jar ebinterface-6.1.xsd -e Invoice --variant collapsed,attributes -o examples
java -jar xsd-images.jar ebinterface-6.1.xsd -e Invoice/CurrencyExchangeInformation --variant full --format png,svg -o examples
java -jar xsd-images.jar ebinterface-6.1.xsd -e Invoice/Details/ItemList/ListLineItem --variant types -o examples
java -jar xsd-images.jar ebinterface-6.1.xsd -e Invoice/Details/ItemList/ListLineItem/ReductionAndSurchargeListLineItemDetails --variant expanded -o examples
java -jar xsd-images.jar ebinterface-6.1.xsd -t AddressType --variant full -o examples
```

`Invoice`, variant `collapsed`:

![Invoice - collapsed](examples/Invoice-collapsed.png)

`Invoice`, variant `attributes`:

![Invoice - attributes](examples/Invoice-attributes.png)

`Invoice/CurrencyExchangeInformation`, variant `full` (depth 3):

![CurrencyExchangeInformation - full](examples/Invoice.CurrencyExchangeInformation-full.png)

The same as SVG:

![CurrencyExchangeInformation - full, SVG](examples/Invoice.CurrencyExchangeInformation-full.svg)

`Invoice/Details/ItemList/ListLineItem`, variant `types`:

![ListLineItem - types](examples/Invoice.Details.ItemList.ListLineItem-types.png)

`Invoice/Details/ItemList/ListLineItem/ReductionAndSurchargeListLineItemDetails`, variant `expanded`
(depth 3) - a repeating choice whose third option extends a base type:

![ReductionAndSurchargeListLineItemDetails - expanded](examples/Invoice.Details.ItemList.ListLineItem.ReductionAndSurchargeListLineItemDetails-expanded.png)

The complex type `AddressType` (`-t AddressType`), variant `full` (depth 3):

![AddressType - full](examples/type.AddressType-full.png)

## Security

xsd-images is meant for schemas you trust, like any other tool that compiles them. For schemas from
others, note:

* **What is read:** the given schema documents and every local file their `xs:import`, `xs:include`,
  `xs:redefine` or `xs:override` point to, wherever it is (absolute paths and `..` included). The
  network is never used, external entities and external DTDs are never loaded, and no file content
  other than schema components is shown. To process a schema you do not trust, use the Docker image:
  it only sees the mounted folder.
* **Resources:** a small schema can describe a diagram that grows exponentially with the depth. Such
  diagrams are stopped by `--max-nodes`, oversized PNG images by `--max-pixels`; the affected images
  are skipped and the exit code is 3.
* **Output:** SVG images contain only shapes and text - no scripts, links or external references.
  Control characters in schema values (possible in XML 1.1 schemas) are shown as `\u001b` in the
  images and in error messages, so they cannot act as terminal escape sequences.
* **Docker image:** it runs as root unless `--user "$(id -u):$(id -g)"` is given, so files created on
  the mounted folder belong to root otherwise. The image build downloads the release JAR and the
  training schemas from GitHub over HTTPS without a checksum, so it trusts the GitHub release of the
  version being built.
* **Build:** the GitHub workflows use actions pinned by version tag, not by commit SHA, like the other
  projects of this family.

## Limitations

* Element names are shown with their local name only.
* Substitution group members, identity constraints, assertions and named model groups are not shown
  separately (model groups appear inlined as compiled).
* Diagrams of simple types are not drawn; their facets appear in the `types` and `full` variants
  where the types are used.

# News and noteworthy

v1.0.0 - work in progress
* Initial version: PNG diagrams of element fragments of an XML Schema in the variants `collapsed`, `expanded`, `attributes`, `types` and `full`
* Added SVG output (`--format svg`)
* Added the Docker image `phelger/xsd-images` (`docker/Dockerfile`, `docker/build-all.sh`)
* Diagrams can start at a named complex type (`--type`, `--all-types`), for schemas that do not declare a global element for everything
* PNG images that would be too large are skipped with an error instead of running out of memory (`--max-pixels`)
* Diagrams with too many nodes are skipped with an error (`--max-nodes`), so that a small schema with an exponentially growing diagram cannot exhaust the memory
* Control characters in schema values are shown escaped in images and error messages

---

My personal [Coding Styleguide](https://github.com/phax/meta/blob/master/CodingStyleguide.md) |
It is appreciated if you star the GitHub project if you like it.
