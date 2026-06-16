package com.travelassistant.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecretCryptoServiceTest {
    private final SecretCryptoService cryptoService = new SecretCryptoService();

    @Test
    void encryptReturnsEncryptedValueWithoutPlainTextAndDecryptRestoresOriginal() {
        String encrypted = cryptoService.encrypt("secret");

        assertTrue(encrypted.startsWith("enc:"));
        assertFalse(encrypted.contains("secret"));
        assertNotEquals("secret", encrypted);
        assertEquals("secret", cryptoService.decrypt(encrypted));
    }

    @Test
    void decryptReturnsLegacyPlainTextValueAsIs() {
        assertEquals("legacy-key", cryptoService.decrypt("legacy-key"));
    }

    @Test
    void encryptKeepsBlankValuesBlank() {
        assertEquals("", cryptoService.encrypt(""));
        assertEquals("   ", cryptoService.encrypt("   "));
    }
}
