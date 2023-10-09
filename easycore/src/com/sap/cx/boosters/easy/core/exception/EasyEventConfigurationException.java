package com.sap.cx.boosters.easy.core.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import de.hybris.platform.servicelayer.exceptions.ConfigurationException;

public class EasyEventConfigurationException extends ConfigurationException {
    public EasyEventConfigurationException(String message, JsonProcessingException exception) {
        super(message, exception);
    }
}
