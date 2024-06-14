# Release Information

This page describes the changes introduced as part of current release.

## The Release
This release of Easy Extension Framework refers to the version [v0.3.0@2211](https://github.com/SAP/easy-extension-framework/releases/tag/v0.3.0@2211).

## How to access this release?
The release can be accessed from the [GitHub](https://github.com/SAP/easy-extension-framework/releases/tag/v0.3.0@2211)

## Installation / Upgrade
Please refer to the [installation documentation](install-for-existing-setup.md) if installing for the first time. For Upgrading from a previous version, please refer to the [upgrade documentation](upgrading.md).

## Getting Help
Are you facing issues with this release? Please report the issue at [GitHub Issues](https://github.com/SAP/easy-extension-framework/issues). Since this is an open source solution, the support is a community support. We encourage you to discuss and participate in other discussions in [Easy Extension Framework Discussion Forum](https://github.com/SAP/easy-extension-framework/discussions)

## New Features
| Issue ID                                                          | Description                                                                                       |
|-------------------------------------------------------------------|---------------------------------------------------------------------------------------------------|
| [130](https://github.com/SAP/easy-extension-framework/issues/130) | Provide Progress Percentage in Easy Event Logs                                                    |
| [42](https://github.com/SAP/easy-extension-framework/issues/42)   | Adapt OCC Filter for EasyRest to support endpoints with OCC-like path parameters endpoints        |
| [113](https://github.com/SAP/easy-extension-framework/issues/113) | Update all references automatically for new aliases in load beans                                 |
| [114](https://github.com/SAP/easy-extension-framework/issues/114) | Install ImpEx step status should be indicated 'failed' when there are errors into ImpEx import(s) |
| [80](https://github.com/SAP/easy-extension-framework/issues/80)   | Improve User Experience in Extension Listing                                                      |
| [74](https://github.com/SAP/easy-extension-framework/issues/74)   | Async installation in SAP Commerce Cloud Administration Console                                   |
| [56](https://github.com/SAP/easy-extension-framework/issues/56)   | Group the cluster log data by node type in easy logger                                            |
| [259](https://github.com/SAP/easy-extension-framework/issues/259) | Groovy DSL based configurations in Easy Beans                                                     |
| [260](https://github.com/SAP/easy-extension-framework/issues/260) | Support to inject dependencies in the implementation classes using `@Resource` annotation         |
| [261](https://github.com/SAP/easy-extension-framework/issues/261) | Simplify the Easy Extension Structure                                                             |
| [274](https://github.com/SAP/easy-extension-framework/issues/274) | Generate the deployment table code automatically if not explicitly specified                      |
| [265](https://github.com/SAP/easy-extension-framework/issues/265) | Add Easy Installation Wizard                                                                      |

## Fixed Issues
| Issue ID                                                          | Summary                                                                                   |
|-------------------------------------------------------------------|-------------------------------------------------------------------------------------------|
| [35](https://github.com/SAP/easy-extension-framework/issues/35)   | Checksum Hash must be immutable and shouldn't consider changes from HAC                   |
| [36](https://github.com/SAP/easy-extension-framework/issues/36)   | GroovyCastException if a model class direct referencing is used in Groovy classes         |
| [58](https://github.com/SAP/easy-extension-framework/issues/58)   | Uninstallation should not be successful when it cannot be executed                        |
| [118](https://github.com/SAP/easy-extension-framework/issues/118) | Easy Event Status may not be correct if one of the application servers crashes in cluster |
| [85](https://github.com/SAP/easy-extension-framework/issues/85)   | Swagger button in Backoffice does not work when Easy REST group is null                   |
| [115](https://github.com/SAP/easy-extension-framework/issues/115) | Installation process in zombie state                                                      |
| [140](https://github.com/SAP/easy-extension-framework/issues/140) | Easy extensions may not reload sometimes in the event of restarts on SAP Commerce Cloud   |
| [143](https://github.com/SAP/easy-extension-framework/issues/143) | `javax.management.InstanceNotFoundException` when initialising from command line          |
| [147](https://github.com/SAP/easy-extension-framework/issues/147) | Progress percentage is inconsistent on cluster                                            |
| [211](https://github.com/SAP/easy-extension-framework/issues/211) | Easy Type errors with enum collection attribute                                           |
| [212](https://github.com/SAP/easy-extension-framework/issues/212) | MissingMethodException on Easy type attribute getter                                      |
| [221](https://github.com/SAP/easy-extension-framework/issues/221) | registerAlias does not work on bean alias from another extension                          |
| [229](https://github.com/SAP/easy-extension-framework/issues/229) | NullPointerException when updating Easy repository after initialisation on CCv2           |
| [240](https://github.com/SAP/easy-extension-framework/issues/240) | Installer installs extension from previous revision                                       |
| [243](https://github.com/SAP/easy-extension-framework/issues/243) | NullPointerException with registerAlias when aliasing to bean id                          |
| [245](https://github.com/SAP/easy-extension-framework/issues/245) | Aliased bean is re-injected at index 0                                                    |
| [255](https://github.com/SAP/easy-extension-framework/issues/255) | Attribute definition for Easy Item type in `easytypes.json` should be optional            |
| [256](https://github.com/SAP/easy-extension-framework/issues/256) | No clear error message if a unhandled exception occurs                                    |
| [266](https://github.com/SAP/easy-extension-framework/issues/266) | Installation status successful even when backoffice configuration failed                  |
| [281](https://github.com/SAP/easy-extension-framework/issues/281) | Priority should not update on installing of new easy extension version                    |

