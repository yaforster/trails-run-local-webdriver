# Trails Local WebDriver Adapter repository map

```text
adapter/trails-run-local-webdriver/
|-- pom.xml                                Published local browser adapter artifact
|-- format/java-formatter.xml              SDK-aligned Java formatting rules
|-- src/
|   |-- main/java/.../localwebdriver/      Registration, properties, and local Chrome/Edge/Firefox providers
|   |   `-- internal/
|   |       |-- browser/                   Session facade, elements, viewport, and filesystem downloads
|   |       |-- document/                  PDF text extraction, positional matching, and proof rendering
|   |       `-- execution/                 Complete browser initialization and executable test inputs
|   |-- main/resources/META-INF/spring/    Boot auto-configuration import
|   `-- test/java/.../localwebdriver/      Adapter-owned configuration, browser, filesystem, and PDF tests
|-- README.md                              Customer configuration guidance
`-- REPOMAP.md                             This map
```

The adapter supplies one atomic SDK browser registration. Configured existing executable absolute paths take precedence
over Selenium Manager. All browser, filesystem-download, and PDF implementation belongs to this repository; the SDK is
its only Trails dependency.
