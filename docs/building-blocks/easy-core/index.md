# Easy Core

Easy Core enables the core features of Easy Extension Framework for a developer. It defines the following two most important entities in its data model to implement the core features:

- **Easy Extension** refers to an encapsulated piece of software code to extend SAP Commerce Cloud functionality at runtime. To represent the metadata of an easy extension, and it's runtime information, Easy Extension Framework defines the item type `Easy Extension`. For more information refer to [Easy Extension](easy-extension/index.md) documentation.
- **Easy Repository** refers to a container of one or more easy extensions. This is represented as a directory stored at a file system or at a remote location. To represent the metadata of an easy repository, and it's runtime information, Easy Extension Framework defines the item type `Easy Repository`. For more information refer to [Easy Repository](easy-repository/index.md) documentation.

Easy Core enables the following core features in Easy Extension Framework:
- Configuration of an Easy Repository in [Backoffice](easy-repository/configuring-an-easy-repository-in-backoffice.md) or using [ImpEx Import](easy-repository/configuring-an-easy-repository-using-impex-import.md)
- [Updating latest contents of Repository from Administration Console](easy-repository/updating-an-easy-repository-from-hac.md)
- [Securing the repository configurations](easy-repository/securing-the-repository-configurations.md)
- [Easy Installer](easy-installer/index.md)
- [Easy Events](easy-events/index.md)
- [Easy Logger](../../easy-logger.md)
- [Easy Repository Providers](../../contributor-guide/repository-provider/index.md)