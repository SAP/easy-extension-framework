package com.sap.cx.boosters.easyrest.service.impl;

import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.model.EasyRestApiClientModel;
import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.security.data.ApiKeyData;
import com.sap.cx.boosters.easyrest.service.EasyApiKeyService;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.security.auth.AuthenticationException;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;

import java.security.SecureRandom;
import java.util.*;

public class DefaultEasyApiKeyService implements EasyApiKeyService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final Base64.Encoder BASE64_ENCODER = Base64.getUrlEncoder();

    private UserService userService;

    @Override
    public void validateApiKey(EasyRestModel easyRest, ApiKeyData apiKeyData) throws AuthenticationException {
        if (easyRest.getAuthenticationMethod() != AuthenticationMethod.API_KEY) {
            throw new AuthenticationException(String.format("Authentication method [%s] is not applicable for easy rest [%s] ", easyRest.getAuthenticationMethod(), easyRest.getName()));
        }
        EasyRestApiClientModel apiClient;

        EasyRestGroupModel easyRestGroup = easyRest.getEasyRestGroup();
        if (null == easyRestGroup || CollectionUtils.isEmpty(easyRestGroup.getApiClients())) {
            throw new AuthenticationException("Invalid API key");
        } else {
            Set<EasyRestApiClientModel> apiClients = easyRestGroup.getApiClients();

            Optional<EasyRestApiClientModel> apiClientOptional = apiClients.stream().filter(it -> matchClientOrKeys(apiKeyData, it)).findFirst();
            if (apiClientOptional.isPresent()) {
                apiClient = apiClientOptional.get();
            } else {
                throw new AuthenticationException("Invalid API key");
            }
        }

        if (BooleanUtils.isFalse(apiClient.getActive())) {
            throw new AuthenticationException("Invalid API key");
        }

        if (!(this.validateKey(apiKeyData.getApiKey(), apiClient))) {
            throw new AuthenticationException("API key is invalid");
        }

        UserModel apiClientUser = apiClient.getUser();
        if (null != apiClientUser) {
            userService.setCurrentUser(apiClientUser);
        }
    }

    private static boolean matchClientOrKeys(ApiKeyData apiKeyData, EasyRestApiClientModel it) {
        return StringUtils.equals(it.getId(), apiKeyData.getClient()) || StringUtils.equals(it.getPrimaryKey(), apiKeyData.getApiKey()) || StringUtils.equals(it.getSecondaryKey(), apiKeyData.getApiKey());
    }

    private boolean validateKey(String apiKey, EasyRestApiClientModel client) throws AuthenticationException {
        if (StringUtils.equals(client.getPrimaryKey(), apiKey)) {
            if (null != client.getPrimaryKeyExpiry() && client.getPrimaryKeyExpiry().before(new Date())) {
                throw new AuthenticationException("API key expired");
            }
            return true;
        } else if (StringUtils.equals(client.getSecondaryKey(), apiKey)) {
            if (null != client.getSecondaryKeyExpiry() && client.getSecondaryKeyExpiry().before(new Date())) {
                throw new AuthenticationException("API key expired");
            }
            return true;
        } else {
            return false;
        }

    }

    @Override
    public String generateApiKey(EasyRestApiClientModel client) {
        byte[] randomBytes = new byte[10];
        SECURE_RANDOM.nextBytes(randomBytes);

        return BASE64_ENCODER.encodeToString((client.getPk().getLongValueAsString() + Arrays.toString(randomBytes)).getBytes());
    }

    public void setUserService(UserService userService) {
        this.userService = userService;
    }
}
