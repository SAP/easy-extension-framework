# Technical Changes in Current Release

This document lists the changes introduced in current release of Easy Extension Framework

## Upgrades

### Upgrade to JDK 21
This release of Easy Extension Framework has been upgraded to `JDK 21` compatible versions of SAP Commerce Cloud

### Updated Swagger UI for Easy REST
The Swagger UI bundled with the `easyrest` extension has been updated to the latest version.

### JSON Schema Validator API Migration
The internal JSON schema validation has been refactored to use the `json-schema-validator` 1.x API. The `javax.activation` API has been added for backwards compatibility.

## Migrations

### Easy HAC Migrated to Angular
The Easy HAC frontend has been rewritten using the Angular framework. The previous `Lit` based implementation has been replaced.

## New features

### Dependency-Aware Extension Class Loading
Extensions are now loaded in dependency order. The framework performs a topological sort of installed extensions based on their declared EASY dependencies before class loading begins. This ensures that an extension declared as a dependency is always loaded before the extensions that depend on it, regardless of the configured priorities.

### Grid View for Easy Extensions
The Easy HAC extensions list now supports a grid view in addition to the existing list view.

## Bug Fixes

### Fixed Inconsistent Flip/Flop Behaviour
The target extension phase is now resolved before the revision map is mutated during an install or upgrade. Previously, once the available revision was copied into the installed revision, the phase lookup would see both revisions as equal and return the wrong phase, causing the extension to load from the incorrect flip/flop folder.

### Fixed Potential Installation Failure on Empty ImpEx Error
An installation could fail when an impEx import reported an error but contained no unresolved lines. This edge case is now handled correctly.

