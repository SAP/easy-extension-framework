/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.auth.jwt.utils.impl;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTCreator.Builder;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.sap.cx.boosters.easy.core.auth.jwt.utils.EasyJwt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.bouncycastle.util.io.pem.PemObject;
import org.bouncycastle.util.io.pem.PemReader;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.authentication.BadCredentialsException;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.security.Key;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.EncodedKeySpec;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Calendar;
import java.util.Date;
import java.util.Map;

/**
 * The type Jwt utils.
 */
public class JwtUtils {
    private static final Logger LOG = LoggerFactory.getLogger(JwtUtils.class);

    private static final String SHIPPED_PUBLIC_KEY = "easycore/jwt/test/rsa-public.pem";

    private JwtUtils() {
        // Not implemented
    }

    /**
     * Resolves the JWT {@link Algorithm} to use based on the provided algorithm name.
     * Currently, supports RSA-based algorithms (RSA256, RSA384, RSA512).
     *
     * @param algorithm     the algorithm name (e.g. "RSA")
     * @param publicKey     the RSA public key (maybe null for signing only)
     * @param privateKey    the RSA private key (maybe null for verification only)
     * @return the resolved {@link Algorithm}
     */
    private static Algorithm resolveAlgorithm(final String algorithm, final RSAPublicKey publicKey, final RSAPrivateKey privateKey) {
        if (algorithm == null) {
            return Algorithm.RSA512(publicKey, privateKey);
        }
        return switch (algorithm.toUpperCase()) {
            case "RSA256" -> Algorithm.RSA256(publicKey, privateKey);
            case "RSA384" -> Algorithm.RSA384(publicKey, privateKey);
            default -> Algorithm.RSA512(publicKey, privateKey);
        };
    }

    /**
     * Generate easy jwt.
     *
     * @param privateKeyPath the private key path
     * @param publicKeyPath  the public key path
     * @param algorithm      the algorithm (RSA256, RSA384, RSA512)
     * @param issuer         the issuer
     * @param expirySeconds  the expiry seconds
     * @param claims         the claims
     *
     * @return the easy jwt
     */
    public static EasyJwt generateEasyJwt(final String privateKeyPath, final String publicKeyPath, final String algorithm,
                                          final String issuer, final int expirySeconds, final Map<String, String> claims) {
        final EasyJwt jwt = new EasyJwt();

        try {
            final PrivateKey privateKey = readPrivateKeyFromFile(privateKeyPath, algorithm);
            final PublicKey publicKey = readPublicKeyFromFile(publicKeyPath, algorithm);
            final Date expiryTime = generateExpireTime(expirySeconds);

            final Algorithm jwtAlgorithm = resolveAlgorithm(algorithm, (RSAPublicKey) publicKey, (RSAPrivateKey) privateKey);
            final Builder builder = JWT.create().withIssuer(issuer);
            builder.withIssuedAt(Calendar.getInstance().getTime());
            builder.withExpiresAt(expiryTime);
            claims.forEach(builder::withClaim);

            jwt.setValid(true);
            jwt.setToken(builder.sign(jwtAlgorithm));
            jwt.setClaims(claims);
            jwt.setExpireTime(expiryTime);
        } catch (final JWTCreationException | IOException exception) {
            LOG.error("Generate JWT exception", exception);
        }

        return jwt;
    }

    private static PrivateKey readPrivateKeyFromFile(final String filepath, final String algorithm) throws IOException {
        return getPrivateKey(parsePEMFile((new ClassPathResource(filepath)).getFile()), algorithm);
    }

    private static PublicKey readPublicKeyFromFile(final String filepath, final String algorithm) throws IOException {
        return getPublicKey(parsePEMFile((new ClassPathResource(filepath)).getFile()), algorithm);
    }

    private static byte[] parsePEMFile(final File pemFile) throws IOException {
        if (!pemFile.isFile() || !pemFile.exists()) {
            throw new FileNotFoundException(String.format("The file '%s' doesn't exist.", pemFile.getAbsolutePath()));
        }

        try (final PemReader reader = new PemReader(new FileReader(pemFile))) {
            final PemObject pemObject = reader.readPemObject();
            return pemObject.getContent();
        }
    }

    private static PrivateKey getPrivateKey(final byte[] keyBytes, final String algorithm) {
        return (PrivateKey) generateKey(algorithm, new PKCS8EncodedKeySpec(keyBytes));
    }

    private static PublicKey getPublicKey(final byte[] keyBytes, final String algorithm) {
        return (PublicKey) generateKey(algorithm, new X509EncodedKeySpec(keyBytes));
    }

    private static Key generateKey(final String algorithm, final EncodedKeySpec keySpec) {
        Key key = null;
        try {
            final KeyFactory keyFactory = KeyFactory.getInstance(algorithm);
            if (keySpec instanceof PKCS8EncodedKeySpec) {
                key = keyFactory.generatePrivate(keySpec);
            } else {
                key = keyFactory.generatePublic(keySpec);
            }

        } catch (final NoSuchAlgorithmException exception) {
            LOG.error("The key given algorithm could not be found", exception);
        } catch (final InvalidKeySpecException exception) {
            LOG.error("Got exception while generating key", exception);
        }

        return key;
    }

    private static Date generateExpireTime(final int expirySeconds) {
        final Date now = new Date();
        final Calendar cal = Calendar.getInstance();
        cal.setTime(now);
        cal.add(Calendar.SECOND, expirySeconds);

        return cal.getTime();
    }

    /**
     * Validates and decodes a JWT token.
     *
     * @param authToken     the auth token
     * @param publicKeyPath the public key path
     * @param algorithm     the algorithm (RSA256, RSA384, RSA512)
     * @param jwtIssuer     the jwt issuer
     *
     * @return the easy jwt
     */
    public static EasyJwt generateEasyJwt(final String authToken, final String publicKeyPath, final String algorithm,
                                          final String jwtIssuer) {
        final EasyJwt jwt = new EasyJwt();
        jwt.setToken(authToken);

        try {
            final PublicKey publicKey = readPublicKeyFromFile(publicKeyPath, algorithm);
            if (publicKey != null) {
                final Algorithm jwtAlgorithm = resolveAlgorithm(algorithm, (RSAPublicKey) publicKey, null);
                final JWTVerifier verifier = JWT.require(jwtAlgorithm).withIssuer(jwtIssuer).build();
                final DecodedJWT decodedJwt = verifier.verify(authToken);
                decodedJwt.getClaims().forEach((key, value) -> jwt.getClaims().put(key, value.asString()));
                jwt.setToken(toUniqueText(decodedJwt));
                jwt.setValid(true);
                jwt.setExpireTime(decodedJwt.getExpiresAt());
            } else {
                LOG.error("The private key or public key is wrong");
            }
        } catch (final TokenExpiredException exception) {
            LOG.debug("Token expired: ", exception);
            throw new BadCredentialsException("Token expired");
        } catch (final JWTVerificationException | IOException exception) {
            LOG.debug("Token validation failed: ", exception);
        }

        return jwt;
    }


    /**
     * Tells if a key is the one that comes with the framework, also as a copy in another file. Everybody can read that one.
     *
     * @param publicKeyPath the path of the public key in the classpath
     * @param algorithm     the algorithm of the key
     * @return {@code true} if it is this key
     */
    public static boolean isShippedKey(final String publicKeyPath, final String algorithm) {
        try {
            final PublicKey key = readPublicKeyFromFile(publicKeyPath, algorithm);
            return key != null && key.equals(readPublicKeyFromFile(SHIPPED_PUBLIC_KEY, algorithm));
        } catch (final IOException exception) {
            // Without the file, no token can be made or checked either
            LOG.debug("A public key can't be read", exception);
            return false;
        }
    }

    /**
     * The last character of the signature has bits without a meaning, so several texts are the same token. The list of tokens
     * that are not valid any more needs one text for all of them.
     */
    private static String toUniqueText(final DecodedJWT token) {
        final byte[] signature = Base64.getUrlDecoder().decode(token.getSignature());
        return token.getHeader() + "." + token.getPayload() + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
    }
}
