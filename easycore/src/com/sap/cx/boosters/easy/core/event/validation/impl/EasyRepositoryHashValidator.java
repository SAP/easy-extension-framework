package com.sap.cx.boosters.easy.core.event.validation.impl;

import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

public class EasyRepositoryHashValidator extends AbstractEasyEventValidator {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRepositoryHashValidator.class);

    protected EasyRepositoryService easyRepositoryService;

    /**
     * @param easyEvent the easy
     */
    @Override
    protected void validateEvent(final EasyEventModel easyEvent) {
        validateParameterNotNull(easyEvent.getRepository(), "event repository can not be null");
        LOG.debug("Validating repository for event '{}'", easyEvent.getCode());
        final EasyRepositoryModel repository = easyEvent.getRepository();
        if (null != repository) {
            final EasyRepositoryProvider<EasyRepositoryModel> repositoryProvider = easyRepositoryService.getRepositoryProvider(repository.getItemtype());

            repositoryProvider.validateRepositoryHash(repository);
        }
        LOG.debug("Validated repository for event '{}' successfully.", easyEvent.getCode());
    }

    public void setEasyRepositoryService(final EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }
}
