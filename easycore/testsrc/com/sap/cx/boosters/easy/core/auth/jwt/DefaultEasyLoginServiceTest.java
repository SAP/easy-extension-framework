/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.auth.jwt;

import com.sap.cx.boosters.easy.core.auth.jwt.impl.DefaultEasyLoginService;
import com.sap.cx.boosters.easy.core.auth.jwt.utils.EasyJwt;
import com.sap.cx.boosters.easy.core.model.EasyJwtBlackListModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.genericsearch.GenericSearchService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.search.SearchResult;
import org.apache.commons.configuration2.BaseConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
class DefaultEasyLoginServiceTest {

    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";

    private final BaseConfiguration configuration = new BaseConfiguration();
    private final ModelService modelService = mock(ModelService.class);
    private final DefaultEasyLoginService service = new DefaultEasyLoginService();

    @BeforeEach
    void setUp() {
        configuration.setProperty("easycore.jwt.private.key", "easycore/jwt/test/rsa-private.pem");
        configuration.setProperty("easycore.jwt.public.key", "easycore/jwt/test/rsa-public.pem");
        configuration.setProperty("easycore.jwt.shipped.key.allowed", true);
        final ConfigurationService configurationService = mock(ConfigurationService.class);
        when(configurationService.getConfiguration()).thenReturn(configuration);
        final GenericSearchService searchService = mock(GenericSearchService.class);
        final SearchResult<Object> nothing = mock(SearchResult.class);
        when(nothing.getResult()).thenReturn(List.of());
        when(searchService.search(any(de.hybris.platform.genericsearch.GenericSearchQuery.class))).thenReturn(nothing);
        when(searchService.search(any(de.hybris.platform.core.GenericQuery.class))).thenReturn(nothing);
        service.setConfigurationService(configurationService);
        service.setGenericSearchService(searchService);
        service.setModelService(modelService);
    }

    @Test
    void shippedKeyIsOnlyUsedWhenItIsAllowed() {
        final String token = service.generateEasyJwt(Map.of("uid", "buyer")).getToken();
        assertTrue(service.generateEasyJwtFromString(token).isValid());

        configuration.setProperty("easycore.jwt.shipped.key.allowed", false);
        check(token);
        configuration.clearProperty("easycore.jwt.shipped.key.allowed");
        check(token);
    }

    private void check(final String token) {
        final EasyJwt read = service.generateEasyJwtFromString(token);
        assertFalse(read.isValid());
        assertTrue(read.getClaims().isEmpty());
        final EasyJwt made = service.generateEasyJwt(Map.of("uid", "buyer"));
        assertFalse(made.isValid());
        assertEquals("", made.getToken());
    }

    /**
     * Keys are files in the classpath.
     */
    @Test
    void ownKeyIsUsed() throws Exception {
        final Path directory = Path.of(new ClassPathResource("easycore/jwt/test/rsa-public.pem").getFile().getParent());
        final KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        final KeyPair keys = generator.generateKeyPair();
        final Path privateKey = Files.createTempFile(directory, "own", ".pem");
        final Path publicKey = Files.createTempFile(directory, "own", ".pem");
        try {
            write(privateKey, "PRIVATE KEY", keys.getPrivate().getEncoded());
            write(publicKey, "PUBLIC KEY", keys.getPublic().getEncoded());
            configuration.setProperty("easycore.jwt.private.key", "easycore/jwt/test/" + privateKey.getFileName());
            configuration.setProperty("easycore.jwt.public.key", "easycore/jwt/test/" + publicKey.getFileName());
            configuration.setProperty("easycore.jwt.shipped.key.allowed", false);

            final EasyJwt read = service.generateEasyJwtFromString(service.generateEasyJwt(Map.of("uid", "buyer")).getToken());

            assertTrue(read.isValid());
            assertEquals("buyer", read.getClaims().get("uid"));
        } finally {
            Files.delete(privateKey);
            Files.delete(publicKey);
        }
    }

    private static void write(final Path file, final String type, final byte[] key) throws IOException {
        Files.writeString(file, "-----BEGIN " + type + "-----\n" + Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(key) + "\n-----END " + type + "-----\n");
    }

    /**
     * The list has the text of the token, so it must be the same for each way to write the signature.
     */
    @Test
    void addJwtToBlacklist_sameTextForEachWayToWriteTheSignature() {
        final String token = service.generateEasyJwt(Map.of("uid", "buyer")).getToken();
        final int last = token.length() - 1;
        final String other = token.substring(0, last) + LETTERS.charAt(LETTERS.indexOf(token.charAt(last)) ^ 1);
        assertNotEquals(token, other);
        final EasyJwt read = service.generateEasyJwtFromString(other);
        assertTrue(read.isValid());
        assertEquals(token, read.getToken());

        final EasyJwtBlackListModel entry = mock(EasyJwtBlackListModel.class);
        when(modelService.create(EasyJwtBlackListModel.class)).thenReturn(entry);
        service.addJwtToBlacklist(other);

        verify(entry).setToken(token);
    }
}
