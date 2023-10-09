package com.sap.cx.boosters.easy.core.event.validation.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.validation.ValidationException;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

public class EasyExtensionCompatibilityValidator extends EasyRepositoryCheckoutStatusValidator {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionCompatibilityValidator.class);

    @Override
    protected void validateEvent(EasyEventModel easyEvent) {
        validateParameterNotNull(easyEvent.getExtension(), "event must have associated extension.");
        super.validateEvent(easyEvent);
        if (null != easyEvent.getExtension() && easyEvent.getType() == EasyEventTypeEnum.INSTALL_EXTENSION) {
            LOG.debug("Validating easy extension compatibility for event '{}'", easyEvent.getCode());
            if (!easyConfigurationHelper.isSupportedEasyVersion(easyEvent.getExtension())) {
                throw new ValidationException("Easy extension is not compatible with installed easy version.");
            }
            LOG.debug("Validated easy extension compatibility for event '{}'", easyEvent.getCode());
        }
    }

}
