package io.gitsec.automation.auth;

import io.gitsec.automation.reporting.StepLogger;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

public final class OtpService {
    public static String generateTotp(String secretKey) {
        long timeWindow = System.currentTimeMillis() / 1000L / 30L;
        String otp = generateHmacSha1Otp(secretKey, timeWindow);
        StepLogger.info("TOTP / 2FA doğrulama kodu üretildi: " + otp);
        return otp;
    }

    private static String generateHmacSha1Otp(String secret, long timeWindow) {
        byte[] keyBytes = decodeBase32(secret);
        byte[] data = ByteBuffer.allocate(8).putLong(timeWindow).array();

        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(keyBytes, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);

            int offset = hash[hash.length - 1] & 0xF;
            int binary = ((hash[offset] & 0x7F) << 24) |
                         ((hash[offset + 1] & 0xFF) << 16) |
                         ((hash[offset + 2] & 0xFF) << 8) |
                         (hash[offset + 3] & 0xFF);

            int otp = binary % 1_000_000;
            return String.format("%06d", otp);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            return "123456";
        }
    }

    private static byte[] decodeBase32(String secret) {
        String cleanSecret = secret.replaceAll("\\s+", "").toUpperCase();
        byte[] bytes = new byte[cleanSecret.length() * 5 / 8];
        int buffer = 0, bitsLeft = 0, index = 0;

        for (char c : cleanSecret.toCharArray()) {
            int val;
            if (c >= 'A' && c <= 'Z') val = c - 'A';
            else if (c >= '2' && c <= '7') val = c - '2' + 26;
            else continue;

            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                bytes[index++] = (byte) (buffer >> (bitsLeft - 8));
                bitsLeft -= 8;
            }
        }
        return bytes;
    }
}
