# Easy Core

Easy Core enables the core features of Easy Extension Framework for a developer. It defines the following two most important entities in its data model to implement the core features:

- **Easy Extension** refers to an encapsulated piece of software code to extend SAP Commerce Cloud functionality at runtime. To represent the metadata of an easy extension, and it's runtime information, Easy Extension Framework defines the item type `Easy Extension`. For more information refer to [Easy Extension](easy-extension.md) documentation.
- **Easy Repository** refers to a container of one or more easy extensions. This is represented as a directory stored at a file system or at a remote location. To represent the metadata of an easy repository, and it's runtime information, Easy Extension Framework defined the item type `Easy Repository`. For more information refer to [Easy Repository](easy-repository.md) documentation.

Easy Core enables the following core features in Easy Extension Framework:
- Configuration of an Easy Repository in [Backoffice](configuring-an-easy-repository-in-backoffice.md) or using [ImpEx Import](configuring-an-easy-repository-using-impex-import.md)
- [Updating latest contents of Repository from Administration Console](updating-an-easy-repository-from-hac.md)
- [Securing the repository configurations](securing-the-repository-configurations.md)
- [Easy Installer](easy-installer.md)
- [Easy Events](easy-events.md)
- [Easy Logger](easy-logger.md)
- [Easy Repository Providers](repository-provider.md)