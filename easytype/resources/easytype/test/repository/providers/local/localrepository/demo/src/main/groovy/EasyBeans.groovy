
import service.test.impl.DefaultEasyExtensionDemoTestService

logger.info "[${extension.id}] registering Spring beans for core context"

easyCoreBeans {
    easyExtensionDemoTestService(DefaultEasyExtensionDemoTestService)
}

logger.info "[${extension.id}] registered Spring beans for core context"
