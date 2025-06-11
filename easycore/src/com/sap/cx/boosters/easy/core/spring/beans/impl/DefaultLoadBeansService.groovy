package com.sap.cx.boosters.easy.core.spring.beans.impl

import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.BeanIsAbstractException
import org.springframework.beans.factory.NoSuchBeanDefinitionException
import org.springframework.beans.factory.config.BeanDefinitionHolder
import org.springframework.beans.factory.config.RuntimeBeanReference
import org.springframework.beans.factory.config.TypedStringValue
import org.springframework.beans.factory.support.DefaultListableBeanFactory
import org.springframework.beans.factory.support.ManagedList
import org.springframework.beans.factory.support.ManagedMap
import org.springframework.util.ReflectionUtils
import org.springframework.web.context.ContextLoader
import org.springframework.web.context.WebApplicationContext
import org.springframework.web.servlet.DispatcherServlet
import org.springframework.web.servlet.FrameworkServlet

import java.lang.reflect.Method

class DefaultLoadBeansService implements LoadBeansService {

    // TODO Should be a composite key with beanName and beanClass
    private Map<DefaultListableBeanFactory, Map<String, List<Tuple>>> dependentBeansPropertiesCache = Collections.synchronizedMap(new HashMap<>())

    private Map<String, Object> backupBeans = Collections.synchronizedMap(new HashMap<String, Object>())

    def LOG = LoggerFactory.getLogger(DefaultLoadBeansService.class)

    protected Map<String, List<Tuple>> getCache(DefaultListableBeanFactory registry) {
        if (dependentBeansPropertiesCache.containsKey(registry))
            return dependentBeansPropertiesCache.get(registry)
        else
            throw new IllegalArgumentException(String.format("No cache found for registry: %s", registry))
    }

    protected List<Tuple> getDependentBeansProperties(DefaultListableBeanFactory beanFactory, String beanName) {

        def dependentBeansProperties = new ArrayList<Tuple>()

        def dependentBeans = beanFactory.getDependentBeans(beanName)
        def beanNames = new HashSet<>(Arrays.asList(beanFactory.getAliases(beanName)))
        beanNames.add(beanName)

        for (dependentBean in dependentBeans) {

            LOG.debug("***{}***", dependentBean)

            try {

                def definition = beanFactory.getMergedBeanDefinition(dependentBean)

                for (propertyValue in definition.getPropertyValues()) {

                    def propertyName = propertyValue.name

                    LOG.debug("{} - Property: {} - Reference: {}", dependentBean, propertyName, propertyValue.value)

                    //Bean property is a bean reference
                    if (propertyValue.value instanceof RuntimeBeanReference) {
                        def refBean = propertyValue.value as RuntimeBeanReference
                        if (beanNames.contains(refBean.beanName)) {
                            LOG.debug("dependentBean property: {}: {}", dependentBean, propertyName)
                            dependentBeansProperties.add(new Tuple(dependentBean, "ref", propertyName))
                        }
                    }
                    //Bean property is a map
                    else if (propertyValue.value instanceof ManagedMap) {
                        def managedMap = propertyValue.value as ManagedMap

                        for (propertyValueEntry in managedMap) {
                            def targetBeanName = getTargetBeanName(propertyValueEntry.value, beanName, propertyName)

                            if (beanNames.contains(targetBeanName)) {
                                LOG.debug("ManagedMap entry key: {} - value: {}", propertyValueEntry.key, propertyValueEntry.value)
                                dependentBeansProperties.add(new Tuple(dependentBean, "map", propertyName, propertyValueEntry.key))
                            }
                        }
                    }
                    //Bean property is a list
                    else if (propertyValue.value instanceof ManagedList) {
                        def managedList = propertyValue.value as ManagedList

                        int index = 0
                        for (propertyValueValue in managedList) {
                            def targetBeanName = getTargetBeanName(propertyValueValue, beanName, propertyName)

                            if (beanNames.contains(targetBeanName)) {
                                LOG.debug("ManagedList value: {} - i: {}", propertyValueValue, index)
                                dependentBeansProperties.add(new Tuple(dependentBean, "list", propertyName, index++))
                            }
                        }
                    } else if (propertyValue.value instanceof TypedStringValue) {
                        def stringValue = propertyValue.value as TypedStringValue
                        LOG.debug("TypedStringValue : {}, property: {}, reference: {}", dependentBean, propertyValue.name, stringValue.value)
                    } else {
                        LOG.warn("**** Unknown bean property type : {}, property: {}, reference: {}", dependentBean, propertyValue.name, propertyValue.value)
                    }
                }

                for (constructorArgumentValue in definition.getConstructorArgumentValues().getIndexedArgumentValues().values()) {
                    //Bean constructor is a bean reference
                    def targetBeanName = getTargetBeanName(constructorArgumentValue.value, beanName, constructorArgumentValue.name)
                    if (beanNames.contains(targetBeanName)) {
                        LOG.warn("Constructor argument not supported for bean {}", dependentBean)
                    }
                }

                for (constructorArgumentValue in definition.getConstructorArgumentValues().getGenericArgumentValues()) {
                    //Bean constructor is a bean reference
                    def targetBeanName = getTargetBeanName(constructorArgumentValue.value, beanName, constructorArgumentValue.name)
                    if (beanNames.contains(targetBeanName)) {
                        LOG.warn("Constructor argument not supported for bean {}", dependentBean)
                    }
                }

            } catch (NoSuchBeanDefinitionException e) {
                LOG.debug("No bean definition found for bean '{}:{}'", beanName, dependentBean, e)
                LOG.warn("No bean definition found for bean '{}:{}'", beanName, dependentBean)
            }
        }

        return dependentBeansProperties
    }

    protected String getTargetBeanName(dependentBean, String beanName, String propertyName) {
        def targetBeanName = ""
        if (dependentBean instanceof RuntimeBeanReference) {
            def refBean = dependentBean as RuntimeBeanReference
            targetBeanName = refBean.beanName
        } else if (dependentBean instanceof BeanDefinitionHolder) {
            def refBean = dependentBean as BeanDefinitionHolder
            targetBeanName = refBean.beanName
        } else {
            LOG.warn("Unknown property value type '{}' for bean property '{}:{}'", dependentBean.class, beanName, propertyName)
        }
        return targetBeanName
    }

    protected String getBeanName(DefaultListableBeanFactory beanFactory, String alias) {
        def beanName = null as String

        for (name in beanFactory.getAliases(alias)) {
            if (!beanFactory.isAlias(name)) {
                beanName = name
                break
            }
        }
        if (beanName == null) {
            LOG.warn("No bean name found for alias {}, alias will be used", alias)
            beanName = alias
        }

        return beanName
    }

    @Override
    void registerDependentBeansProperties(DefaultListableBeanFactory beanFactory, String alias) {
        def cache = dependentBeansPropertiesCache.computeIfAbsent(beanFactory, _ -> new HashMap<>())
        def beanName = getBeanName(beanFactory, alias)
        if (!cache.containsKey(alias)) {
            //For the bean itself
            def dependentBeansProperties = getDependentBeansProperties(beanFactory, beanName)
            if (!dependentBeansProperties.isEmpty()) {
                cache.put(alias, dependentBeansProperties)
            }
        }
    }

    @Override
    void clearDependentBeansPropertiesCache(DefaultListableBeanFactory beanFactory, String beanName) {
        getCache(beanFactory).remove(beanName)
    }

    @Override
    void backupBeanValue(DefaultListableBeanFactory beanFactory, String beanName) {
        //TODO We should have a tree to manage versioning and rollback to previous version
        if (!backupBeans.containsKey(beanName)) {
            try {
                def bean = beanFactory.getBean(beanName)
                backupBeans.put(beanName, bean)
            } catch (BeanIsAbstractException ignored) {
                // Ignore backup for abstract bean as those are just the templates and not instantiated beans
            }
        }
    }

    @Override
    void restoreBeanValue(DefaultListableBeanFactory beanFactory, String alias) {
        def bean = backupBeans.get(alias)
        if (bean == null) {
            LOG.debug("bean {} not found. Cannot be restored", alias)
            return
        }
        //Propagate to dependent beans
        injectBeanToDependentBeansProperty(beanFactory, alias, bean)

        backupBeans.remove(alias)
    }

    @Override
    void injectBeanToDependentBeansProperty(DefaultListableBeanFactory beanFactory, String alias) {
        try {
            def bean = beanFactory.getBean(alias)
            injectBeanToDependentBeansProperty(beanFactory, alias, bean)
        } catch (BeanIsAbstractException ignored) {
            // Ignore injection for abstract bean as those are just the templates and not instantiated beans
        }
    }

    @Override
    void injectBeanToDependentBeansProperty(DefaultListableBeanFactory beanFactory, String alias, Object bean) {
        def dependentBeansProperties = getCache(beanFactory).get(alias)

        for (dependentBeanProperty in dependentBeansProperties) {
            String dependentBean = dependentBeanProperty[0]
            String propertyType = dependentBeanProperty[1]
            String propertyName = dependentBeanProperty[2]
            Object propertyIndex = dependentBeanProperty[3]

            def dependentBeanInstance = beanFactory.getBean(dependentBean)
            def beanClass = dependentBeanInstance.class
            LOG.debug("dependentBeanInstance: " + dependentBeanInstance)

            //TODO Check the use case where the injection is by type and the setter name is different than the property name
            //TODO Check if there is no setter but only the field
            //TODO Check if the bean is injected by annotation

            def setterMethodName = "set" + propertyName.capitalize()
            if (propertyType == "ref") {
                ReflectionUtils.doWithMethods(beanClass, new ReflectionUtils.MethodCallback() {
                    @Override
                    void doWith(Method method) throws IllegalArgumentException, IllegalAccessException {
                        LOG.debug("{} - Set bean {}", alias, method)
                        method.invoke(dependentBeanInstance, bean)
                    }
                }, new ReflectionUtils.MethodFilter() {
                    @Override
                    boolean matches(Method method) {
                        return method.name == setterMethodName && method.parameters[0].type.isAssignableFrom(bean.class)
                    }
                })
            } else if (propertyType == "map") {
                def field = ReflectionUtils.findField(dependentBeanInstance.class, propertyName)
                field.accessible = true
                def map = field.get(dependentBeanInstance) as Map
                LOG.debug("{} - map: {} - class: {}", alias, map, map.class)
                map.put(propertyIndex, bean)

                Method method = dependentBeanInstance.class.getMethod(setterMethodName, Map)
                LOG.debug("{} - Set map {}", alias, method)
                method.invoke(dependentBeanInstance, map)
            } else if (propertyType == "list") {
                def field = dependentBeanInstance.class.getDeclaredField(propertyName)
                field.accessible = true
                def list = field.get(dependentBeanInstance) as List
                LOG.debug("{} - list: {} - class: {}", alias, list, list.class)
                list.set(propertyIndex as int, bean)

                Method method = dependentBeanInstance.class.getMethod(setterMethodName, List)
                LOG.debug("{} - Set list {}", alias, method)
                method.invoke(dependentBeanInstance, list)
            } else {
                LOG.warn("Unknown propertyType '{}'", propertyType)
            }
        }

    }

    /**
     * This is the trick to iterates on all WebContext using spring
     *
     * Java version of the method would be
     *
     * import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
     * import de.hybris.platform.spring.HybrisContextLoaderListener;
     * import org.springframework.web.context.ContextLoader;
     * import org.springframework.web.context.WebApplicationContext;
     *
     * import java.util.Collections;
     * import java.util.Map;
     *
     * import static org.springframework.util.ReflectionUtils.findField;
     * import static org.springframework.util.ReflectionUtils.makeAccessible;
     *
     * public static Map<ClassLoader, WebApplicationContext> getContexts() {
     *   try {
     *     final var field = findField(ContextLoader.class, "currentContextPerThread");
     *     if (null != field) {
     *       makeAccessible(field);
     *       return (Map<ClassLoader, WebApplicationContext>) field.get(HybrisContextLoaderListener.class);
     *     }
     *   } catch (IllegalAccessException exception) {
     *     throw new EasyExtensionTaskProcessingException(exception.getMessage(), exception);
     *   }
     *   return Collections.emptyMap();
     * }
     *
     * Alternative trick to iterates over WebContext is using Tomcat classes but it's more 'hacky'
     *
     * import org.apache.catalina.core.StandardContext
     * import org.apache.catalina.core.StandardServer
     *
     * def server = org.apache.catalina.startup.Bootstrap.daemon.catalinaDaemon.server as StandardServer
     * def tomcatContexts = server.findServices()*.container*.findChildren().flatten()*.findChildren().flatten() as List<StandardContext>
     */
    @Override
    Map<ClassLoader, WebApplicationContext> getWebApplicationContexts() {
        ContextLoader.currentContextPerThread
    }

    /**
     * Retrieves a specific web application context from the context loader
     *
     * @return the map of web application contexts
     * @throws NoSuchElementException – if no context is found
     */
    @Override
    WebApplicationContext getWebApplicationContext(String name) {
        def webContext = springWebContexts[name]
        if (webContext) {
            return webContext
        } else {
            throw new NoSuchElementException("No context $name found")
        }
    }

    @Override
    Map<String, WebApplicationContext> getSpringWebContexts() {

        var springWebContextMap = [:] as Map<String, WebApplicationContext>
        webApplicationContexts.values().forEach(context -> {
            springWebContextMap.put(context.applicationName, context)
            context.servletContext.attributeNames.each { attributeName ->
                if (attributeName.startsWith(FrameworkServlet.SERVLET_CONTEXT_PREFIX)) {
                    var value = context.getServletContext().getAttribute(attributeName)
                    if (value instanceof WebApplicationContext) {
                        var key = "${context.applicationName}/${attributeName.drop(DispatcherServlet.WEB_APPLICATION_CONTEXT_ATTRIBUTE.length())}".toString()
                        springWebContextMap.put(key, value)
                    }
                }
            }
        })

        springWebContextMap

    }

}
