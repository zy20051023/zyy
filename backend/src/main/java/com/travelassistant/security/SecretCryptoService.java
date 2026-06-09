package com.travelassistant.security;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class SecretCryptoService {
    private static final String PREFIX = "enc:";
    private static final String VERSION = "v1";
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;
    private static final String SECRET_KEY_ENV = "TRAVEL_ASSISTANT_SECRET_KEY";
    private static final String DEFAULT_SECRET_KEY = "travel-assistant-local-default-secret-key";

    private final SecureRandom secureRandom = new SecureRandom();
    private final SecretKeySpec keySpec;

    public SecretCryptoService() {
        this(resolveSecretKey());
    }

    SecretCryptoService(String secretKey) {
        this.keySpec = new SecretKeySpec(sha256(secretKey), "AES");
    }

    public String encrypt(String plainText) {
        if (plainText == null || plainText.isEmpty() || plainText.isBlank()) {
            return plainText;
        }
        try {
            byte[] iv = new byte[IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
            return PREFIX + VERSION + ":" + encoder.encodeToString(iv) + ":" + encoder.encodeToString(encrypted);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to encrypt secret.", ex);
        }
    }

    public String decrypt(String storedValue) {
        if (storedValue == null || storedValue.isEmpty() || storedValue.isBlank()) {
            return storedValue;
        }
        if (!storedValue.startsWith(PREFIX)) {
            return storedValue;
        }
        String[] parts = storedValue.split(":", 4);
        if (parts.length != 4 || !VERSION.equals(parts[1])) {
            throw new IllegalStateException("Unsupported encrypted secret format.");
        }
        try {
            Base64.Decoder decoder = Base64.getUrlDecoder();
            byte[] iv = decoder.decode(parts[2]);
            byte[] encrypted = decoder.decode(parts[3]);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException | GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to decrypt secret.", ex);
        }
    }

    private static String resolveSecretKey() {
        String envValue = System.getenv(SECRET_KEY_ENV);
        return StringUtils.hasText(envValue) ? envValue : DEFAULT_SECRET_KEY;
    }

    private static byte[] sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to derive secret key.", ex);
        }
    }
}
