---
title: Coding Guidelines
---

This page lists the coding guidelines for the contributors to follow while contributing to Easy Extension Framework.

***

**Table of Contents**

- This will become a table of contents (this text will be scrapped).
{:toc}

***

***

## Overall SAP Commerce Cloud Coding Standards

We follow [Coding Standards for Developing with SAP Commerce Cloud](https://www.sap.com/cxworks/article/2589634068/coding_standards_for_developing_with_sap_commerce_cloud).

### Coding Guidelines Check Using the Sonar Lint

Certain guideline violations can be detected automatically by a tool called [Sonar Lint](https://www.sonarsource.com/products/sonarlint/), you can install it to your IDE as per the docuemntation of Sonar Lint.

### Testing

All code must be covered by unit and integration tests.

### Protected and Private Methods

If a method needs to be extendible, declare it as a `protected` method. If you update a `protected` method, you must be careful not to introduce breaking changes as much as possible. If a method does not need to be extendible, declare it as `private` instead. For example, if you are creating helper methods in a service for code readability, it is probably better to declare these methods as `private`, unless it is essential for these methods to be extendible by customers.