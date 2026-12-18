package com.sap.cx.boosters.easyrest.service;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.security.data.ApiKeyData;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.security.auth.AuthenticationException;

public interface EasyApiKeyService {

    /**
     * Validates the API key and returns the UserModel associated with the matched client,
     * or null if the client has no associated user. The caller is responsible for calling
     * setCurrentUser() — this method never mutates thread-local state.
     */
    UserModel validateApiKey(EasyRestModel easyRest, ApiKeyData apiKey) throws AuthenticationException;

    /**
     * Generates a new API key token that embeds the client ID, in the format
     * {@code <clientId>.<rawKey>}. Only the raw key portion is stored (hashed);
     * the full token is shown to the user once and never stored.
     */
    String generateApiKey(String clientId);

    /**
     * Hashes a plaintext API key for secure storage using the platform DelegatingPasswordEncoder.
     *
     * @return encoded string in the form {@code {argon2}$argon2id$...} suitable for storing
     *         in {@code primaryKey} / {@code secondaryKey} and verified via
     *         {@code OAuthClientSecretEncoderProvider.getPasswordEncoder().matches()}
     */
    String hashApiKey(String plainTextKey);

}
