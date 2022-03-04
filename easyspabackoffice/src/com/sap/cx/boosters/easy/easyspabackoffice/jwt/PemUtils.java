package com.sap.cx.boosters.easy.easyspabackoffice.jwt;

import org.apache.log4j.Logger;
import org.bouncycastle.util.io.pem.PemObject;
import org.bouncycastle.util.io.pem.PemReader;
import org.springframework.core.io.ClassPathResource;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.EncodedKeySpec;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;

public class PemUtils {
    private static final Logger LOG = Logger.getLogger(PemUtils.class);

    private PemUtils() {
        // Not implemented
    }

    public static byte[] parsePEMFile(final File pemFile) throws IOException {
        if (!pemFile.isFile() || !pemFile.exists()) {
            throw new FileNotFoundException(String.format("The file '%s' doesn't exist.", pemFile.getAbsolutePath()));
        }

        try(final PemReader reader = new PemReader(new FileReader(pemFile))) {
            final PemObject pemObject = reader.readPemObject();
            return pemObject.getContent();
        }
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
        PrivateKey privateKey = null;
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

    public static PublicKey readPublicKeyFromFile(final String filepath, final String algorithm)
            throws IOException {
        byte[] bytes = PemUtils.parsePEMFile((new ClassPathResource(filepath)).getFile());
        return PemUtils.getPublicKey(bytes, algorithm);
    }

    public static PrivateKey readPrivateKeyFromFile(final String filepath, final String algorithm)
            throws IOException {
        byte[] bytes = PemUtils.parsePEMFile((new ClassPathResource(filepath)).getFile());
        return PemUtils.getPrivateKey(bytes, algorithm);
    }
}
