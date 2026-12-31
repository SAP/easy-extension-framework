# Easy Backoffice

An easy extension can change the Backoffice while the shop is running:

* [Configurations](#adding-backoffice-configurations-in-an-easy-extension) of pages, such as lists and editors, and [labels](#adding-backoffice-labels-in-an-easy-extension)
* [Widgets, actions and editors](#adding-widgets-actions-and-editors)
* [Perspectives](#adding-a-perspective), and widgets in the pages that the Backoffice already has
* [Beans](#adding-beans-for-the-backoffice) for the Backoffice, for example the renderer of a list column

## Adding Backoffice Configurations in an Easy Extension
Add the backoffice configurations in the Easy extension using the following steps:
* Create a new Easy extension or utilize any existing Easy extension for the configuration
* Create a directory `src/main/resources/backoffice` in the Easy extension.
* Create a backoffice configuration file in the `backoffice` directory with the naming convention as `xxxx-backoffice-config.xml`.
* Add the backoffice configuration to the backoffice configuration file the same way as it's done in the regular backoffice configurations

The expected directory structure is:

```
src/
└── main/
    └── resources/
        └── backoffice/
            ├── <extension-id>-backoffice-config.xml
            └── labels/
                ├── labels.properties
                └── labels_<LANGUAGE_ISO_CODE>.properties
```

### Several extensions for the same page

Two extensions, or two files of one extension, can configure the same page, for example the list of products. The framework marks each entry with the extension and the file that it comes from:

* The entries of all extensions are kept, and the Backoffice merges them in the way that `merge-by` says.
* When an extension is installed again, its own entries are replaced. Entries that its file no longer has are removed.
* When an extension is uninstalled, the entries of the other extensions stay.

### When the Backoffice is reset

Everything from easy extensions is still there after a reset of the Backoffice, whether it comes from the buttons of the Application Orchestrator, from `backoffice.cockpitng.reset.triggers`, or from an update of the system:

* **Configurations** are a part of the stored configuration, which a reset replaces. The framework adds those of all installed easy extensions again in the same step.
* **Widgets, perspectives, beans and labels** are never stored in the Backoffice, so a reset can't take them away.
* Changes that somebody has made by hand in the Application Orchestrator are lost, also those of the entries of an easy extension. This is what a reset is for.
* With `backoffice.cockpitng.reset.triggers=start`, the reset comes before the easy extensions are loaded. Their configurations are added when they are loaded, before the node accepts requests. Other nodes that are running already are without them for this time.

A start of the node without a reset keeps the changes that were made by hand.

If a project has replaced the bean `cockpitConfigurationService` by a class of its own, the framework can't do this, and the log has a warning at the start. Reload the easy extensions after a reset then.

## Adding Backoffice Labels in an Easy Extension
You may need to configure backoffice labels for your backoffice configurations. This can also be done via an Easy Extension. Add backoffice labels using the following steps:
* In your Easy Extension, create a directory `src/main/resources/backoffice`.
* Create a directory `labels` inside the `backoffice` directory.
* Create the files `labels.properties` and `labels_<LANGUAGE_ISO_CODE>.properties`
* Add the backoffice labels in the property files for the languages of your needs.

## Adding Widgets, Actions and Editors

A widget needs a definition, a view and a controller, the same as in an extension in Java. The files are in these places:

```
src/
└── main/
    ├── backoffice/                                   Groovy classes that use the Backoffice
    │   ├── EasyBackofficeBeans.groovy                optional, beans for the Backoffice
    │   └── org/example/hello/HelloController.groovy
    ├── groovy/                                       all other classes, as always
    └── resources/
        └── backoffice/
            ├── <extension-id>-backoffice-widgets.xml     optional, perspectives and changes of the widget tree
            ├── labels/
            │   └── labels.properties
            └── widgets/
                └── hello/                            one folder for each widget, action or editor
                    ├── definition.xml
                    ├── hello.zul
                    ├── hello.css
                    ├── images/
                    └── labels/
                        └── labels.properties
```

The following example is a complete extension. It shows a widget in a perspective of its own.

`src/main/resources/backoffice/widgets/hello/definition.xml`

```xml
<widget-definition id="org.example.hello">
    <name>Hello</name>
    <description>Greets a name</description>
    <defaultTitle>Hello</defaultTitle>
    <author>Example</author>
    <version>1.0</version>
    <view src="hello.zul"/>
    <controller class="org.example.hello.HelloController"/>
    <settings>
        <setting key="salutation" type="String" default-value="Hello"/>
    </settings>
</widget-definition>
```

`src/main/resources/backoffice/widgets/hello/hello.zul`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<widget xmlns="http://www.zkoss.org/2005/zul">
    <div sclass="example-hello">
        <label value="${labels.question}"/>
        <textbox id="name"/>
        <button id="greet" label="${labels.greet}"/>
        <label id="result"/>
    </div>
</widget>
```

`src/main/resources/backoffice/widgets/hello/hello.css`. The Backoffice finds a style by its name: `default.css`, or the last part of the id of the definition, here `hello.css`.

```css
.example-hello {
    padding: 24px;
}
```

`src/main/resources/backoffice/widgets/hello/labels/labels.properties`. In the view, `${labels.greet}` is the label `greet` of this file.

```properties
question=What is your name?
greet=Greet
```

`src/main/backoffice/org/example/hello/HelloController.groovy`

```groovy
package org.example.hello

import com.hybris.cockpitng.annotations.ViewEvent
import com.hybris.cockpitng.util.DefaultWidgetController
import org.zkoss.zk.ui.event.Events
import org.zkoss.zk.ui.select.annotation.Wire
import org.zkoss.zul.Label
import org.zkoss.zul.Textbox

class HelloController extends DefaultWidgetController {

    @Wire
    protected Textbox name

    @Wire
    protected Label result

    @ViewEvent(componentID = 'greet', eventName = Events.ON_CLICK)
    void greet() {
        result.value = "${widgetSettings.getString('salutation')} ${name.value}"
    }
}
```

An image of the widget is `${wr}/images/wave.svg` in the view.

For an action, the root element of `definition.xml` is `action-definition` and the class is a `CockpitAction`. For an editor, it is `editor-definition` and a `CockpitEditorRenderer`. Give each definition an id that starts with a name of your own, because the ids are unique in the Backoffice.

### Where a class belongs

| Folder | For | Sees |
|---|---|---|
| `src/main/backoffice` | Controllers, actions, editors, renderers and all other classes that use the Backoffice or ZK | The Backoffice, `src/main/groovy` of all extensions, SAP Commerce |
| `src/main/groovy` | Everything else, for example services | `src/main/groovy` of all extensions, SAP Commerce. Not the Backoffice |

A class in `src/main/backoffice` can only be used by the same extension. Another extension can use a class in `src/main/groovy` if the extension of this class has an `EasyBeans.groovy`, which can be empty.

## Adding a Perspective

A file `<extension-id>-backoffice-widgets.xml` in `src/main/resources/backoffice` changes the widget tree. A perspective is a widget in the slot `perspectives` of the widget `backofficeMainSlot`:

```xml
<widgets>
    <widget-extension widgetId="backofficeMainSlot">
        <widget id="example-hello-perspective" widgetDefinitionId="com.hybris.cockpitng.borderlayout"
                slotId="perspectives" title="example.hello.perspective" template="false">
            <setting key="westDisabled" type="Boolean" value="true"/>
            <setting key="eastDisabled" type="Boolean" value="true"/>
            <widget id="example-hello" widgetDefinitionId="org.example.hello" slotId="centerSlot" template="false">
                <setting key="salutation" type="String" value="Welcome"/>
            </widget>
        </widget>
    </widget-extension>
</widgets>
```

The name of the perspective is a label. The Backoffice puts `com.hybris.backoffice.perspectiveChooser.` before the title. So `src/main/resources/backoffice/labels/labels.properties` has:

```properties
com.hybris.backoffice.perspectiveChooser.example.hello.perspective=Hello
```

The file can have these elements:

| Element | What it does |
|---|---|
| `widget-extension` | Changes the widget with this `widgetId`: adds widgets and settings to it, removes a widget that it contains with `remove`, or puts it into another place with `move`. In `move`, `widgetId` is the widget that contains it now |
| `widget-connection` | Connects an output of a widget with an input of another one |
| `widget-connection-remove` | Removes a connection |

To send something from an action to a widget, connect the widget `STUB_<id of the action>`.

The changes are added each time the Backoffice reads its widget tree. They are never stored in the database, so nothing is left after an uninstallation.

## Adding Beans for the Backoffice

`src/main/backoffice/EasyBackofficeBeans.groovy` defines beans in the context of the Backoffice. They can use its services. The syntax is the one of the [Groovy DSL of Spring](https://docs.spring.io/spring-framework/reference/core/beans/basics.html#beans-factory-groovy):

```groovy
import org.example.hello.GreetingCellRenderer

easyBackofficeBeans {
    exampleGreetingCellRenderer(GreetingCellRenderer) {
        salutation = 'Dear'
    }
}
```

A configuration can use such a bean by its name, for example in a list with `<list:column label="example.greeting" spring-bean="exampleGreetingCellRenderer"/>`. A bean can't replace one that the Backoffice already has.

Beans in `EasyBeans.groovy` belong to SAP Commerce and not to the Backoffice. Beans and widgets of the Backoffice can use them.

## Installing, Updating and Uninstalling

* Users see a new, changed or removed widget when they load the page again. They stay logged in. An open page goes on with the version it was loaded with, but an open widget or an entry that was not saved is lost when the page is loaded again.
* A new version is compiled and checked before anything changes. With an error, the installation fails, its log names the file and the problem, and the last version stays in use.
* In a cluster, each node does this. After a restart, the Backoffice gets the widgets of all installed extensions again. If one of them has an error then, the log names it, and all others work.

| Message | What to do |
|---|---|
| `… can't be compiled: … unable to resolve class` | A class is missing. If it uses the Backoffice, its file belongs into `src/main/backoffice` |
| `the id '…' exists already` | Give the widget, action or editor another id |
| `the class … is missing` | The name in `definition.xml` must be the name of the class with its package |
| `… extends the unknown widget '…'` | There is no widget with this `widgetId`. Its extension may not be installed |
| `the widget '…' has the unknown definition '…'` | The `widgetDefinitionId` must be the `id` in a `definition.xml` |
| `The bean '…' was replaced by …` | Your project has a service of its own for the widgets of the Backoffice. It must extend the class that the message names |

## Limits

* Styles are CSS. SCSS is not compiled.
* A definition of the Backoffice can't be replaced. Use a new widget, whose `extends` names the existing one.
* A widget can extend one of the Backoffice or of the same extension, not one of another easy extension.
* A class of `src/main/backoffice` can't be named in a `.zul` file (`apply`, `use`) or as `class` in a configuration. Use the controller of the widget, or a [bean](#adding-beans-for-the-backoffice) with `spring-bean`.
* The Gradle plugin and the import into an IDE don't know `src/main/backoffice` yet. Its classes are compiled and checked when the extension is installed.
* The controller is the name of a class, not a `.groovy` file.
* A `cockpit-config.xml` in the folder of a widget is not supported. Use a `*-backoffice-config.xml`.
* The Application Orchestrator shows the widgets of easy extensions, but it doesn't store changes of them. Change the files of the extension. If somebody stores the tree with it while an extension moves, removes or configures a widget *of the Backoffice*, this change stays after an uninstallation. Resetting the stored widget tree of the Backoffice brings the original back.
* After an upgrade of the framework from a version without this feature, a browser can show an old style once. Load the page without the cache of the browser then.
