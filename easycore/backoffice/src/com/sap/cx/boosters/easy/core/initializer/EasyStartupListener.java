package com.sap.cx.boosters.easy.core.initializer;

import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;

public class EasyStartupListener implements ApplicationListener<ContextRefreshedEvent> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyStartupListener.class);

    private EasyInstaller easyInstaller;

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        LOG.info("Re-installing previously installed easy extensions.");
        easyInstaller.reinstallOnStartup();
        LOG.info("Re-installed previously installed easy extensions.");
    }

    public void setEasyInstaller(EasyInstaller easyInstaller) {
        this.easyInstaller = easyInstaller;
    }
}
