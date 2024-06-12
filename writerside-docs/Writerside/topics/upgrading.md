# Upgrading From Previous Version

This page describes the steps to upgrade the Easy Extension Framework and Easy Extensions from previous releases to the current this release.

## Upgrading Easy Extension Framework
This section explains the steps to upgrade the Easy Extension Framework from a previous release to this release.

### Upgrading the framework from v0.1
To upgrade the Easy Extension Framework from v0.1 to current release, perform the following steps:
1. Mark the installed easy extensions as uninstalled. You canuse the following ImpEx statement to do so:
    ```SQL
    UPDATE EasyExtension;itemtype(code)[unique=true];instaled[default=false]
    ;EasyExtension
    ```
2. Download the Easy Extension Framework for this release. Refer to the [release information](release-information.md#how-to-access-this-release) to know how to access the framework release.
3. Remove the existing v0.1 easy extension framework related commerce extensions (`easycore`, `easyrest`, `easybackoffice`) from the custom directory.
4. Copy the downloaded easy extension framework related commerce extensions (`easycore`, `easytype`, `easyrest`, `easyrestocc`, `easybackoffice`) to the custom directory.
5. Execute the system update for the master and junit tenants from command line using the following command:
    ```Shell
    ant updatesystem yunitupdate
    ```
6. Update your easy extensions to make them compatible to this release as explained [here](#upgrading-an-easy-extension-developed-on-easy-extension-framework-v0-1)


### Upgrading the framework from v0.2
1. Download the Easy Extension Framework for this release. Refer to the [release information](release-information.md#how-to-access-this-release) to know how to access the framework release.
2. Remove the existing v0.1 easy extension framework related commerce extensions (`easycore`, `easytype`, `easyrest`, `easybackoffice`) from the custom directory.
3. Copy the downloaded easy extension framework related commerce extensions (`easycore`, `easytype`, `easyrest`, `easyrestocc`, `easybackoffice`) to the custom directory.
4. Execute the system update for the master and junit tenants from command line using the following command:
    ```Shell
    ant updatesystem yunitupdate
    ```
5. Update your easy extensions to make them compatible to this release as explained [here](#upgrading-an-easy-extension-developed-on-easy-extension-framework-v0-2)

## Upgrading Easy Extensions
This section explains the steps to upgrade the Easy Extension Framework from a previous release to this release.

### Upgrading an easy extension developed on Easy Extension Framework v0.1
Perform the following steps to upgrade your easy extension from Easy 0.1 to this release:
1. **Extension Structure**: Create the Easy Extension Structure compatible to this release as explained at [Easy Extension](easy-extension.md) documentation. Alternatively, You can also use the [Easy Gradle Plugin](easy-gradle-plugin.md) to generate the extension structure in another directory.
2. **Easy Extension Descriptor**: Update the easy extension descriptor file (`easy.json`), with the following details
   - Add the `groupId` for example `com.sap.cx.boosters.easy.extension`
   - Update the `version`
   - Remove the `groovy_main_path` and `groovy_test_path`
3. **Package Structure Refactoring**:
   - Create a package inside `src/main/groovy` directory with package name exactly same as what you define the value of groupId
   - Add another package inside this package (groupId) with the name exactly same as the id of the easy extension.
   - Refactor all existing packages by moving them to the package created in previous step.
4. **Easy Groovy DSL**: 
   - Create a new file with name as `easy.gdsl` and ass the following content inside it:
     ```Groovy
     // Makes binding variables + static import in EasyBeans.groovy

     def easyBeans = context(scope: scriptScope(name: 'EasyBeans.groovy'))
   
     contributor(easyBeans) {
   
       method name: 'easyCoreBeans', type: 'void', params: [beans: 'groovy.lang.Closure']
       method name: 'easyWebBeans', type: 'void', params: [context: 'java.lang.String', beans: 'groovy.lang.Closure']
   
       property name: 'spring', type: 'de.hybris.platform.spring.ctx.TenantIgnoreXmlWebApplicationContext'
       property name: 'springWeb', type: 'java.util.Map<String,de.hybris.platform.spring.ctx.TenantIgnoreXmlWebApplicationContext>'
       property name: 'logger', type: 'org.slf4j.Logger'
       property name: 'extension', type: 'com.sap.cx.boosters.easy.core.data.EasyExtension'
   
     }
   
     contributor(easyBeans) {
   
       property name: 'abstractBusinessService', type: 'de.hybris.platform.servicelayer.internal.service.AbstractBusinessService'
       property name: 'configurationService', type: 'de.hybris.platform.servicelayer.config.ConfigurationService'
       property name: 'flexibleSearchService', type: 'de.hybris.platform.servicelayer.search.FlexibleSearchService'
       property name: 'modelService', type: 'de.hybris.platform.servicelayer.model.ModelService'
   
       property name: 'typeService', type: 'de.hybris.platform.servicelayer.type.TypeService'
       property name: 'converterRegistry', type: 'de.hybris.platform.servicelayer.internal.converter.ConverterRegistry'
   
       property name: 'userService', type: 'de.hybris.platform.servicelayer.user.UserService'
       property name: 'authenticationService', type: 'de.hybris.platform.servicelayer.security.auth.AuthenticationService'
       property name: 'logsMetricsReporterService', type: 'de.hybris.platform.metrics.dropwizard.MetricsReporterService'
       property name: 'fakeService', type: 'de.hybris.platform.servicelayer.FakeService'
       property name: 'jdbcTemplate', type: 'org.springframework.jdbc.core.JdbcTemplate'
       property name: 'importService', type: 'de.hybris.platform.servicelayer.impex.ImportService'
       property name: 'exportService', type: 'de.hybris.platform.servicelayer.impex.ExportService'
       property name: 'mediaService', type: 'de.hybris.platform.servicelayer.media.MediaService'
       property name: 'commonI18NService', type: 'de.hybris.platform.servicelayer.i18n.CommonI18NService'
       property name: 'sessionService', type: 'de.hybris.platform.servicelayer.session.SessionService'
       property name: 'searchRestrictionService', type: 'de.hybris.platform.search.restriction.SearchRestrictionService'
       property name: 'cartService', type: 'de.hybris.platform.order.CartService'
       property name: 'facetSearchConfigService', type: 'de.hybris.platform.solrfacetsearch.config.FacetSearchConfigService'
       property name: 'cronJobService', type: 'de.hybris.platform.servicelayer.cronjob.CronJobService'
       property name: 'catalogService', type: 'de.hybris.platform.catalog.CatalogService'
       property name: 'catalogVersionService', type: 'de.hybris.platform.catalog.CatalogVersionService'
       property name: 'cmsSiteService', type: 'de.hybris.platform.cms2.servicelayer.services.CMSSiteService'
       property name: 'springELValueProvider', type: 'de.hybris.platform.solrfacetsearch.provider.impl.SpELValueProvider'
       property name: 'productFacade', type: 'de.hybris.platform.commercefacades.product.ProductFacade'
   
     }
   
     // get the context for all closures
     def ctx = context(scope: closureScope())
   
     contributor(ctx) {
     // method name: 'easyCoreBeans', type: 'void', params: [beans: '@groovy.lang.DelegatesTo(value = org.springframework.beans.factory.support.DefaultListableBeanFactory.class) groovy.lang.Closure']
     def call1 = enclosingCall('easyCoreBeans')
     def call3 = enclosingCall('easyWebBeans')
   
       if (call1 || call2 || call3) {
           delegatesTo(findClass('org.springframework.beans.factory.support.DefaultListableBeanFactory'))
       }
     }
     ```
   - Update the groovy classes to use the dependency injection of spring beans using `@Resources` annotation.
   - Update the `EasyBeans.groovy` file to update with following changes:
     Remove the import statements for the `LoggerFactory` if any
     - Remove the import statement for the `GroovyBeanDefinitionReader` if any
     - Remove the `LOG` variable if any
     - Update the logging statements from `LOG.<LOG LEVEL>('The log text')` to `logger.<LOG LEVEL> "[${extension.id}] The log text"`
     - Add the following block if you have any spring beans to register in the Core Application Context
       ```Groovy
       easyCoreBeans {
     
       }
       ```
     - Add your Spring Core beans registration to the `easyCoreBeans` block
     - Add the following block if you have any spring web beans (for example: controllers) to register in a Web Application Context
       ```Groovy
       easyWebBeans('/<Your Web Context>') {
     
       }
       ```
     - Add your Spring web beans registration to the `easyWebBeans` block
     - Adjust the beans further as per the [Easy Groovy DSL documentation](easy-groovy-dsl.md) 
5. **ImpEx Scripts**:
   - Move the `easy.impex` file (if any) to `src/main/resources/impex/install` directory
   - This is recommended to create the ImpEx scripts for undoing the changes done with the ImpEx while installation inside `src/main/resources/impex/uninstall` directory.
6. **Properties**: Move the `easy.properties` file (if any) to `src/main/resources` directory
7. **Backoffice Configurations**: Move the `backoffice` directory (if any) to `src/main/resources` directory
8. **Documentation**: Update the documentation file (if any).
9. Test your easy extension.

### Upgrading an easy extension developed on Easy Extension Framework v0.2
Perform the following steps to upgrade your easy extension from Easy 0.1 to this release:
1. **Extension Structure**: Create the Easy Extension Structure compatible to this release as explained at [Easy Extension](easy-extension.md) documentation. Alternatively, You can also use the [Easy Gradle Plugin](easy-gradle-plugin.md) to generate the extension structure in another directory.
2. **Easy Extension Descriptor**: Update the easy extension descriptor file (`easy.json`), with the following details
    - Add the `groupId` for example `com.sap.cx.boosters.easy.extension`
    - Update the `version`
    - Remove the `groovy_main_path` and `groovy_test_path`
3. **Package Structure Refactoring**:
    - Create a package inside `src/main/groovy` directory with package name exactly same as what you define the value of groupId
    - Add another package inside this package (groupId) with the name exactly same as the id of the easy extension.
    - Refactor all existing packages by moving them to the package created in previous step.
4. **Easy Groovy DSL**:
    - Create a new file with name as `easy.gdsl` and ass the following content inside it:
      ```Groovy
      // Makes binding variables + static import in EasyBeans.groovy
 
      def easyBeans = context(scope: scriptScope(name: 'EasyBeans.groovy'))
    
      contributor(easyBeans) {
    
        method name: 'easyCoreBeans', type: 'void', params: [beans: 'groovy.lang.Closure']
        method name: 'easyWebBeans', type: 'void', params: [context: 'java.lang.String', beans: 'groovy.lang.Closure']
    
        property name: 'spring', type: 'de.hybris.platform.spring.ctx.TenantIgnoreXmlWebApplicationContext'
        property name: 'springWeb', type: 'java.util.Map<String,de.hybris.platform.spring.ctx.TenantIgnoreXmlWebApplicationContext>'
        property name: 'logger', type: 'org.slf4j.Logger'
        property name: 'extension', type: 'com.sap.cx.boosters.easy.core.data.EasyExtension'
    
      }
    
      contributor(easyBeans) {
    
        property name: 'abstractBusinessService', type: 'de.hybris.platform.servicelayer.internal.service.AbstractBusinessService'
        property name: 'configurationService', type: 'de.hybris.platform.servicelayer.config.ConfigurationService'
        property name: 'flexibleSearchService', type: 'de.hybris.platform.servicelayer.search.FlexibleSearchService'
        property name: 'modelService', type: 'de.hybris.platform.servicelayer.model.ModelService'
    
        property name: 'typeService', type: 'de.hybris.platform.servicelayer.type.TypeService'
        property name: 'converterRegistry', type: 'de.hybris.platform.servicelayer.internal.converter.ConverterRegistry'
    
        property name: 'userService', type: 'de.hybris.platform.servicelayer.user.UserService'
        property name: 'authenticationService', type: 'de.hybris.platform.servicelayer.security.auth.AuthenticationService'
        property name: 'logsMetricsReporterService', type: 'de.hybris.platform.metrics.dropwizard.MetricsReporterService'
        property name: 'fakeService', type: 'de.hybris.platform.servicelayer.FakeService'
        property name: 'jdbcTemplate', type: 'org.springframework.jdbc.core.JdbcTemplate'
        property name: 'importService', type: 'de.hybris.platform.servicelayer.impex.ImportService'
        property name: 'exportService', type: 'de.hybris.platform.servicelayer.impex.ExportService'
        property name: 'mediaService', type: 'de.hybris.platform.servicelayer.media.MediaService'
        property name: 'commonI18NService', type: 'de.hybris.platform.servicelayer.i18n.CommonI18NService'
        property name: 'sessionService', type: 'de.hybris.platform.servicelayer.session.SessionService'
        property name: 'searchRestrictionService', type: 'de.hybris.platform.search.restriction.SearchRestrictionService'
        property name: 'cartService', type: 'de.hybris.platform.order.CartService'
        property name: 'facetSearchConfigService', type: 'de.hybris.platform.solrfacetsearch.config.FacetSearchConfigService'
        property name: 'cronJobService', type: 'de.hybris.platform.servicelayer.cronjob.CronJobService'
        property name: 'catalogService', type: 'de.hybris.platform.catalog.CatalogService'
        property name: 'catalogVersionService', type: 'de.hybris.platform.catalog.CatalogVersionService'
        property name: 'cmsSiteService', type: 'de.hybris.platform.cms2.servicelayer.services.CMSSiteService'
        property name: 'springELValueProvider', type: 'de.hybris.platform.solrfacetsearch.provider.impl.SpELValueProvider'
        property name: 'productFacade', type: 'de.hybris.platform.commercefacades.product.ProductFacade'
    
      }
    
      // get the context for all closures
      def ctx = context(scope: closureScope())
    
      contributor(ctx) {
      // method name: 'easyCoreBeans', type: 'void', params: [beans: '@groovy.lang.DelegatesTo(value = org.springframework.beans.factory.support.DefaultListableBeanFactory.class) groovy.lang.Closure']
      def call1 = enclosingCall('easyCoreBeans')
      def call3 = enclosingCall('easyWebBeans')
    
        if (call1 || call2 || call3) {
            delegatesTo(findClass('org.springframework.beans.factory.support.DefaultListableBeanFactory'))
        }
      }
      ```
    - Update the groovy classes to use the dependency injection of spring beans using `@Resources` annotation.
    - Update the `EasyBeans.groovy` file to update with following changes:
      Remove the import statements for the `LoggerFactory` if any
        - Remove the import statement for the `GroovyBeanDefinitionReader` if any
        - Remove the `LOG` variable if any
        - Update the logging statements from `LOG.<LOG LEVEL>('The log text')` to `logger.<LOG LEVEL> "[${extension.id}] The log text"`
        - Add the following block if you have any spring beans to register in the Core Application Context
          ```Groovy
          easyCoreBeans {
        
          }
          ```
        - Add your Spring Core beans registration to the `easyCoreBeans` block
        - Add the following block if you have any spring web beans (for example: controllers) to register in a Web Application Context
          ```Groovy
          easyWebBeans('/<Your Web Context>') {
        
          }
          ```
        - Add your Spring web beans registration to the `easyWebBeans` block
        - Adjust the beans further as per the [Easy Groovy DSL documentation](easy-groovy-dsl.md)
5. **ImpEx Scripts**:
    - Move the `easy.impex` file (if any) to `src/main/resources/impex/install` directory
    - This is recommended to create the ImpEx scripts for undoing the changes done with the ImpEx while installation inside `src/main/resources/impex/uninstall` directory.
6. **Properties**: Move the `easy.properties` file (if any) to `src/main/resources` directory
7. **Backoffice Configurations**: Move the `backoffice` directory (if any) to `src/main/resources` directory
8. **Documentation**: Update the documentation file (if any).
9. **Easy Types**:
    - Copy the Easy Types Descriptor (`easytypes.json`) to `src/main/resources` directory.
    - Refactor the model classes to the same package structure as defined at Step 3.
10. Test your easy extension.