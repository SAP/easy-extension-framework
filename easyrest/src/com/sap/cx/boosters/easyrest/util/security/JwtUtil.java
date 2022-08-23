/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.util.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.auth0.jwt.interfaces.Claim;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.auth0.jwt.interfaces.Payload;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.bouncycastle.util.io.pem.PemObject;
import org.bouncycastle.util.io.pem.PemReader;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.authentication.BadCredentialsException;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.Charset;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.EncodedKeySpec;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Collection;
import java.util.Date;

public final class JwtUtil {

    private static final Logger LOG = Logger.getLogger(JwtUtil.class);

    public static final String TOKEN_EXPIRED = "Token expired!";

    private JwtUtil(){
        // private constructor to avoid instantiation of utility class
    }

    //TODO : parameterize Issuer
    public static DecodedJWT getDecodedToken(String authToken, String publicKeyPath, String algorithm) {
        try {
            final PublicKey pubKey = readPublicKeyFromFile(publicKeyPath, algorithm);
            if (pubKey != null) {
                final Algorithm rsa512 = Algorithm.RSA512((RSAPublicKey) pubKey, null);
                final JWTVerifier verifier = JWT.require(rsa512).withIssuer("easy").build();
                return verifier.verify(authToken);
            } else {
                LOG.error("The private key or public key is wrong");
            }
        }catch (TokenExpiredException exception){
            LOG.error("Token expired: ", exception);
            throw new BadCredentialsException(TOKEN_EXPIRED);
        }
        catch (final JWTVerificationException | IOException exception) {
            LOG.error("Token validation failed: ", exception);
        }

        return null;
    }

    public static boolean isValidToken(Payload payload) {
        final Date currentDate = new Date();
        return payload.getExpiresAt() != null && currentDate.before(payload.getExpiresAt());
    }

    public static String getJwtClaim(Payload payload, String claim) {
        final Claim claimValue = payload.getClaim(claim);
        if (claimValue.isNull()) {
            return StringUtils.EMPTY;
        }
        return claimValue.asString();
    }

    public static Collection<Long> getCatalogVersionPks(String catalogVersions) {
        return new Gson().fromJson(catalogVersions, new TypeToken<Collection<Long>>() {
        }.getType());
    }

    public static byte[] parsePEMFile(final File pemFile) throws IOException {
        if (!pemFile.isFile() || !pemFile.exists()) {
            throw new FileNotFoundException(String.format("The file '%s' doesn't exist.", pemFile.getAbsolutePath()));
        }

        try(final PemReader reader = new PemReader(new FileReader(pemFile, Charset.defaultCharset()))) {
            final PemObject pemObject = reader.readPemObject();
            return pemObject.getContent();
        }
    }

    public static PublicKey readPublicKeyFromFile(final String filepath, final String algorithm)
            throws IOException {
        byte[] bytes = parsePEMFile((new ClassPathResource(filepath)).getFile());
        return getPublicKey(bytes, algorithm);
    }

    public static PrivateKey readPrivateKeyFromFile(final String filepath, final String algorithm)
            throws IOException {
        byte[] bytes = parsePEMFile((new ClassPathResource(filepath)).getFile());
        return getPrivateKey(bytes, algorithm);
    }

    private static PublicKey getPublicKey(final byte[] keyBytes, final String algorithm) {
        PublicKey publicKey;
        try {
            final KeyFactory kf = KeyFactory.getInstance(algorithm);
            final EncodedKeySpec keySpec = new X509EncodedKeySpec(keyBytes);
            publicKey = kf.generatePublic(keySpec);
        } catch (final NoSuchAlgorithmException e) {
            LOG.error("Got exception while get public key, the given algorithm could not be found", e);
            return null;
        } catch (final InvalidKeySpecException e) {
            LOG.error("Got exception while get public key", e);
            return null;
        }

        return publicKey;
    }

    public static PrivateKey getPrivateKey(final byte[] keyBytes, final String algorithm) {
        PrivateKey privateKey;
        try {
            final KeyFactory kf = KeyFactory.getInstance(algorithm);
            final EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(keyBytes);
            privateKey = kf.generatePrivate(keySpec);
        } catch (final NoSuchAlgorithmException e) {
            LOG.error("Got exception while get private key, the given algorithm could not be found", e);
            return null;
        } catch (final InvalidKeySpecException e) {
            LOG.error("Got exception while get private key", e);
            return null;
        }

        return privateKey;
    }
}
