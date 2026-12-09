package app.roamhome.security;

import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;

/**
 * Pure Java RFC 6238 TOTP service (6 digits, 30-second step, HMAC-SHA1)
 * for stronger authentication on privileged accounts and sensitive actions.
 */
@Service
public class TotpService {

    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int TIME_STEP_SECONDS = 30;
    private static final int CODE_DIGITS = 6;
    private final SecureRandom secureRandom = new SecureRandom();

    public String generateBase32Secret() {
        byte[] bytes = new byte[20];
        secureRandom.nextBytes(bytes);
        return encodeBase32(bytes);
    }

    public String buildOtpAuthUri(String email, String base32Secret) {
        String issuer = URLEncoder.encode("RoamHome", StandardCharsets.UTF_8);
        String account = URLEncoder.encode(email, StandardCharsets.UTF_8);
        return "otpauth://totp/" + issuer + ":" + account
                + "?secret=" + base32Secret + "&issuer=" + issuer + "&digits=6&period=30";
    }

    public String generateCurrentCode(String base32Secret) {
        return generateCodeForCounter(base32Secret, Instant.now().getEpochSecond() / TIME_STEP_SECONDS);
    }

    public boolean verifyCode(String base32Secret, String submittedCode) {
        if (submittedCode == null || !submittedCode.trim().matches("\\d{6}")) {
            return false;
        }
        long currentWindow = Instant.now().getEpochSecond() / TIME_STEP_SECONDS;
        String clean = submittedCode.trim();
        for (long offset = -1; offset <= 1; offset++) {
            if (clean.equals(generateCodeForCounter(base32Secret, currentWindow + offset))) {
                return true;
            }
        }
        return false;
    }

    private String generateCodeForCounter(String base32Secret, long counter) {
        try {
            byte[] key = decodeBase32(base32Secret);
            byte[] data = ByteBuffer.allocate(8).putLong(counter).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);

            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);
            int otp = binary % (int) Math.pow(10, CODE_DIGITS);
            return String.format("%06d", otp);
        } catch (Exception e) {
            throw new IllegalStateException("TOTP generation failed", e);
        }
    }

    private String encodeBase32(byte[] data) {
        StringBuilder out = new StringBuilder();
        int buffer = 0;
        int bitsLeft = 0;
        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                bitsLeft -= 5;
                out.append(BASE32_ALPHABET.charAt((buffer >> bitsLeft) & 0x1F));
            }
        }
        if (bitsLeft > 0) {
            out.append(BASE32_ALPHABET.charAt((buffer << (5 - bitsLeft)) & 0x1F));
        }
        return out.toString();
    }

    private byte[] decodeBase32(String input) {
        String clean = input.trim().toUpperCase().replace("=", "");
        int buffer = 0;
        int bitsLeft = 0;
        byte[] result = new byte[clean.length() * 5 / 8];
        int index = 0;
        for (char c : clean.toCharArray()) {
            int val = BASE32_ALPHABET.indexOf(c);
            if (val < 0) continue;
            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                bitsLeft -= 8;
                result[index++] = (byte) ((buffer >> bitsLeft) & 0xFF);
            }
        }
        return result;
    }
}
