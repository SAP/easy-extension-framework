package com.sap.cx.boosters.easyrest.service;

import com.sap.cx.boosters.easyrest.model.EasyRestApiClientModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.security.data.ApiKeyData;
import de.hybris.platform.servicelayer.security.auth.AuthenticationException;

public interface EasyApiKeyService {

    void validateApiKey(EasyRestModel easyRest, ApiKeyData apiKey) throws AuthenticationException;

    String generateApiKey(EasyRestApiClientModel client);

}
