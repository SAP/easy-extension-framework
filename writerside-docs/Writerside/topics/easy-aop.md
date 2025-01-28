# Easy Aspect Oriented Programming

Easy Extension Framework support aspect oriented programming by defining the AoP Advice at run time for a predefined pointcut via configurations.

## How does it work

The Easy AoP works by registering a default advice for the pointcuts configured in the project configurations (`local.properties` or SAp Commerce Cloud Portal properties). These pointcuts can be configured as properties in the following pattern:

```Java
easy.aop.pointcut.expression.<your key> = execution(* <base package where you would like to activate Easy AOP>..*(..))
```

For example: if you would like to configure the AoP for all the classes defined in the `de.hybris.platform.commercefacades.product.converters` of `commercefacedes` commerce extension and for the `com.sap.cx.boosters.easy.core.extension.converter` of `easycore` commerce extension, then you would need to define the following properties:
```Java
easy.aop.pointcut.expression.commercefacades.populators = execution(* de.hybris.platform.commercefacades.product.converters..*(..))
easy.aop.pointcut.expression.easycore.populators = execution(* com.sap.cx.boosters.easy.core.extension.converter..*(..))
```

The above properties would register a default advice `DefaultEasyAdvice`. This advice is the around advice that checks if the Easy AoP is enabled for the method of the class in execution,
- if enabled, it finds the advice bean configured for the class, and it's method for execution. If the advice bean is configured then it executes the advice as implemented, otherwise does a pass through to execute the actual method.
- otherwise, simply pass through by executing actual method.

>**Note**: You will need to restart the server(s)/pod(s) to activate the above configured pointcuts.

## Configuring Easy AoP in an Easy Extension
To configure the Easy Aspect Oriented Programming for an Easy Extension, you need to:
- Implement your advice by extending the `DefaultEasyAdvice` and override the `execute` method. For example:
  ```Groovy
  package com.sap.cx.boosters.easy.extension.easyaopdemo.aop.advice
  
  import com.sap.cx.boosters.easy.core.aop.advice.impl.DefaultEasyAdvice
  import org.aopalliance.intercept.MethodInvocation
  import org.slf4j.LoggerFactory
  
  class PerformanceLoggingAdvice extends DefaultEasyAdvice {
  
      private static final def LOG = LoggerFactory.getLogger(PerformanceLoggingAdvice)
  
      @Override
      Object execute(MethodInvocation invocation) throws Throwable{
        long startTime = System.currentTimeMillis()
  
        def result = invocation.proceed()
  
        long endTime = System.currentTimeMillis()
        long executionTime = endTime - startTime
  
        def method = invocation.method
        def declaringClass = method.declaringClass
  
        LOG.info("Execution time for {}.{} is: {} ms.", declaringClass.name, method.name, executionTime)
        
        return result
      }
  
  }
  
  ```
- Register your advice as a spring bean via `EasyBeans.groovy`. For example:
  ```Groovy
  
  import com.sap.cx.boosters.easy.extension.easyaopdemo.aop.advice.PerformanceLoggingAdvice
  
  logger.info "[${extension.id}] registering Spring beans ..."
  
  easyCoreBeans{
    logger.info "[${extension.id}] registering Spring core beans ..."
    performanceLoggingAdvice(PerformanceLoggingAdvice)
  
    logger.info "[${extension.id}] Spring core beans registered."
  }
  
  logger.info "[${extension.id}] Spring beans registered."
  ```
- Configure the property for your class & method to enable the AoP on it.
  ```Java
  easy.aop.de.hybris.platform.commercefacades.product.converters.populator.ProductPopulator.populate.enabled=true
  ```
- Configure the property for your class & method to assign the advice that must execute.
  ```Java
  easy.aop.de.hybris.platform.commercefacades.product.converters.populator.ProductPopulator.populate.advice=performanceLoggingAdvice
  ```
  
## Limitations
The Easy Aspect Oriented Programming requires defining the properties to register pointcuts in local.properties (For Local Server) or in Cloud Portal Properties (For SAP Commerce Cloud environment)  followed by a server restart.