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
import org.springframework.beans.factory.InitializingBean;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;

/**
 * Default implementation of {@link EasyApiKeyService} providing API key generation,
 * hashing, and validation for the EasyRest API key authentication flow.
 *
 * <p>Keys are 32 random bytes encoded as base64url without padding (~43 characters).
 * The client ID is AES-GCM encrypted into an opaque prefix so the token reveals no
 * identity information. Token format: {@code <base64url(iv+ciphertext+tag)>.<rawKey>}.
 *
 * <p>Hashing delegates to the platform {@code defaultOAuthClientSecretEncoderProvider} bean
 * ({@code DelegatingPasswordEncoder} backed by Argon2id), so algorithm parameters and
 * constant-time comparison are owned by the platform and stay in sync with its upgrades.
 *
 * <p>Validation evaluates both the primary and secondary key slots on every call to prevent
 * timing side-channels from revealing which slot a key occupies. Expired keys return the
 * same failure result as wrong keys — no expiry oracle is exposed to the caller.
 */
public class DefaultEasyApiKeyService implements EasyApiKeyService, InitializingBean {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyApiKeyService.class);

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final Base64.Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder BASE64_URL_DECODER = Base64.getUrlDecoder();

    private static final String AES_GCM_ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final int REQUIRED_KEY_BYTES = 32;

    // Delegates to DelegatingPasswordEncoder (Argon2id by default). Platform owns salt
    // generation, algorithm parameters, and constant-time comparison.
    private OAuthClientSecretEncoderProvider oAuthClientSecretEncoderProvider;

    // Injected as base64 string via Spring; converted to SecretKey in afterPropertiesSet().
    private String clientIdEncryptionKeyBase64;
    private SecretKey encryptionKey;

    /**
     * Validates that all required dependencies are set and builds the AES key.
     * A missing or malformed key fails at startup rather than at the first API call.
     */
    @Override
    public void afterPropertiesSet() {
        if (StringUtils.isBlank(clientIdEncryptionKeyBase64)) {
            throw new IllegalStateException(
                    "Required property 'easyrest.apikey.encryption.secret' is not configured");
        }
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(clientIdEncryptionKeyBase64.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "Property 'easyrest.apikey.encryption.secret' is not valid base64", e);
        }
        if (keyBytes.length != REQUIRED_KEY_BYTES) {
            throw new IllegalStateException(
                    "Property 'easyrest.apikey.encryption.secret' must decode to exactly 32 bytes (256-bit AES key); got " + keyBytes.length);
        }
        encryptionKey = new SecretKeySpec(keyBytes, "AES");
    }

    /**
     * Validates the API key carried in {@code apiKeyData} against the API clients
     * registered on the endpoint's {@link EasyRestGroupModel}.
     *
     * @param easyRest   the endpoint model whose group defines the allowed API clients
     * @param apiKeyData the encrypted client ID prefix and raw API key extracted from the request
     * @return the {@link UserModel} associated with the matched API client, or {@code null}
     *         if the client has no linked user
     * @throws AuthenticationException if the token is malformed, the client ID is unknown,
     *                                 the client is inactive, or the key does not match (or is expired)
     */
    @Override
    public UserModel validateApiKey(EasyRestModel easyRest, ApiKeyData apiKeyData) throws AuthenticationException {
        EasyRestGroupModel easyRestGroup = easyRest.getEasyRestGroup();
        if (null == easyRestGroup || CollectionUtils.isEmpty(easyRestGroup.getApiClients())) {
            throw new AuthenticationException("Invalid API key");
        }

        String encryptedPrefix = apiKeyData.getClient();
        if (StringUtils.isBlank(encryptedPrefix)) {
            throw new AuthenticationException("Invalid API key");
        }

        String clientId;
        try {
            clientId = decryptClientId(encryptedPrefix);
        } catch (Exception e) {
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
     * Generates a new API key token with an opaque AES-GCM encrypted prefix carrying the
     * client ID, in the format {@code <base64url(iv+ciphertext+tag)>.<rawKey>}.
     * The raw key is 32 cryptographically random bytes encoded as base64url without padding
     * (~43 characters). The separator {@code .} is unambiguous because base64url never
     * produces it.
     *
     * <p>The full token is shown to the user once and never stored. Only the raw key portion
     * (after the first {@code .}) is passed to {@link #hashApiKey} for secure storage.
     *
     * @param clientId the ID of the API client this key is generated for; must not be blank
     * @return the full API key token
     */
    @Override
    public String generateApiKey(final String clientId) {
        if (StringUtils.isBlank(clientId)) {
            throw new IllegalArgumentException("clientId must not be null or blank");
        }
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);
        String rawKey = BASE64_URL_ENCODER.encodeToString(randomBytes);
        String encryptedPrefix = encryptClientId(clientId);
        return encryptedPrefix + '.' + rawKey;
    }

    /**
     * Encodes the raw key portion of {@code apiKeyToken} using the platform
     * {@code DelegatingPasswordEncoder} (Argon2id), generating a fresh random salt on each call.
     *
     * <p>The prefix before the first {@code .} is the encrypted client ID and is not hashed.
     * Only the raw key portion (after the first {@code .}) is hashed and stored.
     * If there is no {@code .}, the entire value is hashed for backwards compatibility.
     */
    @Override
    public String hashApiKey(String apiKeyToken) {
        if (StringUtils.isBlank(apiKeyToken)) {
            throw new IllegalArgumentException("plainTextKey must not be null or blank");
        }
        int dotIndex = apiKeyToken.indexOf('.');
        String rawKey = dotIndex > 0 ? apiKeyToken.substring(dotIndex + 1) : apiKeyToken;
        return oAuthClientSecretEncoderProvider.getPasswordEncoder().encode(rawKey);
    }

    /**
     * Encrypts {@code clientId} using AES-GCM with a fresh random 96-bit IV.
     * Returns base64url(iv[12] + ciphertext + gcmTag[16]).
     */
    private String encryptClientId(String clientId) {
        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            SECURE_RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(AES_GCM_ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(clientId.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);
            return BASE64_URL_ENCODER.encodeToString(combined);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to encrypt client ID", e);
        }
    }

    /**
     * Decrypts an encrypted prefix produced by {@link #encryptClientId}.
     * Throws {@link IllegalArgumentException} if the input is malformed or the GCM tag fails.
     */
    private String decryptClientId(String encryptedPrefix) {
        try {
            byte[] combined = BASE64_URL_DECODER.decode(encryptedPrefix);
            if (combined.length <= GCM_IV_LENGTH) {
                throw new IllegalArgumentException("Encrypted prefix too short");
            }
            byte[] iv = Arrays.copyOf(combined, GCM_IV_LENGTH);
            byte[] ciphertext = Arrays.copyOfRange(combined, GCM_IV_LENGTH, combined.length);
            Cipher cipher = Cipher.getInstance(AES_GCM_ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, encryptionKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to decrypt client ID prefix", e);
        }
    }

    public void setOAuthClientSecretEncoderProvider(final OAuthClientSecretEncoderProvider oAuthClientSecretEncoderProvider) {
        this.oAuthClientSecretEncoderProvider = oAuthClientSecretEncoderProvider;
    }

    public void setClientIdEncryptionKeyBase64(final String clientIdEncryptionKeyBase64) {
        this.clientIdEncryptionKeyBase64 = clientIdEncryptionKeyBase64;
    }
}
