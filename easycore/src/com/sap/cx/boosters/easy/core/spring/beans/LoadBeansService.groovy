package com.sap.cx.boosters.easy.core.spring.beans


import org.springframework.beans.factory.support.DefaultListableBeanFactory
import org.springframework.web.context.WebApplicationContext

interface LoadBeansService extends ExtensionBeansHandler {

    /**
     * Registers an alias for a bean of an extension. All created beans of this application context that hold the bean
     * which had this name before get the new one.
     *
     * @throws com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException if some beans
     * would keep the old one, unless <code>easy.beans.alias.unsupported=warn</code>. Then nothing was changed.
     */
    void replaceBean(DefaultListableBeanFactory beanFactory, String beanName, String alias, String extensionId)

    /**
     * Takes back the replacement that is in use, whichever extension it comes from
     */
    void restoreBeanValue(DefaultListableBeanFactory beanFactory, String alias)

    /**
     * Takes back the replacement of one extension. Replacements of other extensions stay.
     */
    void restoreBeanValue(DefaultListableBeanFactory beanFactory, String alias, String extensionId)

    /**
     * Adds a bean of an extension to a list. It is removed when the extension is uninstalled.
     *
     * @param target the name of a bean that is a list, or <code>beanName.property</code>
     * @param before the name of the bean in the list before which it is added, or <code>null</code>
     * @param after the name of the bean in the list after which it is added, or <code>null</code>
     */
    void addToList(DefaultListableBeanFactory beanFactory, String target, String beanName, String before, String after, String extensionId)

    /**
     * Adds a bean of an extension to a map. It is removed when the extension is uninstalled.
     *
     * @param target the name of a bean that is a map, or <code>beanName.property</code>
     */
    void addToMap(DefaultListableBeanFactory beanFactory, String target, Object key, String beanName, String extensionId)

    Map<ClassLoader, WebApplicationContext> getWebApplicationContexts()

    WebApplicationContext getWebApplicationContext(String name)

    Map<String, WebApplicationContext> getSpringWebContexts()

}
