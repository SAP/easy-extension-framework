package service.test.impl

import service.test.EasyExtensionDemoTestService

class DefaultEasyExtensionDemoTestService implements EasyExtensionDemoTestService{

    @Override
    String getMessage(){
        return "hello Demo";
    }

}
