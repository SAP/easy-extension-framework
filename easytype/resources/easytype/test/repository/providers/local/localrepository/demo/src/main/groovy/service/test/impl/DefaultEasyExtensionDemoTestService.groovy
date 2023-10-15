package easytype.test.repository.providers.local.localrepository.demo.src.main.groovy.service.test.impl

import easytype.test.repository.providers.local.localrepository.demo.src.main.groovy.service.test.EasyExtensionDemoTestService

class DefaultEasyExtensionDemoTestService implements EasyExtensionDemoTestService{

    @Override
    String getMessage(){
        return "hello Demo";
    }

}
