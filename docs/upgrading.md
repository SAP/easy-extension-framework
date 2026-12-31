# Upgrading

This is the first public release of Easy Extension Framework (version `2612`). There is no prior public release to upgrade from.

If you are upgrading from a pre-release or internal build, refer to the [Easy Extension](building-blocks/easy-core/easy-extension/index.md) documentation for the current extension structure requirements. Because the extension manifest format and directory layout may have changed, verify that all Easy Extensions in your repository conform to the current structure before installing them on a system running this release.

Check these points when you come from an internal build of `2612`:

- Run a system update with the essential data of `easycore`. It creates the groups for the [users of the Easy tab](building-blocks/easy-core/easy-installer/index.md#users-of-the-easy-tab). It also adds the task type `RELOADDEPENDENTS`, which the installation of an extension needs, and the types for the [actions for all extensions of a repository](actions-for-all-extensions-of-a-repository.md).
- An Easy REST service in a service group with [allowed groups](building-blocks/easy-rest/index.md#allowed-groups) needs an authentication method. Without one it is closed.
- A request to Easy REST can have [10 MB](building-blocks/easy-rest/index.md#size-of-a-request). Raise the property `easyrest.request.body.maxsize` if your clients send more.
- An Easy REST OCC service for guests needs the authentication method `NONE`. With any other method, a call needs a valid sign-in.
- Clients must not read the message of an exception from an answer with status `500`. The text is always the same, the details are in the log.
- With `easyrestocc`, the JSON of all OCC services is now written by the converter of SAP Commerce. Dates are texts such as `2026-12-29T10:15:30+0000`, no longer numbers, and `serialVersionUID` is gone.
- A populator for the product details of OCC belongs in `cwsProductConverter`, see [Extending an Existing OCC Service](building-blocks/easy-rest/Extending-an-Existing-OCC-Service.md#step-6-register-the-populator).
- The project data of `easyrest` and `easyrestocc` no longer creates the sample services `/testGet`, `/testPostJSON`, `/{baseSiteId}/easy/testGet` and so on. An update does not delete them from an existing system. If you have no own services in the groups `Test` and `Test OCC`, remove them with this ImpEx:

  ```
  REMOVE EasyRest[batchmode = true]; easyRestGroup(name)[unique = true]
                                   ; Test
                                   ; Test OCC
  REMOVE EasyRestGroup; name[unique = true]
                      ; Test
                      ; Test OCC
  ```

For upgrade guidance in future releases, this page will be updated with step-by-step instructions covering:

- Changes to the Easy Extension Framework installation
- Manifest and configuration file format changes
- Extension structure migration requirements
