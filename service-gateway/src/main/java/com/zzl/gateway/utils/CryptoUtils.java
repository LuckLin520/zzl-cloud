package com.zzl.gateway.utils;

import lombok.SneakyThrows;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.interfaces.RSAKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.regex.Pattern;

public class CryptoUtils {

    /**
     * todo:    PKCS#1 v1.5 应该升级为 OAEP(SHA-256)
     */

    private static final String ECB_MODE = "AES/ECB/PKCS5Padding";
    private static final String CBC_MODE = "AES/CBC/PKCS5Padding";
    private static final int RSA_KEY_SIZE = 2048;

    private static final int IV_LENGTH = 16;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final PrivateKey PRIVATE_KEY;
    private static final int RSA_CIPHER_LENGTH;

    static {
        PRIVATE_KEY = initPrivateKey();
        assert PRIVATE_KEY != null;
        RSA_CIPHER_LENGTH = ((RSAKey) PRIVATE_KEY).getModulus().bitLength() / 8;
    }

    private static PublicKey initPublicKey(String encoded) {
        try {
            byte[] keyBytes = Base64.getDecoder().decode(encoded.replaceAll("\\s+", ""));
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(keyBytes);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return keyFactory.generatePublic(keySpec);
        } catch (Exception e) {
            throw new IllegalStateException("加载 RSA 公钥失败", e);
        }
    }

    /**
     * 从环境变量 CRYPTO_PRIVATE_KEY（或 -Dcrypto.private-key）读取 RSA 私钥。
     * 不把私钥提交到仓库；本地调试可通过 .env 或 IDE 环境变量注入。
     */
    private static PrivateKey initPrivateKey() {
        String keystore = System.getenv("CRYPTO_PRIVATE_KEY");
        if (keystore == null || keystore.isBlank()) {
            keystore = System.getProperty("crypto.private-key");
        }
        if (keystore == null || keystore.isBlank()) {
            throw new IllegalStateException(
                    "未配置网关 RSA 私钥：请设置环境变量 CRYPTO_PRIVATE_KEY（或 -Dcrypto.private-key）");
        }
        try {
            byte[] keyBytes = Base64.getDecoder().decode(keystore.replaceAll("\\s+", ""));
            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(keyBytes);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return keyFactory.generatePrivate(keySpec);
        } catch (Exception e) {
            throw new IllegalStateException("加载 RSA 私钥失败", e);
        }
    }

    @SneakyThrows
    public static SecretKey getSecretKey(String ciphertext) {
        byte[] payload = Base64.getDecoder().decode(normalize(ciphertext));
        byte[] key = Arrays.copyOfRange(payload, IV_LENGTH, IV_LENGTH + RSA_CIPHER_LENGTH);
        Cipher cipher = Cipher.getInstance("RSA");
        cipher.init(Cipher.DECRYPT_MODE, PRIVATE_KEY);
        return new SecretKeySpec(cipher.doFinal(key), "AES");
    }

    @SneakyThrows
    public static String decrypt(String ciphertext, SecretKey secretKey) {
        return decryptCBC(ciphertext, secretKey, true);
    }
    @SneakyThrows
    public static String encrypt(String plaintext, SecretKey secretKey) {
        return encryptCBC(plaintext, secretKey);
    }

    public static String encryptRSA(String data, PublicKey publicKey) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA");
        cipher.init(Cipher.ENCRYPT_MODE, publicKey);
        byte[] encryptedBytes = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encryptedBytes);
    }
    public static String decryptRSA(String encryptedData, PrivateKey privateKey) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA");
        cipher.init(Cipher.DECRYPT_MODE, privateKey);
        byte[] decryptedBytes = cipher.doFinal(Base64.getDecoder().decode(normalize(encryptedData)));
        return new String(decryptedBytes, StandardCharsets.UTF_8);
    }

    /**
     * AES-CBC 加密
     */
    public static String encryptCBC(String data, SecretKey secretKey) {
        try {
            byte[] ivBytes = new byte[IV_LENGTH];
            SECURE_RANDOM.nextBytes(ivBytes);

            Cipher cipher = Cipher.getInstance(CBC_MODE);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new IvParameterSpec(ivBytes));
            byte[] encrypted = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));

            byte[] payload = new byte[IV_LENGTH + encrypted.length];
            System.arraycopy(ivBytes, 0, payload, 0, IV_LENGTH);
            System.arraycopy(encrypted, 0, payload, IV_LENGTH, encrypted.length);
            return Base64.getEncoder().encodeToString(payload);
        } catch (Exception e) {
            throw new IllegalArgumentException("加密失败", e);
        }
    }
    /**
     * AES-CBC 解密
     */
    public static String decryptCBC(String ciphertext, SecretKey secretKey, boolean hasKey) throws Exception {
        try {
            byte[] payload = Base64.getDecoder().decode(normalize(ciphertext));
            int offset = hasKey ? IV_LENGTH + RSA_CIPHER_LENGTH : IV_LENGTH;
            int inputLength = hasKey ? payload.length - offset : payload.length - IV_LENGTH;
            if (payload.length <= offset) {
                throw new IllegalArgumentException("密文长度非法: " + payload.length);
            }
            byte[] ivBytes = Arrays.copyOf(payload, IV_LENGTH);
            Cipher cipher = Cipher.getInstance(CBC_MODE);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new IvParameterSpec(ivBytes));

            byte[] decryptedBytes = cipher.doFinal(payload, offset, inputLength);
            return new String(decryptedBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalArgumentException("解密失败", e);
        }
    }

    /**
     * 规范化 base64 文本：去掉空白字符，以及部分客户端会包裹在密文外层的引号。
     */
    private static String normalize(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        text = Pattern.compile("\\s+|\"|'").matcher(text).replaceAll("");
        return text;
    }

    @SneakyThrows
    public static String generateKeyStr() {
        KeyGenerator keyGenerator = KeyGenerator.getInstance("AES");
        keyGenerator.init(128, new SecureRandom());
        byte[] keyBytes = keyGenerator.generateKey().getEncoded();
        return Base64.getEncoder().encodeToString(keyBytes);
    }
    public static String generateIvStr() {
        SecureRandom random = new SecureRandom();
        byte[] ivBytes = new byte[16];
        random.nextBytes(ivBytes);
        return Base64.getEncoder().encodeToString(ivBytes);
    }

    @SneakyThrows
    public static void generateKeyPair() {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(RSA_KEY_SIZE, new SecureRandom());
        KeyPair keyPair = keyPairGenerator.generateKeyPair();
        PublicKey publicKey = keyPair.getPublic();
        PrivateKey privateKey = keyPair.getPrivate();
        System.out.println("publicKey: " + Base64.getEncoder().encodeToString(publicKey.getEncoded()));
        System.out.println("privateKey: " + Base64.getEncoder().encodeToString(privateKey.getEncoded()));
    }

    @SneakyThrows
    public static Map<String, String> decryptReqAndRes(String reqCT, String resCT) {
        SecretKey secretKey = getSecretKey(reqCT);
        return Map.of("reqPT", decrypt(reqCT, secretKey), "resPT", decryptCBC(resCT, secretKey, false));
    }

    public static void main(String[] args) throws Exception {
        String reqCT = "NpDxgcvQz3jj671rhPQ+vVgA258M5P7ZIq6dqZ6U0VeNkvVxf15552eXRhZvp1xKbIl9P/gJtgidWhHKwU6WZoKtDQbdhUtuVmiO8n5UEkyJfyDrssEOvzd2qhQBXc8Tob3S0KO2oTuclsE44YYeCKwqP4diOfYoicF6yo/BQg+mlfmq4so2yr8WPiQh1nEz2bS9srpmKLyGhl9X6hkdvQWIyYycG7s/7xp0kCUfZ7jx2QBaYCM9qikQxsfSvkQzCGdh2sTC6L27s87wUCSCM5QhdPj5UEZY54uXeosjrfdxruDrj60efky7oGek/fUlBFn4Nt83lK0jz11I2wbzthfebI5jeDGj+FtDxFeYBZMqZ4G3OVDAOmQvW0YouM0H";
        String resCT = "D+s9U9LUk5iaas6Yw22nTtiabmkXsn1lBAEeaAA+LUvR/1 Hl9+l5GWI8NEzsZajrZaPyqdJc9ITGl6BAkn/GsYGN3OB5R+EI8irInecxq1Gk1D6h8OTLC/jmNOtyq7SSt79ivEuWwJb4qMqbZL5Z4mB840X83u7k7DNH82g0k5m2pxY4JBglCCCpMib+9 yhs2ttZMkUq3gGbCBI3CAywx9ap1dkYqwrfsnPc/Jiz7aONIBO9Bd+Lz5C+oQbnXOcJApm4lJbYKp3i+p5d9wcgvDZSuCRAh3wt9HkF0ZQ9lMpthguT+dhrpOtt48HZnDVs";
        Map<String, String> result = decryptReqAndRes(reqCT, resCT);
        System.out.println(result.get("reqPT"));
        System.out.println("------------------------");
        System.out.println(result.get("resPT"));

    }

}

