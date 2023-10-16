import de.hybris.platform.core.Registry
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader
import org.springframework.beans.factory.support.DefaultListableBeanFactory

import service.test.impl.DefaultEasyExtensionDemoTestService

LOG = LoggerFactory.getLogger('demo')
def coreContext = Registry.getCoreApplicationContext()
LOG.info('Registering Spring beans for ${coreContext}...')

def beanFactory = (DefaultListableBeanFactory) coreContext.getBeanFactory()
def reader = new GroovyBeanDefinitionReader(beanFactory)

reader.beans {
    easyExtensionDemoTestService(DefaultEasyExtensionDemoTestService){}
}

LOG.info('Spring beans registered for ${coreContext}')
