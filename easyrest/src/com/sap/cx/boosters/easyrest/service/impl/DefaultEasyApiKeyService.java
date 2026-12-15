package com.sap.cx.boosters.easyrest.service.impl;

import com.sap.cx.boosters.easyrest.model.EasyRestApiClientModel;
import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.security.data.ApiKeyData;
import com.sap.cx.boosters.easyrest.service.EasyApiKeyService;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.security.auth.AuthenticationException;
import de.hybris.platform.webservicescommons.oauth2.client.OAuthClientSecretEncoderProvider;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.SecureRandom;
import java.util.*;

/**
 * Default implementation of {@link EasyApiKeyService} providing API key generation,
 * hashing, and validation for the EasyRest API key authentication flow.
 *
 * <p>Keys are 32 random bytes encoded as base64url without padding (~43 characters).
 * Hashing delegates to the platform {@code defaultOAuthClientSecretEncoderProvider} bean
 * ({@code DelegatingPasswordEncoder} backed by Argon2id), so algorithm parameters and
 * constant-time comparison are owned by the platform and stay in sync with its upgrades.
 *
 * <p>Validation evaluates both the primary and secondary key slots on every call to prevent
 * timing side-channels from revealing which slot a key occupies. Expired keys return the
 * same failure result as wrong keys — no expiry oracle is exposed to the caller.
 */
public class DefaultEasyApiKeyService implements EasyApiKeyService {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyApiKeyService.class);

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final Base64.Encoder BASE64_ENCODER = Base64.getUrlEncoder().withoutPadding();

    // Delegates to DelegatingPasswordEncoder (Argon2id by default). Platform owns salt
    // generation, algorithm parameters, and constant-time comparison.
    private OAuthClientSecretEncoderProvider oAuthClientSecretEncoderProvider;

    /**
     * Validates the API key carried in {@code apiKeyData} against the API clients
     * registered on the endpoint's {@link EasyRestGroupModel}.
     *
     * @param easyRest   the endpoint model whose group defines the allowed API clients
     * @param apiKeyData the client ID and raw API key extracted from the request headers
     * @return the {@link UserModel} associated with the matched API client, or {@code null}
     *         if the client has no linked user
     * @throws AuthenticationException if the client ID is unknown, the client is inactive,
     *                                 or the key does not match (or is expired)
     */
    @Override
    public UserModel validateApiKey(EasyRestModel easyRest, ApiKeyData apiKeyData) throws AuthenticationException {
        EasyRestGroupModel easyRestGroup = easyRest.getEasyRestGroup();
        if (null == easyRestGroup || CollectionUtils.isEmpty(easyRestGroup.getApiClients())) {
            throw new AuthenticationException("Invalid API key");
        }

        String clientId = apiKeyData.getClient();
        if (StringUtils.isBlank(clientId)) {
            throw new AuthenticationException("Invalid API key");
        }

        EasyRestApiClientModel apiClient;
        try {
            apiClient = easyRestGroup.getApiClients()
                    .stream()
                    .filter(it -> clientId.equals(it.getId()))
                    .findFirst()
                    .orElseThrow(() -> new AuthenticationException("Invalid API key"));
        } catch (AuthenticationException e) {
            throw e;
        } catch (Exception e) {
            // Lazy-load failure (e.g. closed Hybris session on a pooled thread) — treat as
            // not-found rather than propagating a 500 that leaks infrastructure detail.
            // Avoid calling easyRestGroup.getName() here: if the failure is a session/transaction
            // error, that call may itself trigger a lazy load and throw, masking the original.
            LOG.warn("Failed to load API clients: {}", e.getMessage());
            throw new AuthenticationException("Invalid API key");
        }

        if (!Boolean.TRUE.equals(apiClient.getActive())) {
            throw new AuthenticationException("Invalid API key");
        }

        if (!this.validateKey(apiKeyData.getApiKey(), apiClient)) {
            throw new AuthenticationException("Invalid API key");
        }

        return apiClient.getUser();
    }

    /**
     * Returns {@code true} only when the incoming key matches a stored slot AND that slot
     * has not expired.
     *
     * <p>Both slots are always evaluated before returning so the response time does not reveal
     * which slot the key occupies. An expired-but-correct key returns {@code false} — identical
     * to a wrong key — so callers cannot distinguish "correct key, expired" from "wrong key".
     */
    private boolean validateKey(String incomingKey, EasyRestApiClientModel client) {
        if (StringUtils.isBlank(incomingKey)) {
            return false;
        }
        boolean primaryMatch = verifyKeyAgainstStored(incomingKey, client.getPrimaryKey());
        boolean secondaryMatch = verifyKeyAgainstStored(incomingKey, client.getSecondaryKey());

        // Single instant shared by both checks to avoid a race where the clock ticks between them.
        Date now = new Date();
        if (primaryMatch) {
            if (client.getPrimaryKeyExpiry() != null && client.getPrimaryKeyExpiry().before(now)) {
                return false;
            }
            return true;
        }
        if (secondaryMatch) {
            if (client.getSecondaryKeyExpiry() != null && client.getSecondaryKeyExpiry().before(now)) {
                return false;
            }
            return true;
        }
        return false;
    }

    /**
     * Invokes the platform password encoder to compare {@code incomingKey} against
     * {@code storedValue}. Returns {@code false} if the stored value is blank or malformed
     * rather than propagating an exception — a corrupt record is treated as no-match so a
     * single bad DB row cannot cause a 500 or leak infrastructure detail.
     */
    private boolean verifyKeyAgainstStored(String incomingKey, String storedValue) {
        if (StringUtils.isBlank(storedValue)) {
            return false;
        }
        try {
            return oAuthClientSecretEncoderProvider.getPasswordEncoder().matches(incomingKey, storedValue);
        } catch (Exception e) {
            // Malformed stored value (corruption or manual DB edit) — treat as no-match, not a 500.
            LOG.warn("Stored key value is malformed and cannot be verified: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Generates a cryptographically random API key as 32 bytes encoded in base64url without
     * padding, producing a ~43-character string safe for use in HTTP headers.
     *
     * @return a new plaintext API key; never {@code null} or blank
     */
    @Override
    public String generateApiKey() {
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);
        return BASE64_ENCODER.encodeToString(randomBytes);
    }

    /**
     * Encodes {@code plainTextKey} using the platform {@code DelegatingPasswordEncoder}
     * (Argon2id), generating a fresh random salt on each call.
     *
     * <p>The output format is {@code {argon2}$argon2id$...} and is safe to store directly
     * in the {@code primaryKey} / {@code secondaryKey} fields of {@link EasyRestApiClientModel}.
     *
     * @param plainTextKey the raw API key returned by {@link #generateApiKey()}
     * @return the encoded hash string
     * @throws IllegalArgumentException if {@code plainTextKey} is null or blank
     */
    @Override
    public String hashApiKey(String plainTextKey) {
        if (StringUtils.isBlank(plainTextKey)) {
            throw new IllegalArgumentException("plainTextKey must not be null or blank");
        }
        return oAuthClientSecretEncoderProvider.getPasswordEncoder().encode(plainTextKey);
    }

    /**
     * Spring setter injection for the platform OAuth client secret encoder provider.
     * Required; must be set before this service is used.
     */
    public void setOAuthClientSecretEncoderProvider(final OAuthClientSecretEncoderProvider oAuthClientSecretEncoderProvider) {
        this.oAuthClientSecretEncoderProvider = oAuthClientSecretEncoderProvider;
    }
}
