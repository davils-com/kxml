# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## 1.1.1 - 2026-12-29

### Changed

- **kxml builds on Kore 3.5.0, Kreate 5.12.2 and the pipeline of kotlin-workflow 2.2.0.** The API is unchanged.
  The JVM variants of every module now declare `org.gradle.jvm.version` 25, so Gradle refuses kxml on an older JDK when
  it resolves the dependencies and not at run time.
- **The build no longer reviews the two character set standards of ISO.** ISO closed the public catalog the audit of
  the standards reads, so it could not finish. What kxml decodes is unchanged.

### Fixed

- **A deeply nested XPath expression no longer overflows the stack.** The parser and the evaluator of `kxml-document`
  keep their nesting on the heap through `DeepRecursiveFunction`. An expression near the hard ceiling of
  `maximumQueryNesting`, 256 levels, needed more than 1 MiB of stack: it ended in a `StackOverflowError` on a thread of
  the JVM and ended the whole process on Kotlin/Native. The default limit of 64 levels stayed clear of that. Tests run
  such expressions on a worker thread and on a thread with 128 KiB of stack, so the test binary of `mingwX64` no
  longer reserves a larger one.
- **A failure of the platform passes through a redaction.** An `OutOfMemoryError`, a `StackOverflowError` or an
  `InterruptedException` that a predicate throws on the JVM is thrown on, and an interrupt leaves the thread
  interrupted, instead of ending in an `IllegalStateException`. The reading of an XML patch, of the expressions of a
  redaction and of base64 data catches only the refusal it expects as well.
- **The documentation says what kxml does.** The KDoc of `XmlElementBuilder.namespace` says that an empty URI undeclares
  a prefix and that the writer refuses it outside XML 1.1, that of `XmlWrapped` names maps, and the README says that
  the Wasm target is tested under Node.js ([#2](https://github.com/davils-com/kxml/issues/2)).

## 1.1.0 - 2026-12-11

### Added

- **kxml runs on Kotlin/Native.** Every module is published for `linuxX64`, `macosArm64` and `mingwX64` beside `jvm`
  and `wasmJs`, with the same API and behaviour as on the other targets. The parts that exist on the JVM only, the
  directory loader and the directory catalogs of `kxml-core`, stay there.

### Changed

- **kxml builds on Kore 3.4.1, Kreate 5.10.0, Kotlin 2.5.0 and Gradle 9.9.4**, and its pipeline runs on
  kotlin-workflow 2.0.3. Kore 3.3 brings the native targets kxml needs, and with Kore 3.4.1 the XPath functions of
  `kxml-document` read a number to the nearest double and write its shortest text the same way on every target; the
  Kotlin/Native toolchain is resolved and verified by Kreate, and Node.js gets 4 GiB of heap for the Wasm tests. kxml
  is still compiled against the API of Kotlin 2.4.
- **The build takes part in local development with Kreate.** A build installed by `kreateLocalPublish` replaces the
  released one only while local mode is on, and only through the repository of the Kreate settings plugin; the
  pipeline never uses one.
- **The pipeline checks `develop` on macOS as well**, the only host whose tests reach the `macosArm64` target, and a
  release publishes the klibs of every native target beside the JVM and Wasm artifacts.
- **The test binary of `mingwX64` reserves 8 MiB of stack**, as Linux and macOS give their main thread. An XPath
  expression at the hard ceiling of its nesting takes up to 3 MiB of stack in a debug binary of Kotlin/Native, more
  than Windows reserves for the main thread of an executable; an optimised binary stays below 768 KiB for every
  depth test of kxml.

## 1.0.3 - 2026-12-03

### Changed

- **kxml builds on Kore 3.0.0.** Kore 3.0.0 removes `contained`, which kxml never called; nothing kxml reads, writes
  or refuses changes. An application that moves to Kore 3.0.0 can keep kxml 1.0.3 on the JVM and on Wasm.
- **The entries of the version catalog are grouped and commented** after the layout of Kore.

## 1.0.2 - 2026-12-02

### Changed

- **kxml builds on Kore 2.5.2, Kreate 5.6.3 and Gradle 9.9.3**, and its pipeline runs on kotlin-workflow 1.1.4. Kore
  2.5.2 has the same API and behaviour as 2.5.0; nothing kxml reads, writes or refuses changes.
- **The code is free of IDE inspection warnings.** Values are declared in the constructor and collections are built
  with list builders; the API and the behaviour of `kxml-core`, `kxml-document` and `kxml-serialization` are unchanged
  from 1.0.1.

## 1.0.1 - 2026-11-27

### Changed

- **kxml builds on Kore 2.5.0, Kreate 5.5.2 and Gradle 9.9.2**, the versions every Davils library of this round shares,
  so an application that uses several of them resolves a single Kore. Nothing kxml reads, writes or refuses changes.
- **The Gradle wrapper waits longer and retries** when it downloads the distribution.

## 1.0.0 - 2026-11-20

The first version of kxml: the XML reader, writer and kotlinx.serialization format of an internal Davils project as
an open source library under the Apache License 2.0, for the JVM and WebAssembly, built on Kore 2.3.1 with Kreate
5.4.1.

### Added

- `kxml-core`: a namespace-aware XML 1.0 and 1.1 reader that loads external resources only through a resolver of the
  caller, refuses document type declarations by default and checks every document against `XmlLimits`; an event stream, an immutable node tree,
  diagnostics with stable codes and positions, and a writer with configurable layout.
- `kxml-serialization`: a kotlinx.serialization `StringFormat` for XML with attributes, text content, namespaces,
  wrapped and repeated lists, maps, polymorphism by attribute or element, naming strategies and decoding with
  diagnostics instead of exceptions.
- `XmlFormat.decodeOrFailure` decodes the document of an `XmlSyntaxTree`, and `XmlFormat.decodeNextOrNull` the next
  element of an `XmlReader`, so a stream of records is decoded one at a time; the diagnostics carry ranges into the
  text either way. An element with `xsi:nil="true"` decodes to `null`, and is a type mismatch where `null` is not
  allowed; with `isNilWritten`, the encoder writes `null` values that way, so `null` items of a list survive a round
  trip. `XmlPolymorphism.SchemaType` names the type of a polymorphic value in `xsi:type`, and no attribute of the
  schema instance namespace, such as `xsi:schemaLocation`, counts as an unknown property.
- `kxml-document`, the third module, holds the tools for whole documents on top of `kxml-core`. It starts with a
  read-only model of a document in document order, the base of the tools that follow.
- `XPath` evaluates XPath 1.0 on a document: every axis, the namespace nodes, the 27 functions of the core library,
  variables bound to strings, numbers and booleans, and no extension functions. `id` finds elements by `xml:id`.
  Strings are compared, measured and cut by code point and numbers are written through `ShortestDecimal` of Kore. An
  evaluation is bounded by `maximumQuerySteps`, `maximumQueryResults` and `maximumQueryStringLength` and stops with
  an `XmlDocumentLimitException`; node-sets are compared through a sorted set and strings searched in linear time, so
  no input makes an evaluation quadratic. A differential test compares the results with `javax.xml.xpath`.
- `XmlCanonicalizer` writes Canonical XML 1.0 and 1.1 and Exclusive XML Canonicalization 1.0, with and without
  comments, as UTF-8 bytes: of a whole document in one pass whose cost does not grow with the namespaces in scope, or
  of the subset an `XPath` selects, with the attributes of the XML namespace imported into orphan elements, the
  `xml:base` fixup of Canonical XML 1.1 and the InclusiveNamespaces PrefixList of the exclusive method. A document with
  a relative namespace URI is refused, and the output is bounded by `maximumOutputLength`. Whole documents are
  compared with the canonicalizers of the JDK in a differential test.
- `XmlPatch` applies the XML patch operations of RFC 5261, read from a diff document with `XmlPatch.read` or built in
  code: `<add>` with `pos` and `type`, `<replace>` and `<remove>` with `ws`, selectors that resolve unprefixed names
  through the default namespace of the diff, prefixes of added content mapped onto the declarations of the target,
  and the error conditions of section 5.1. A patch is atomic, holds at most `maximumPatchOperations` operations and
  counts its work against `maximumQuerySteps`. `XmlPatch.toDocument` writes a patch as a diff document.
- `XmlDiff` computes the patch that turns one document into another: the children of matching elements are aligned
  within `maximumDiffWork`, the operations use positional selectors in an order that keeps them valid, and an element
  whose alignment would exceed the work, whose namespace declarations changed or whose texts would join is replaced
  as a whole, so the patch stays correct and only grows coarser.
- `XmlMerger` merges layers of documents, such as defaults and overrides, onto the first one: attributes override,
  elements match by their expanded name and the key attributes of `XmlMergeOptions`, text content replaces, and a
  deletion marker removes an element. `XmlMerged` holds the merged document, the `paths` of its nodes and, by
  `originOf`, the layer every node comes from. A merge takes at most `maximumMergeLayers` layers, each within the
  depth, element and attribute limits of a reader, charges its work to `maximumQuerySteps` and its paths to
  `maximumOutputLength`, and matches elements by comparison, never by hash code, so its work grows linearly.
- `XmlRedaction`, built with `xmlRedaction`, replaces secrets in a document: the content and attributes of elements
  an `XPath` or a predicate selects, attribute values by name, texts and attribute values that match a pattern, and
  comments. A syntax tree is redacted in place, so its layout survives, and the declaration of an entity a secret
  comes from is redacted with it; a case the redaction cannot decide, such as an attribute value a DTD defaults, is
  refused instead of passed through. Rules are bounded by `maximumRedactionRules`, and a value longer than
  `maximumQueryStringLength` that a pattern would have to read fails the redaction instead of passing unread.
- All modules are Kotlin Multiplatform libraries with a `jvm` and a `wasmJs` target. Sources are decoded in common
  code, and untrusted text is escaped by `SafeText` of Kore.
- Sources of bytes are detected as Appendix F of XML 1.0 describes it and decoded strictly from UTF-8, UTF-16 and
  UTF-32 in either byte order, and from ISO-8859-1 and US-ASCII when the declaration names them. `XmlSource.of`
  takes the charset the bytes were labelled with, which, as RFC 7303 orders it, gives way to a byte order mark and
  overrides the declared encoding with an `EncodingOverridden` warning. A declared encoding that contradicts the
  bytes is refused with `EncodingMismatch`, and EBCDIC, UCS-4 in an unusual byte order and every other encoding with
  `UnsupportedEncoding`.
- `XmlLimits` gives every limit a hard ceiling, `HARD_INPUT_LENGTH`, `HARD_DEPTH`, `HARD_ELEMENTS`, `HARD_ATTRIBUTES`
  and `HARD_NAME_LENGTH`, which no preset and no configuration exceeds; the limits validate themselves when they are
  created.
- A document that declares version 1.1 is read by the rules of XML 1.1 and Namespaces in XML 1.1: NEL, U+2028 and
  CR NEL end lines, the C1 controls are refused unless they stand as character references, references to C0
  controls are allowed and a prefix may be undeclared with `xmlns:p=""`, which `XmlNamespaceBinding` now allows and
  the writer writes only into a document of XML 1.1. Other minor versions are read by the rules of XML 1.0.
- `XmlReader`, from `Xml.reader`, reads a document event by event without building its tree and stops at the first
  error; `Xml.parse` composes the tree from it without holding every event. `XmlReader.nextElement` composes only the
  next element of the current level with its ranges, so a large document can be read one element at a time.
- `XmlSyntaxTree` is the lossless syntax tree of a text: every character belongs to exactly one token, so the text of
  its root is the text again, and the rest of a text that stops being well formed becomes one `ERROR` token. It is
  read by the same rules and limits as `Xml.parse`, and every walk over it is iterative.
- `XmlSyntaxTree.edit` applies `TextEdit`s of Kore and parses only the smallest element that encloses them again, in
  the context of the XML declaration and the start tags around it, and shares the rest of the tree. A document with
  errors or a document type declaration, an edit that reaches a tag of the enclosing element and an element that is
  no longer a single element are parsed as a whole, so the result always equals a full parse of the edited text,
  with every limit charged to the whole document.
- `XmlSyntaxTree.document` gives a typed view of the tree in the new package `com.davils.kxml.core.syntax.ast`:
  `XmlDocumentSyntax` with the declarations, the version, the root element and the comments and processing
  instructions around it; `XmlElementSyntax` with the tags, the qualified name, the attributes, the child elements,
  the content and the namespaces in scope; `XmlAttributeSyntax` with the value as written, its range and the value as
  a reader reports it. Character data and values are decoded as without a document type declaration: references to
  other entities give `null` instead of a guess. The views read the tree as it is, so they also show a document with
  errors as far as it was parsed.
- `XmlEditor` in the new package `com.davils.kxml.core.syntax.edit` edits a syntax tree by small text edits that keep
  every character they do not touch, entity references included: `setAttribute`, `removeAttribute`, `setText`,
  `appendElement`, `removeElement` and `rename`. Each returns an `XmlEditResult`, the edited tree with its
  `TextEdit`s, parsed again through `XmlSyntaxTree.edit`, or the `XmlEditRefusal` that refused it.
- `XmlFormatter` in the new package `com.davils.kxml.core.syntax.format` indents element-only content by the
  `XmlEmitOptions` it is given and puts the nodes around the root on lines of their own. It changes whitespace only,
  never touches mixed content, text, references, CDATA sections or anything under `xml:space="preserve"`, and before
  it returns it reads both texts and refuses with `XmlFormatRefusal.MeaningChanged` unless they give the same
  document apart from whitespace in element-only content.
- `XmlDoctype.Internal` reads the internal subset of a document type declaration: general and parameter entities,
  attribute lists with their defaults and the normalization of their types, element types, notations and unparsed
  entities. Entities are expanded in content and in attribute values, defaults are added before namespaces are
  resolved, and parameter entities between declarations are expanded as section 2.8 of XML 1.0 describes it. After an
  undeclared or external parameter entity, later declarations are not processed, as section 5.1 requires. The
  declaration comes as `XmlEvent.DocumentType` and as `XmlDocument.doctype`, an `XmlDoctypeDeclaration` with its
  identifiers, `XmlNotation`s and `XmlUnparsedEntity`s; the syntax tree holds every declaration as a node of its own.
- `XmlLimits` bounds the internal subset with `maximumEntityDeclarations`, `maximumAttributeDeclarations`,
  `maximumEntityExpansion`, the characters all expansions of a document may produce, where every reference costs at
  least one, and `maximumEntityDepth`, each with a hard ceiling.
- The diagnostic codes `kxml.doctype.invalid-declaration`, `kxml.reference.recursive-entity`,
  `kxml.reference.misused-entity`, `kxml.reference.unresolved-entity`, `kxml.reference.unbalanced-entity`,
  `kxml.limit.entity-declarations`, `kxml.limit.attribute-declarations`, `kxml.limit.entity-expansion` and
  `kxml.limit.entity-depth`.
- `XmlDoctype.External` also reads the external subset, external parameter entities and external parsed entities,
  each through the `XmlResolver` of the configuration, which gets an `XmlResourceRequest` with the kind, the name,
  the identifiers and the base URI of the declaring resource and returns an `XmlSource` or `null` to refuse it.
  Every resource is decoded on its own and may start with a text declaration; in external resources, parameter
  entities may stand inside declarations and entity values, and conditional sections are read. `XmlSource` takes
  the `uri` it was retrieved from as the base of what it declares. `External` needs a resolver and every other
  `XmlDoctype` refuses one, reported as `kxml.config.resolver-mismatch`.
- `XmlLimits` bounds external resources with `maximumExternalResources` and `maximumExternalLength`, checked before
  a resource is decoded, reported as `kxml.limit.external-resources` and `kxml.limit.external-length`.
- `XmlCatalog` reads OASIS XML Catalogs 1.1 through an `XmlResourceLoader` and resolves external identifiers and URIs
  as sections 7.1 and 7.2 describe: `system`, `rewriteSystem`, `systemSuffix` and `delegateSystem` before `public` and
  `delegatePublic`, `uri`, `rewriteURI`, `uriSuffix` and `delegateURI`, `nextCatalog`, `group`, `prefer`, `xml:base`,
  `urn:publicid:` URNs and the normalization of identifiers of section 6. A catalog file that cannot be loaded or
  read, and an entry that is invalid, are skipped as section 8 asks and listed in `XmlCatalog.problems`.
  `XmlCatalogResolver` resolves the requests of a document through a catalog, first as written and then in absolute
  form, loads what it maps to and hands what it does not map to an optional fallback; a lookup that reaches a catalog
  file beyond the limits is refused. On the JVM, `XmlDirectoryLoader` loads `file:` URIs below one directory only,
  and `XmlCatalog.fromDirectory` and `XmlCatalogResolver.fromDirectory` keep a catalog and its resources inside it.
- `XmlResourceRequest.absoluteSystemId` gives the system identifier escaped as section 4.2.2 of XML 1.0 describes it
  and resolved against the base URI by RFC 3986, with `UriReference` of Kore.
- `XmlLimits` bounds catalogs with `maximumCatalogFiles`, the catalog files one catalog loads, and
  `maximumCatalogDepth`, the longest chain of catalog files and the most delegations of one lookup, each with a hard
  ceiling. Catalog files that refer to each other in a circle are loaded once and searched once per lookup.
- The writer writes a document whose declaration names version 1.1 by the rules of XML 1.1: the characters that
  version only allows as references, C0 and C1 controls, NEL and U+2028 are written as character references. A CDATA
  section is split around `]]>` and around every character only a reference carries, so `xmlCData` now accepts `]]>`,
  and a comment or a processing instruction that reading would change, such as one with a carriage return, is
  refused. `XmlLimits.maximumOutputLength` bounds the text the writer builds; it stops with an `IllegalStateException`
  before it builds a longer one.
- `XmlLimits` bounds XPath with `maximumQueryLength`, `maximumQueryNesting`, `maximumQuerySteps`,
  `maximumQueryResults` and `maximumQueryStringLength`, each with a hard ceiling, for the expressions of
  `kxml-document`, XML patches with `maximumPatchOperations`, diffs with `maximumDiffWork`, merges with
  `maximumMergeLayers` and redactions with `maximumRedactionRules`.
- `XmlCharacters` tells which code points the productions `Char`, `S`, `NameStartChar`, `NameChar` and `NCName` allow,
  for grammars built on XML names, such as XPath.
- The W3C XML Conformance Test Suite runs in the build: `XmlConformanceTest` downloads the pinned archive, reads it
  with a resolver confined to the suite, and lists every case kxml does not pass with its reason. Of 2,227 cases,
  2,225 pass. Of the other two, one expects an undeclared entity to be skipped, which kxml refuses, and one of XML
  1.1 contradicts another case of the suite.
- The standards kxml implements are declared and reviewed in `standards.lock`, and the assurance gate reports a new
  version, a replacement or an undeclared standard.

### Changed

- Compared with the internal original, types lost their project prefix (`XmlName` instead of `KideXmlName`), public
  data classes became regular immutable classes, events and results have internal constructors, and every
  `toString` and exception message escapes the text it shows.
- `XmlDoctype.Ignore`, which skipped the declaration and with it the declarations a document relies on, is replaced
  by `XmlDoctype.Internal`; `XmlDoctype.Refuse` stays the default, and `kxml.doctype.ignored` is gone.
- `XmlLimits.Trusted`, which left every limit but the depth unbounded, is replaced by `XmlLimits.Relaxed`, whose
  limits are raised but finite.
- The escaping of untrusted text and the immutable lists are those of Kore; `com.davils.kxml.core.internal` is no
  longer exported to `kxml-serialization`.

### Security

- Attribute names, namespace prefixes and the attributes compared by `XmlNode.Element.equals` are indexed in a total
  order instead of by hash codes, so names with colliding hash codes cannot make reading quadratic, and the
  duplicate check of attribute names no longer compares every pair.
- A document type declaration after the root element is refused, and `<!DOCTYPE` needs whitespace before the name.
- Every expansion of an entity charges a budget while it is done, so a billion laughs document, a quadratic blowup
  and entities nested past `maximumEntityDepth` end with a diagnostic, and the work of expanding stays linear in what
  the budget allows. Expansion runs on an explicit stack, an entity that refers to itself is refused, an entity
  must close every element it opens, and `<` never reaches an attribute value through an entity.
- An external entity, an external subset and an external parameter entity are loaded only through the resolver
  under `XmlDoctype.External`; one that is not, or that the resolver refuses, is refused with
  `kxml.reference.unresolved-entity` instead of being dropped. Every external entity counts against the expansion
  budget each time it is referenced, a resource is fetched at most once per document, an entity of XML 1.1 is
  refused in a document of XML 1.0, and a standalone document cannot use an entity the external subset declares.
- An entity reference must name an XML name, and a character reference accepts only ASCII digits, so
  `&#\u0666\u0665;` no longer reads as `A`.
- The writer keeps the namespaces in scope on one stack per prefix and per namespace instead of searching every
  enclosing element, so writing many namespaces on many levels grows linearly.
- `XmlEditor` cannot inject markup: names must be qualified XML names whose prefix is declared in scope, namespace
  declarations are never added, changed or removed, text and attribute values are escaped for the version of the
  document so they read back exactly, and a character the version cannot represent is refused.
- UTF-16 without a byte order mark is only read when the document starts with `<?`, as Appendix F detects it, and
  encoding names are matched without regard to case.
