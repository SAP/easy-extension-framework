package com.sap.cx.boosters.easy.core.extension.task.exception;

import de.hybris.platform.servicelayer.exceptions.BusinessException;

public class EasyExtensionTaskConfigurationException extends BusinessException {
    public EasyExtensionTaskConfigurationException(String message) {
        super(message);
    }

    public EasyExtensionTaskConfigurationException(Throwable cause) {
        super(cause);
    }

    public EasyExtensionTaskConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
