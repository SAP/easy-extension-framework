# Repository Provider

The **Repository Provider** is the extensibility point in Easy Extension Framework that allows you to add support for new types of Easy Repositories beyond the built-in Local and Git types.

A Repository Provider is a Spring bean that implements the `EasyRepositoryProvider` interface and handles the following operations for a given repository type:

- Fetching the latest content from the repository
- Validating the repository configuration
- Retrieving the repository version
- Calculating and validating the repository checksum hash

## Built-in Providers

| Repository Type | Provider Bean | Notes |
|---|---|---|
| Local Repository | `easyLocalRepositoryProvider` | Development only — not supported on SAP Commerce Cloud |
| Git Repository | `easyGitRepositoryProvider` | Supported in all environments |

## Adding a New Repository Type

See [Adding Support for Additional Repository Types](adding-support-for-additional-repository-types.md) for the step-by-step guide to implementing and registering a custom provider.
