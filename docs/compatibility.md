# Compatibility

> Documentation update is in progress. This page is not final and may change in the future.

This page describes the compatibility information of the current release with the platform and any third party libraries.

## SAP Commerce Cloud
This release is compatible with version 2211-jdk.6 or higher of SAP Commerce Cloud.

## Third Party Libraries
This release is compatible with any third party libraries, SAP Commerce Cloud is compatible with. In addition to those, this release is also compatible with the following third party libraries:

| Name                    | Library                                                                                                                                                        | version              | Purpose                                |
|-------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------|----------------------------------------|
| Java JWT                | [com.auth0.java-jwt](https://mvnrepository.com/artifact/com.auth0/java-jwt/4.4.0)                                                                              | 4.4.0                | JWT token based authentication         |
| JGit Core               | [org.eclipse.jgit](https://mvnrepository.com/artifact/org.eclipse.jgit/org.eclipse.jgit/6.9.0.202403050737-r)                                                  | 6.9.0.202403050737-r | Git Operations for Easy Git Repository |
| JSON Schema Validator   | [com.networknt.json-schema-validator](https://mvnrepository.com/artifact/com.networknt/json-schema-validator/1.4.0)                                            | 1.4.0                | JSON Schema Validation                 |
| Jackson Dataformat YAML | [com.fasterxml.jackson.dataformat.jackson-dataformat-yaml](https://mvnrepository.com/artifact/com.fasterxml.jackson.dataformat/jackson-dataformat-yaml/2.17.0) | 2.17.0               | JSON Formatting                        |
| Apache Groovy Macro     | [org.codehaus.groovy.groovy-macro](https://mvnrepository.com/artifact/org.codehaus.groovy/groovy-macro/3.0.13)                                                 | 3.0.13               | Support for Groovy DSL                 |



## Backward Compatibility

This release may not be compatible with the easy extensions developed on previous releases. If the extension structure is not compatible with the current release, the extensions must be migrated to the supported extension structure in this release. For more
details about the compatible easy extension structure in this release, please refer to
the [Easy Extension](building-blocks/easy-core/easy-extension/index.md)documentation.