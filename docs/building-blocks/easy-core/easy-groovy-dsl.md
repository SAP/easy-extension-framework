# Easy Groovy DSL

Easy Groovy DSL is the domain-specific language for Easy Extension Framework that is used to configure Spring beans in SAP Commerce Cloud application contexts.

## Availability of bound variables in `EasyBeans.groovy`
Following variable bindings are available for `EasyBeans.groovy`

- **spring**: This binds the spring application context, it corresponds to `de.hybris.platform.core.Registry.coreApplicationContext` or to `spring.parent` in hac
- **springWeb**: This is a map of spring web contexts. There's no such a binding variable in hac, but you can add to `Script.metaClass` just execute on hac (once per jvm start): `Script.metaClass.springWeb = loadBeansService.springWebContexts`
- **extension**: Object of type `com.sap.cx.boosters.easy.core.data.EasyExtension` that refers to the current Easy Extension
- **logger**: The logger variable defined for the easy extension. This corresponds to `org.slf4j.LoggerFactory.getLogger("easy.${extension.id}")`
- **Application context beans**: A spring application context aware binding is used to execute `EasyBeans.groovy` so bean names are resolved automatically this is very similar how script execution works on hac.

## Defining a spring bean using Easy Groovy DSL
The Spring beans using the Easy Groovy DSL are defined in the `EasyBeans.groovy` file of an Easy Extension. The spring beans can either be defined for the Core application context or for the web application context.

### Easy Core Beans
The Easy Core Beans are the Spring beans that are registered to the Core Spring Application Context. The definition of Easy Core Beans corresponds to `com.sap.cx.boosters.easy.core.spring.beans.reader.impl.DSLEasyBeanDefinitionReaders#easyCoreBeans(groovy.lang.Closure)`. A static import is added in compiler options when `EasyBeans.groovy` is compiled. At this stage there's limited support for autocompletion inside this closure. It just delegates to `org.springframework.beans.factory.support.DefaultListableBeanFactory`

#### Defining a core bean in `EasyBeans.groovy`
To define the spring beans in core application context use the following `easyCorebeans` block inside `EasyBeans.groovy` class.

??? example "EasyBeans.groovy"
    ```groovy
    import com.sap.cx.boosters.easy.extension.helloworld.service.HelloWorldService
    
    logger.info "[${extension.id}] - Registering spring beans ..."
    
    easyCoreBeans{
        logger.info "[${extension.id}] - Registering core spring beans ..."
        
        helloWorldService(HelloWorldService)
        
        logger.info "[${extension.id}] - Registered core spring beans."
    }
    
    logger.info "[${extension.id}] - Registered spring beans."
    ```

#### Extending from an existing parent bean
To define the spring beans in core application context that extends from an existing bean, use the `ref` function as shown below.

??? example "EasyBeans.groovy"
    ```groovy
    import com.sap.cx.boosters.easy.extension.helloworld.service.HelloWorldService
    
    logger.info "[${extension.id}] - Registering spring beans ..."
    
    easyCoreBeans{
        logger.info "[${extension.id}] - Registering core spring beans ..."
        
        helloWorldService(HelloWorldService){
            it.parent = ref('someOtherService')
        }
        
        logger.info "[${extension.id}] - Registered core spring beans."
    }
    
    logger.info "[${extension.id}] - Registered spring beans."
    ```

### Easy Web Beans
The Easy Web Beans are the Spring beans that are registered to the specific Spring Web Application Context. The definition of Easy Web Beans corresponds to `com.sap.cx.boosters.easy.core.spring.beans.reader.impl.DSLEasyBeanDefinitionReaders#easyWebBeans(String, groovy.lang.Closure)`. A static import is added in compiler options when `EasyBeans.groovy` is compiled. At this stage there's limited support for autocompletion inside this closure. It just delegates to `org.springframework.beans.factory.support.DefaultListableBeanFactory`

#### Defining a web bean in `EasyBeans.groovy`
To define Spring beans in the web application context, use the `easyWebBeans` block inside `EasyBeans.groovy`.

??? example "EasyBeans.groovy"
    ```groovy
    import com.sap.cx.boosters.easy.extension.helloworld.service.HelloWorldService
    import com.sap.cx.boosters.easy.extension.helloworld.controller.HelloWorldController
    
    logger.info "[${extension.id}] - Registering spring beans ..."
    
    easyCoreBeans{
        logger.info "[${extension.id}] - Registering core spring beans ..."
        
        helloWorldService(HelloWorldService)
        
        logger.info "[${extension.id}] - Registered core spring beans."
    }
    
    easyWebBeans('/easyrest'){
        logger.info "[${extension.id}] - Registering spring beans for '/easyrest' web context..."
        
        helloWorldController(HelloWorldController)
        
        logger.info "[${extension.id}] - Registered spring beans for '/easyrest' web context."
    }
    
    logger.info "[${extension.id}] - Registered spring beans."
    ```

## Replacing an existing bean
With `registerAlias(name, alias)` a bean of the extension takes the place of an existing bean.

??? example "EasyBeans.groovy"
    ```groovy
    import com.sap.cx.boosters.easy.extension.helloworld.service.HelloWorldCartService

    easyCoreBeans{
        helloWorldCartService(HelloWorldCartService) {
            // Optional: the bean that is replaced, to call it
            originalCartService = ref('cartService')
        }

        registerAlias('helloWorldCartService', 'cartService')
    }
    ```

All beans that already exist and hold the old bean get the new one. It does not matter how they got it: through a property, a constructor or an annotation, alone or in a list, a map or an array. Beans that are created later get the new one from Spring.

The same is done in the web application contexts of the property `easy.core.beans.inject.<extension id>.applicationcontext.include.list`, or if it is not set, of `easy.core.beans.inject.default.applicationcontext.include.list`.

### If a bean can't be replaced
Some beans can't take the new bean. For example, a field has the type of the old class and the new bean does not extend it, or a constructor has read a value from the old bean and has not kept the bean. Then the installation fails, the message names these beans, and nothing is replaced.

To replace the bean only where it is possible, set this property. The other beans keep the old bean, and the log has a warning with their names.

```properties
easy.beans.alias.unsupported=warn
```

### Several extensions and uninstallation
Several extensions can replace the same bean. The one that was loaded last is in use.

- When an extension is **uninstalled**, its bean is taken back on every node. The bean that was there before is in use again. If another extension has replaced the bean later, then that one stays in use.
- When an extension is **installed again**, its new bean takes the place of its old one, at the same position. The beans of other extensions that call it, one after the other, are created again too. They lose what they only hold in memory.
- If a new version of the extension no longer calls `registerAlias`, the bean is taken back too.

## Lists and maps as properties
A property of a bean can be a list or a map, also with references to other beans:

??? example "EasyBeans.groovy"
    ```groovy
    easyCoreBeans{
        helloWorldCaptureCommand(HelloWorldCaptureCommand)

        helloWorldCommandFactory(DefaultCommandFactoryImpl) {
            paymentProvider = 'helloworld'
            commands = [(CaptureCommand): ref('helloWorldCaptureCommand')]
        }
    }
    ```

This is for your own beans. To add something to a list or a map of SAP Commerce, use the functions of the next section.

## Adding a bean to a list, a map or a converter
SAP Commerce offers many lists to extend, such as the hooks of the checkout, and populators of converters. In an `*-spring.xml` file, a `ListMergeDirective` or `modifyPopulatorList` adds a bean to them. An easy extension uses these functions:

??? example "EasyBeans.groovy"
    ```groovy
    easyCoreBeans{
        helloWorldPlaceOrderHook(HelloWorldPlaceOrderHook)
        helloWorldProductPopulator(HelloWorldProductPopulator)
        helloWorldCommandFactory(HelloWorldCommandFactory)

        // A list that is a bean
        addToList('commercePlaceOrderMethodHooks', 'helloWorldPlaceOrderHook')

        // A list in a property of a bean
        addToList('commandFactoryRegistry.commandFactoryList', 'helloWorldCommandFactory')

        // The populators of a converter
        addPopulator('productConverter', 'helloWorldProductPopulator')

        // A map
        addToMap('helloWorldStrategies', 'express', 'helloWorldExpressStrategy')
    }
    ```

| Function | What it does |
|---|---|
| `addToList(target, bean)` | Adds the bean at the end of the list |
| `addToList(target, bean, before: 'other')` | Adds it before another bean of the list, or with `after:` after it |
| `addToMap(target, key, bean)` | Adds the bean to the map. It fails if the map already has another value for the key: to replace that bean, use `registerAlias` |
| `addPopulator(converter, populator)` | The same as `addToList('converter.populators', populator)`, also with `before:` and `after:` |

The target is the name of a bean that is a list or a map, or `<bean>.<property>`.

- When the extension is **installed again** or the server starts again, the bean is in the list once. The new bean takes the place of the old one.
- When the extension is **uninstalled**, exactly this bean is removed, on every node. So is a bean that a new version of the extension no longer adds.
- Other threads can use the list at the same time, for example to place an order. They see the list without the bean or with it.

!!! warning
    Do not call `add` on such a list yourself. The bean would be there twice after the extension is installed again, and would stay after it is uninstalled.
