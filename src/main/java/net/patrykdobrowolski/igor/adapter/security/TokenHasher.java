package net.patrykdobrowolski.igor.adapter.security;

import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;

@Component
public class TokenHasher {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int DEFAULT_PREFIX_LENGTH = 12;

    private final byte[] pepperBytes;

    public TokenHasher(TokenSecurityProperties properties) {
        this.pepperBytes = properties.pepper().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Zwraca skrót HMAC-SHA256 w formacie hex (64 znaki).
     */
    public String hash(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("Raw token must not be null or blank");
        }
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec keySpec = new SecretKeySpec(pepperBytes, HMAC_ALGORITHM);
            mac.init(keySpec);
            byte[] hmac = mac.doFinal(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hmac);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256 token hash", e);
        }
    }

    /**
     * Porównuje skrót surowego tokena ze skrótem zapisanym w bazie w czasie stałym.
     */
    public boolean matches(String rawToken, String expectedHashHex) {
        if (rawToken == null || rawToken.isBlank() || expectedHashHex == null || expectedHashHex.isBlank()) {
            return false;
        }
        String actualHashHex = hash(rawToken);
        byte[] actualBytes = actualHashHex.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII);
        byte[] expectedBytes = expectedHashHex.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(actualBytes, expectedBytes);
    }

    /**
     * Wyciąga jawny prefiks tokena do kolumny token_prefix (np. pod logi i identyfikację).
     */
    public String extractPrefix(String rawToken) {
        return extractPrefix(rawToken, DEFAULT_PREFIX_LENGTH);
    }

    public String extractPrefix(String rawToken, int length) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("Raw token must not be null or blank");
        }
        int safeLength = Math.clamp(length, 1, rawToken.length());
        return rawToken.substring(0, safeLength);
    }
}
