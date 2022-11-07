/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.backoffice.services.impl;

import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.sap.cx.boosters.easy.easybackoffice.services.impl.DefaultBackofficeConfigUpdateService;
import com.sap.cx.boosters.easytype.backoffice.labels.EasyResourcesLabelLocator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

public class EasyTypeBackofficeConfigUpdateService extends DefaultBackofficeConfigUpdateService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyTypeBackofficeConfigUpdateService.class);
    public static final String LABELS = "labels";
    private final Map<Path, EasyResourcesLabelLocator> easyExtensionResourceLocators = new ConcurrentHashMap<>();

    @Override
    protected void listenEvent(BackofficeConfigurationUpdateEvent event) {
        super.listenEvent(event);
        registerLabelLocator(event);
    }

    private void registerLabelLocator(BackofficeConfigurationUpdateEvent event) {
        try (Stream<Path> pathStream = Files.list(Path.of(event.getConfigurationPath()).getParent())) {
            pathStream.filter(Files::isDirectory).filter(path -> LABELS.equals(path.getFileName().toString())).forEach(path -> {
                LOG.info("Registering label locator for for easy extension id '{}'", event.getEasyExtensionId());
                LOG.info("Labels are located at '{}'", path);
                EasyResourcesLabelLocator labelLocator;
                if (easyExtensionResourceLocators.containsKey(path)) {
                    labelLocator = easyExtensionResourceLocators.get(path);
                } else {
                    labelLocator = new EasyResourcesLabelLocator();
                    labelLocator.setLocation(path.toString());
                }
                labelLocator.setLocation(path.toString());
                labelLocator.setName(LABELS);
                labelLocator.init();
                easyExtensionResourceLocators.putIfAbsent(path, labelLocator);
                LOG.info("Registered label locator for for easy extension id '{}'", event.getEasyExtensionId());
            });
        } catch (IOException e) {
            LOG.error("Error occurred while registering backoffice labels locator for easy extension id '{}'",
                    event.getEasyExtensionId(), e);
        }

    }
}
