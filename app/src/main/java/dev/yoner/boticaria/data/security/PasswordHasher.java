package dev.yoner.boticaria.data.security;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Genera y verifica hashes PBKDF2-HMAC-SHA256 (RFC 8018) sobre javax.crypto.Mac. */
public final class PasswordHasher {
    public static final int DEFAULT_ITERATIONS = 120_000;

    private static final String ALGORITHM = "HmacSHA256";
    private static final String PREFIX = "pbkdf2-sha256";
    private static final int SALT_BYTES = 16;
    private static final int HASH_BYTES = 32;
    private static final int HMAC_BLOCK_BYTES = 64;
    private static final char[] HEX_DIGITS = "0123456789abcdef".toCharArray();

    private final int iterations;
    private final SecureRandom secureRandom;

    public PasswordHasher() {
        this(DEFAULT_ITERATIONS);
    }

    public PasswordHasher(int iterations) {
        if (iterations <= 0) {
            throw new IllegalArgumentException("Las iteraciones deben ser mayores a cero.");
        }
        this.iterations = iterations;
        this.secureRandom = new SecureRandom();
    }

    /** "pbkdf2-sha256$<iteraciones>$<sal: 16 bytes en hex>$<hash: 32 bytes en hex>", sal de SecureRandom. */
    public String hash(String password) {
        if (password == null) {
            throw new IllegalArgumentException("La contraseña no puede ser nula.");
        }
        byte[] salt = new byte[SALT_BYTES];
        secureRandom.nextBytes(salt);
        byte[] passwordBytes = password.getBytes(StandardCharsets.UTF_8);
        byte[] derived = pbkdf2(passwordBytes, salt, iterations, HASH_BYTES);
        return PREFIX + "$" + iterations + "$" + toHex(salt) + "$" + toHex(derived);
    }

    /** Usa las iteraciones guardadas en el texto. false si el formato no es válido.
     *  Compara con MessageDigest.isEqual. */
    public boolean verify(String password, String stored) {
        if (password == null || stored == null || stored.isEmpty()) {
            return false;
        }
        String[] parts = stored.split("\\$", -1);
        if (parts.length != 4 || !PREFIX.equals(parts[0])) {
            return false;
        }
        int storedIterations = parsePositiveInt(parts[1]);
        if (storedIterations <= 0) {
            return false;
        }
        byte[] salt = fromHex(parts[2]);
        if (salt == null || salt.length != SALT_BYTES) {
            return false;
        }
        byte[] expectedHash = fromHex(parts[3]);
        if (expectedHash == null || expectedHash.length != HASH_BYTES) {
            return false;
        }
        byte[] actualHash = pbkdf2(
                password.getBytes(StandardCharsets.UTF_8),
                salt,
                storedIterations,
                HASH_BYTES
        );
        return MessageDigest.isEqual(expectedHash, actualHash);
    }

    /** PBKDF2-HMAC-SHA256 (RFC 8018) sobre javax.crypto.Mac "HmacSHA256"; la contraseña en UTF-8. */
    static byte[] pbkdf2(byte[] password, byte[] salt, int iterations, int keyLengthBytes) {
        if (password == null || salt == null) {
            throw new IllegalArgumentException("La contraseña y la sal no pueden ser nulas.");
        }
        if (iterations <= 0 || keyLengthBytes <= 0) {
            throw new IllegalArgumentException("Iteraciones y longitud deben ser positivas.");
        }
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            // SecretKeySpec rechaza claves vacías; en HMAC una clave vacía equivale a un bloque de ceros.
            byte[] keyBytes = password.length == 0 ? new byte[HMAC_BLOCK_BYTES] : password;
            mac.init(new SecretKeySpec(keyBytes, ALGORITHM));

            int hashLength = mac.getMacLength();
            int blocks = (keyLengthBytes + hashLength - 1) / hashLength;
            byte[] derivedKey = new byte[keyLengthBytes];
            byte[] blockIndex = new byte[4];
            byte[] u = new byte[hashLength];
            byte[] t = new byte[hashLength];

            int offset = 0;
            for (int block = 1; block <= blocks; block++) {
                blockIndex[0] = (byte) (block >>> 24);
                blockIndex[1] = (byte) (block >>> 16);
                blockIndex[2] = (byte) (block >>> 8);
                blockIndex[3] = (byte) block;

                mac.reset();
                mac.update(salt);
                byte[] first = mac.doFinal(blockIndex);
                System.arraycopy(first, 0, u, 0, hashLength);
                System.arraycopy(first, 0, t, 0, hashLength);

                for (int round = 2; round <= iterations; round++) {
                    mac.reset();
                    u = mac.doFinal(u);
                    for (int k = 0; k < hashLength; k++) {
                        t[k] ^= u[k];
                    }
                }

                int toCopy = Math.min(hashLength, keyLengthBytes - offset);
                System.arraycopy(t, 0, derivedKey, offset, toCopy);
                offset += toCopy;
            }
            return derivedKey;
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("HmacSHA256 no disponible", e);
        }
    }

    static String toHex(byte[] bytes) {
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int value = bytes[i] & 0xFF;
            out[i * 2] = HEX_DIGITS[value >>> 4];
            out[i * 2 + 1] = HEX_DIGITS[value & 0x0F];
        }
        return new String(out);
    }

    static byte[] fromHex(String hex) {
        if (hex == null || hex.isEmpty() || (hex.length() & 1) != 0) {
            return null;
        }
        int length = hex.length();
        byte[] out = new byte[length / 2];
        for (int i = 0; i < length; i += 2) {
            int high = Character.digit(hex.charAt(i), 16);
            int low = Character.digit(hex.charAt(i + 1), 16);
            if (high < 0 || low < 0) {
                return null;
            }
            out[i / 2] = (byte) ((high << 4) | low);
        }
        return out;
    }

    private static int parsePositiveInt(String text) {
        if (text == null || text.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < '0' || c > '9') {
                return -1;
            }
        }
        try {
            int value = Integer.parseInt(text);
            return value > 0 ? value : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
