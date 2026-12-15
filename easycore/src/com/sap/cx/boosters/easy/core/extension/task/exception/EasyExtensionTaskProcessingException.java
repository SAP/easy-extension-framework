package com.sap.cx.boosters.easy.core.extension.task.exception;

import de.hybris.platform.servicelayer.exceptions.SystemException;

public class EasyExtensionTaskProcessingException extends SystemException {
    public EasyExtensionTaskProcessingException(String message) {
        super(message);
    }
    
    public EasyExtensionTaskProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}
