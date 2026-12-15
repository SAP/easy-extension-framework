package com.sap.cx.boosters.easy.core.event.validation.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.validation.ValidationException;
import java.nio.file.Path;

public class EasyRepositoryCheckoutStatusValidator extends EasyRepositoryHashValidator {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRepositoryCheckoutStatusValidator.class);

    /**
     * @param easyEvent the easy
     */
    @Override
    protected void validateEvent(final EasyEventModel easyEvent) {
        super.validateEvent(easyEvent);
        LOG.debug("Validating repository checkout status for event '{}'", easyEvent.getCode());
        if (easyEvent.getType() == EasyEventTypeEnum.INSTALL_EXTENSION) {
            final EasyRepositoryModel repository = easyEvent.getRepository();
            if (null != repository && !(repository instanceof EasyLocalRepositoryModel) && !Path.of(easyCoreHelper.getRepositoryBaseDirectory(), easyEvent.getRepository().getLocation()).toFile().exists()) {
                throw new ValidationException("The easy repository is not checked out. Please update the repository and try again.");
            }
            LOG.debug("Validated repository checkout status for event '{}' successfully.", easyEvent.getCode());
        }
    }

}
