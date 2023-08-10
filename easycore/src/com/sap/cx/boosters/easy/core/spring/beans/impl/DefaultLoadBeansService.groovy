package com.sap.cx.boosters.easy.core.spring.beans.impl

import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import com.sap.cx.boosters.easy.core.spring.beans.reader.impl.EasyBeanDefinitionReader
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.NoSuchBeanDefinitionException
import org.springframework.beans.factory.config.RuntimeBeanReference
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader
import org.springframework.beans.factory.support.DefaultListableBeanFactory
import org.springframework.beans.factory.support.ManagedMap
import org.springframework.util.ReflectionUtils

import java.lang.reflect.Method

class DefaultLoadBeansService implements LoadBeansService {

    //TODO Should be a composite key with beanName and beanClass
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
            LOG.debug("***" + dependentBean + "***")
            try {
                def definition = beanFactory.getBeanDefinition(dependentBean)
                for (propertyValue in definition.getPropertyValues()) {
                    def propertyName = propertyValue.name

                    LOG.debug(dependentBean + " - Property: " + propertyName + " - Reference: " + propertyValue.value)

                    //Bean property is a bean reference
                    if (propertyValue.value instanceof RuntimeBeanReference) {
                        def refBean = propertyValue.value as RuntimeBeanReference
                        if (beanNames.contains(refBean.beanName)) {
                            LOG.debug("dependentBean property: " + dependentBean + ":" + propertyName)
                            dependentBeansProperties.add(new Tuple(dependentBean, "ref", propertyName))
                        }
                    }
                    //Bean property is a map
                    else if (propertyValue.value instanceof ManagedMap) {
                        def managedMap = propertyValue.value as ManagedMap

                        int i = 0
                        for (propertyValueEntry in managedMap) {
                            def refBean = propertyValueEntry.value as RuntimeBeanReference

                            if (beanNames.contains(refBean.beanName)) {
                                LOG.debug("ManagedMap entry key: " + propertyValueEntry.key + " - value: " + propertyValueEntry.value + "- i: " + i)
                                dependentBeansProperties.add(new Tuple(dependentBean, "map", propertyName, i))
                            }
                            i++
                        }
                    } else {
                        LOG.debug(dependentBean + " - Property: " + propertyValue.name + " - Reference: " + propertyValue.value)
                        LOG.debug("**** Unknown bean property type ****")
                    }
                }
                for (constructorArgumentValue in definition.getConstructorArgumentValues().getIndexedArgumentValues().values()) {
                    //Bean constructor is a bean reference
                    if (constructorArgumentValue.value instanceof RuntimeBeanReference) {
                        def refBean = constructorArgumentValue.value as RuntimeBeanReference
                        if (beanNames.contains(refBean.beanName)) {
                            LOG.warn("Constructor argument not supported for bean {} and constructor argument {}", dependentBean, refBean.beanName)
                        }
                    }
                }
                for (constructorArgumentValue in definition.getConstructorArgumentValues().getGenericArgumentValues()) {
                    //Bean constructor is a bean reference
                    if (constructorArgumentValue.value instanceof RuntimeBeanReference) {
                        def refBean = constructorArgumentValue.value as RuntimeBeanReference
                        if (beanNames.contains(refBean.beanName)) {
                            LOG.warn("Constructor argument not supported for bean {} and constructor argument {}", dependentBean, refBean.beanName)
                        }
                    }
                }
            } catch (NoSuchBeanDefinitionException ignored) {
                LOG.warn("No bean definition found for bean {}", dependentBean)
            }
        }

        return dependentBeansProperties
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
            LOG.warn("No bean name found for alias {}", alias)
        }

        return beanName
    }

    void registerDependentBeansProperties(DefaultListableBeanFactory beanFactory, String alias) {
        def cache = dependentBeansPropertiesCache.computeIfAbsent(beanFactory, _ -> new HashMap<>())
        def beanName = getBeanName(beanFactory, alias)
        if (!cache.containsKey(alias)) {
            //For the bean itself
            def dependentBeansProperties = getDependentBeansProperties(beanFactory, beanName)

            cache.put(alias, dependentBeansProperties)
        }
    }

    void clearDependentBeansPropertiesCache(DefaultListableBeanFactory beanFactory, String beanName) {
        getCache(beanFactory).remove(beanName)
    }

    void backupBeanValue(DefaultListableBeanFactory beanFactory, String beanName) {
        //TODO We should have a tree to manage versioning and rollback to previous version
        if (!backupBeans.containsKey(beanName)) {
            def bean = beanFactory.getBean(beanName)
            backupBeans.put(beanName, bean)
        }
    }

    void restoreBeanValue(DefaultListableBeanFactory beanFactory, String alias) {
        def bean = backupBeans.get(alias)
        if (bean == null) {
            LOG.debug("bean " + alias + "not found. Cannot be restored")
            return
        }
        //Propagate to dependent beans
        injectBeanToDependentBeansProperty(beanFactory, alias, bean)

        backupBeans.remove(alias)
    }

    void injectBeanToDependentBeansProperty(DefaultListableBeanFactory beanFactory, String alias) {
        def bean = beanFactory.getBean(alias)
        injectBeanToDependentBeansProperty(beanFactory, alias, bean)
    }

    void injectBeanToDependentBeansProperty(DefaultListableBeanFactory beanFactory, String alias, Object bean) {
        def dependentBeansProperties = getCache(beanFactory).get(alias)

        for (dependentBeanProperty in dependentBeansProperties) {
            String dependentBean = dependentBeanProperty[0]
            String propertyType = dependentBeanProperty[1]
            String propertyName = dependentBeanProperty[2]
            String propertyMapIndex = dependentBeanProperty[3]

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
                        LOG.debug(alias + " - Set bean " + method.toString())
                        method.invoke(dependentBeanInstance, bean)
                    }
                }, new ReflectionUtils.MethodFilter() {
                    @Override
                    boolean matches(Method method) {
                        return method.name == setterMethodName && method.parameters[0].type.isAssignableFrom(bean.class)
                    }
                })
            }
            if (propertyType == "map") {
                def field = dependentBeanInstance.class.getDeclaredField(propertyName)
                field.accessible = true
                def map = field.get(dependentBeanInstance) as Map
                LOG.debug(alias + " - map: " + map + " - class: " + map.class)

                int i = 0
                for (entry in map) {
                    if (i == Integer.parseInt(propertyMapIndex)) {
                        LOG.debug(alias + " - For key: " + entry.key + " - Set value: " + bean)
                        map.put(entry.key, bean)
                    }
                    i++
                }

                Method method = dependentBeanInstance.class.getMethod(setterMethodName, Map)
                LOG.debug(alias + " - Set map " + method.toString())
                method.invoke(dependentBeanInstance, map)
            }
        }
    }

    @Override
    GroovyBeanDefinitionReader createReader(DefaultListableBeanFactory beanFactory) {
        return new EasyBeanDefinitionReader(beanFactory, this)
    }
}
