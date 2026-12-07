# xsd-images

Command line tool that renders PNG diagrams of XML Schema element fragments, in the style of the
XMLSpy schema diagrams used in specification documents (e.g. the ebInterface documentation).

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

Build with JDK 21 and Maven: `mvn clean install`. The executable JAR is
`target/xsd-images-<version>-shaded.jar`.

```
java -jar xsd-images-<version>-shaded.jar [options] XSD...
```

| Option | Description |
|--------|-------------|
| `XSD...` | The schema documents; the first is the entry document. Further documents add their components, which is needed for imports without `schemaLocation` |
| `-e`, `--element PATH` | Element path of a fragment, repeatable. The first name is a global element, every further one a child element of the previous one's type, e.g. `Invoice/Delivery/Address`. A name is a local name or `{namespace}local` |
| `-a`, `--all` | Render every global element that has child elements or attributes |
| `--variant V[,V...]` | The image variants, see above |
| `-d`, `--depth N` | Element levels expanded by `expanded` and `full`. Default: 3 |
| `-o`, `--output-dir DIR` | Output directory, created if missing. Default: current directory |
| `-s`, `--scale FACTOR` | Image scale factor (0 &lt; FACTOR &le; 10). Default: 2 |
| `--background RRGGBB` | Background colour. Default: `E6F0FA` (light blue); e.g. `E8F5E9` for light green |
| `--xsd-version 1.0\|1.1` | XSD version used to compile the schema. Default: 1.0 |

The PNG files are named `<path with "." as separator>-<variant>.png`, e.g.
`Invoice.Delivery.Address-collapsed.png`. Names that would collide get a numeric suffix.

Exit codes: 0 success, 1 invalid schema or element path not found, 2 invalid command line,
3 technical error (e.g. a missing file).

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
java -jar xsd-images.jar ebinterface-6.1.xsd -e Invoice/CurrencyExchangeInformation --variant full -o examples
java -jar xsd-images.jar ebinterface-6.1.xsd -e Invoice/Details/ItemList/ListLineItem --variant types -o examples
java -jar xsd-images.jar ebinterface-6.1.xsd -e Invoice/Details/ItemList/ListLineItem/ReductionAndSurchargeListLineItemDetails --variant expanded -o examples
```

`Invoice`, variant `collapsed`:

![Invoice - collapsed](examples/Invoice-collapsed.png)

`Invoice`, variant `attributes`:

![Invoice - attributes](examples/Invoice-attributes.png)

`Invoice/CurrencyExchangeInformation`, variant `full` (depth 3):

![CurrencyExchangeInformation - full](examples/Invoice.CurrencyExchangeInformation-full.png)

`Invoice/Details/ItemList/ListLineItem`, variant `types`:

![ListLineItem - types](examples/Invoice.Details.ItemList.ListLineItem-types.png)

`Invoice/Details/ItemList/ListLineItem/ReductionAndSurchargeListLineItemDetails`, variant `expanded`
(depth 3) - a repeating choice whose third option extends a base type:

![ReductionAndSurchargeListLineItemDetails - expanded](examples/Invoice.Details.ItemList.ListLineItem.ReductionAndSurchargeListLineItemDetails-expanded.png)

## Limitations

* Element names are shown with their local name only.
* Substitution group members, identity constraints, assertions and named model groups are not shown
  separately (model groups appear inlined as compiled).
* Diagrams can only start at an element, not at a type.

# News and noteworthy

v0.1.0 - work in progress
* Initial version: PNG diagrams of element fragments of an XML Schema in the variants `collapsed`, `expanded`, `attributes`, `types` and `full`

---

My personal [Coding Styleguide](https://github.com/phax/meta/blob/master/CodingStyleguide.md) |
It is appreciated if you star the GitHub project if you like it.
