---
title: Adding support for additional Easy Reporitoty types
---

The Easy Extension Framework currently supports the follwing type of Easy Repositories:
- **Local Repository** (for development purpose only at developer's computer and not supported on SAP Commerce Cloud)
- **Git Repository**

There may be the need to support adiitional repository types. This documentation explains the step by step process to add support for a new repository type.

***

**Table of Contents**

- This will become a table of contents (this text will be scrapped).
{:toc}

***

## Adding a new Easy Repository item type

To add a new Repository type, do the following:
1. Extend the item type `EasyRepository` in `easycore/resources/easycore-items.xml` for your Easy Repository type.
2. Define the attributes required for your repsitory type in the item definitions.
3. Add localization for your Easy Repository item type in `easycore/resources/localization/easycore-locales_xx.properties`
4. Build and execute system update.

## Add backoffice configurations for the new Easy Repository item type
You must add the backoffice configurations for your repository item type in `easycore/resources/easycore-backoffice-config.xml` for the following contexts:
- Wizard to create the instance of your new repository type
- Editor Area
- List View
- Tree View (Optional)
- Simpe Search
- Advanced Search
- Base

If you use any backoffice labels, add the backoffice labels localizations in 'easycore/resources/easycore-backoffice-labels/labels_xx.properties'

## Implementing the Repository Provider for the new Easy Repository type
Once you define a repository item type, you need to implement a repository provider for your Easy Repository type to support the following functions:
- Get Latest From the Repository
- Validate Repository
- Get Repository Version
- Caclculate Repository Hash
- Validate the Repository Hash

To implement the Repository Provider for your Easy Repository Type, create a class (say `EasyXXXRepositoryProvider`) implementing the `EasyRepositoryProvider` inteface and implement it's methods for the functions mentioned above.
> **Note** : It's recommended to use Test-Driven-Development approach to add a new feature on the framework. So, we advide you to write a `JUnit` unit test with required mocks while implementing the new provider. This helps implementing a bugfree provider quickly.

## Register the Repository Provider for the new Easy Repository Type
Once you implement the Repository Provider for your new Easy Repository type, you need to register it by:
- Registering the spring bean (say `easyXXXRepositoryProvider`) for your Repository Provider in `easycore/resources/easycore-spring.xml`
- Add your repository provider to the list of repository providers by adding the following spring bean definition:
  ```xml
  <bean depends-on="repositoryProviders" parent="mapMergeDirective">
        <property name="key">
            <util:constant static-field="com.sap.cx.boosters.easy.core.model.EasyXXXRepositoryModel._TYPECODE"/>
        </property>
        <property name="value" ref="easyXXXRepositoryProvider"/>
    </bean>

  ```

## Implement the integration test for your new Repository type implementation
Once you completed the implementation, implement a `JUnit` integration test to test your repository provider's functions as explained above for positive, negative and edge scenarios.