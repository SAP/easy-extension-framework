package com.sap.cx.boosters.easy.core.spring.beans.impl

import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService
import de.hybris.platform.util.Config
import org.springframework.beans.factory.support.DefaultListableBeanFactory
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.web.context.ContextLoader
import org.springframework.web.context.WebApplicationContext
import org.springframework.web.servlet.DispatcherServlet
import org.springframework.web.servlet.FrameworkServlet

import java.util.function.BooleanSupplier
import java.util.function.Supplier

class DefaultLoadBeansService implements LoadBeansService {

    private final BeanReplacements beanReplacements = new BeanReplacements({ failIfAliasUnsupported() } as BooleanSupplier)

    private final BeanContributions beanContributions = new BeanContributions(
            { getWebBeanFactories() } as Supplier<Collection<DefaultListableBeanFactory>>, { failIfAliasUnsupported() } as BooleanSupplier)

    @Override
    void addToList(DefaultListableBeanFactory beanFactory, String target, String beanName, String before, String after, String extensionId) {
        beanContributions.addToList(beanFactory, target, beanName, before, after, extensionId)
    }

    @Override
    void addToMap(DefaultListableBeanFactory beanFactory, String target, Object key, String beanName, String extensionId) {
        beanContributions.addToMap(beanFactory, target, key, beanName, extensionId)
    }

    protected Collection<DefaultListableBeanFactory> getWebBeanFactories() {
        springWebContexts.values().findAll { it instanceof ConfigurableApplicationContext }
                .collect { (it as ConfigurableApplicationContext).beanFactory }
                .findAll { it instanceof DefaultListableBeanFactory } as Collection<DefaultListableBeanFactory>
    }

    @Override
    void replaceBean(DefaultListableBeanFactory beanFactory, String beanName, String alias, String extensionId) {
        beanReplacements.replace(beanFactory, beanName, alias, extensionId)
    }

    @Override
    void prepareDefinition(DefaultListableBeanFactory beanFactory, String beanName, String extensionId) {
        beanReplacements.giveBack(beanFactory, beanName, extensionId)
    }

    @Override
    void restoreBeanValue(DefaultListableBeanFactory beanFactory, String alias) {
        beanReplacements.restore(beanFactory, alias)
    }

    @Override
    void restoreBeanValue(DefaultListableBeanFactory beanFactory, String alias, String extensionId) {
        beanReplacements.restore(beanFactory, alias, extensionId)
    }

    @Override
    void startLoading(String extensionId) {
        beanReplacements.startLoading(extensionId)
        beanContributions.startLoading(extensionId)
    }

    @Override
    void finishLoading(String extensionId, boolean successful) {
        beanContributions.finishLoading(extensionId, successful)
        beanReplacements.finishLoading(extensionId, successful)
    }

    @Override
    void unload(String extensionId) {
        beanContributions.unload(extensionId)
        beanReplacements.unload(extensionId)
    }

    protected boolean failIfAliasUnsupported() {
        !'warn'.equalsIgnoreCase(Config.getString(BeanReplacements.UNSUPPORTED_PROPERTY, 'fail')?.trim())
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
            return null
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
