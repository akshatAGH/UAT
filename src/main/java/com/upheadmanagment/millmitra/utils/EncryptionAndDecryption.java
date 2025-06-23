package com.upheadmanagment.millmitra.utils;

import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * This class provides methods for encrypting and decrypting data using AES encryption.
 * It uses a secret key and an initialization vector (IV) for the encryption and decryption process.
 */
@Slf4j
@Component
public class EncryptionAndDecryption {
    private final UserAuthProvider userAuthProvider;
    @Value("${app.cipher.key}")
    private String secretKey;

    @Value("${app.cipher.initVector}")
    private String initVector;

    public EncryptionAndDecryption(UserAuthProvider userAuthProvider) {
        this.userAuthProvider = userAuthProvider;
    }

    /**
     * Encrypts the given data using AES encryption.
     *
     * @param data The data to be encrypted.
     * @return The encrypted data as a hexadecimal string.
     */
    public String encrypt(String data) {
        try {
//            IvParameterSpec iv = new IvParameterSpec(initVector.getBytes(StandardCharsets.UTF_8));
            IvParameterSpec iv = new IvParameterSpec(hexToBytes(initVector));
            SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "AES");

            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, iv);

            return bytesToHex(cipher.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            log.error("ERROR in encryption process", e);
            return "";
        }
    }

    /**
     * Decrypts the given encrypted data using AES decryption.
     *
     * @param message The encrypted data as a hexadecimal string.
     * @return The decrypted data as a string.
     */
    public String decrypt(String message) throws AppException, InvalidArgumentException {
        byte[] encrypted = hexToBytes(message);
//        IvParameterSpec iv = new IvParameterSpec(initVector.getBytes(StandardCharsets.UTF_8));
        IvParameterSpec iv = new IvParameterSpec(hexToBytes(initVector));
        SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "AES");
        try {
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, keySpec, iv);
            byte[] original = cipher.doFinal(encrypted);

            return new String(original, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("ERROR in decryption process. User {} ", userAuthProvider.getUser().getUsername(), e);
            return "";
        }
    }

    /**
     * Converts a byte array to a hexadecimal string.
     *
     * @param bytes The byte array to be converted.
     * @return The hexadecimal string representation of the byte array.
     */
    private String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }

    /**
     * Converts a hexadecimal string to a byte array.
     *
     * @param hexString The hexadecimal string to be converted.
     * @return The byte array representation of the hexadecimal string.
     */
    private byte[] hexToBytes(String hexString) {
        int length = hexString.length();
        if (length % 2 != 0) {
            throw new IllegalArgumentException("Hex string must have an even number of characters");
        }

        byte[] bytes = new byte[length / 2];

        for (int i = 0; i < length; i += 2) {
            if (i + 1 < length) { // Ensure there are at least two characters left
                bytes[i / 2] = (byte) ((Character.digit(hexString.charAt(i), 16) << 4) + Character.digit(hexString.charAt(i + 1), 16));
            } else {
                throw new IllegalArgumentException("Invalid hex string");
            }
        }
        return bytes;
    }
}
