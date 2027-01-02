/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogData;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import com.sap.cx.boosters.easy.core.security.EasySecrets;
import com.sap.cx.boosters.easy.core.security.EasySettings;
import jakarta.annotation.Resource;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Takes the secrets of the repository and of its extensions out of the logs of an event: errors can name them.
 */
@Component
public class EasyEventLogSecrets {

    @Resource
    private EasyRepositoryService easyRepositoryService;

    @Resource
    private EasyExtensionService easyExtensionService;

    /**
     * @param event the event, which is changed
     * @return the same event
     */
    public EasyEventLogData hide(final EasyEventLogData event) {
        final List<EasyTaskLogData> tasks = MapUtils.emptyIfNull(event.getClusterLogData()).values().stream().flatMap(Collection::stream)
                .flatMap(node -> MapUtils.emptyIfNull(node.getLogs()).values().stream()).filter(task -> CollectionUtils.isNotEmpty(task.getLogs())).toList();
        if (!tasks.isEmpty()) {
            final EasyRepositoryModel repository = easyRepositoryService.getRepositoryByCode(event.getRepository());
            final Set<String> values = this.getSecretValues(event);
            tasks.forEach(task -> task.setLogs(task.getLogs().stream().map(line -> EasySecrets.hide(EasySecrets.hide(line, values), repository)).toList()));
        }
        return event;
    }

    private Set<String> getSecretValues(final EasyEventLogData event) {
        final List<EasyExtension> extensions = null == event.getExtensionId()
                ? easyRepositoryService.getRepositoryForCode(event.getRepository()).getExtensions()
                : List.of(easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(event.getRepository(), event.getExtensionId()));
        return extensions.stream().map(extension -> new EasySettings(extension.getConfigurationSchema(), extension.getConfiguration()))
                .flatMap(settings -> settings.getSecretValues().stream()).collect(Collectors.toSet());
    }
}
