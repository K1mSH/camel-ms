package com.gims.camel.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES-256-GCM 기반 암호화 유틸리티
 */
@Slf4j
@Component
public class EncryptionUtil {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;

    @Value("${encryption.secret-key:Camel-Sync-Manager-Secret-Key32}")
    private String secretKeyString;

    private SecretKeySpec secretKey;

    @PostConstruct
    public void init() {
        // 키가 32바이트(256비트)가 되도록 조정
        byte[] keyBytes = new byte[32];
        byte[] providedKey = secretKeyString.getBytes(StandardCharsets.UTF_8);
        System.arraycopy(providedKey, 0, keyBytes, 0, Math.min(providedKey.length, 32));
        this.secretKey = new SecretKeySpec(keyBytes, "AES");
        log.info("암호화 키 초기화 완료");
    }

    /**
     * 평문을 암호화하여 Base64 인코딩된 문자열로 반환
     */
    public String encrypt(String plainText) {
        if (plainText == null || plainText.isEmpty()) {
            return plainText;
        }

        try {
            // 랜덤 IV 생성
            byte[] iv = new byte[GCM_IV_LENGTH];
            SecureRandom random = new SecureRandom();
            random.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameterSpec);

            byte[] encryptedBytes = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            // IV + 암호문을 합쳐서 Base64 인코딩
            byte[] combined = new byte[iv.length + encryptedBytes.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(encryptedBytes, 0, combined, iv.length, encryptedBytes.length);

            return Base64.getEncoder().encodeToString(combined);

        } catch (Exception e) {
            log.error("암호화 실패", e);
            throw new RuntimeException("암호화 실패: " + e.getMessage(), e);
        }
    }

    /**
     * Base64 인코딩된 암호문을 복호화하여 평문으로 반환
     */
    public String decrypt(String encryptedText) {
        if (encryptedText == null || encryptedText.isEmpty()) {
            return encryptedText;
        }

        try {
            byte[] combined = Base64.getDecoder().decode(encryptedText);

            // IV 추출
            byte[] iv = new byte[GCM_IV_LENGTH];
            System.arraycopy(combined, 0, iv, 0, iv.length);

            // 암호문 추출
            byte[] encryptedBytes = new byte[combined.length - iv.length];
            System.arraycopy(combined, iv.length, encryptedBytes, 0, encryptedBytes.length);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec);

            byte[] decryptedBytes = cipher.doFinal(encryptedBytes);
            return new String(decryptedBytes, StandardCharsets.UTF_8);

        } catch (Exception e) {
            log.error("복호화 실패", e);
            throw new RuntimeException("복호화 실패: " + e.getMessage(), e);
        }
    }

    /**
     * 암호화된 텍스트인지 확인 (Base64 형식 + 특정 길이 이상)
     */
    public boolean isEncrypted(String text) {
        if (text == null || text.length() < 20) {
            return false;
        }
        try {
            byte[] decoded = Base64.getDecoder().decode(text);
            // IV(12) + 최소 암호문 + 태그(16) = 최소 28바이트
            return decoded.length >= 28;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
