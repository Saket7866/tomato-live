
package com.example.tomatolive.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

@Component
public class WebhookSignatureVerifier {

    @Value("${WEBHOOK_SECRET:whsec_aiopen_r2_test}")
    private String webhookSecret;

    public VerificationResult verify(String signatureHeader, byte[] rawBody) {

        if (signatureHeader == null || rawBody == null) {
            return VerificationResult.INVALID_SIGNATURE;
        }

        try {
            String timestamp = null;
            String receivedSignature = null;

            for (String part : signatureHeader.split(",")) {
                String[] pair = part.trim().split("=", 2);

                if (pair.length != 2) {
                    return VerificationResult.INVALID_SIGNATURE;
                }

                if (pair[0].equals("t")) {
                    timestamp = pair[1];
                } else if (pair[0].equals("v1")) {
                    receivedSignature = pair[1];
                }
            }

            if (timestamp == null || receivedSignature == null) {
                return VerificationResult.INVALID_SIGNATURE;
            }

            long timestampSeconds = Long.parseLong(timestamp);

            long now = Instant.now().getEpochSecond();

            if (timestampSeconds < now - 300 ||
                    timestampSeconds > now + 300) {
                return VerificationResult.STALE_TIMESTAMP;
            }

            if (!receivedSignature.matches("[0-9a-f]{64}")) {
                return VerificationResult.INVALID_SIGNATURE;
            }

            byte[] prefix = (timestamp + ".")
                    .getBytes(StandardCharsets.UTF_8);

            byte[] payload = new byte[prefix.length + rawBody.length];

            System.arraycopy(prefix, 0, payload, 0, prefix.length);
            System.arraycopy(rawBody, 0, payload, prefix.length, rawBody.length);

            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec key = new SecretKeySpec(
                    webhookSecret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(key);

            byte[] expectedSignature = mac.doFinal(payload);

            byte[] actualSignature = HexFormat.of()
                    .parseHex(receivedSignature);

            return MessageDigest.isEqual(
                    expectedSignature,
                    actualSignature
            ) ? VerificationResult.VALID
                    : VerificationResult.INVALID_SIGNATURE;

        } catch (Exception ex) {
            return VerificationResult.INVALID_SIGNATURE;
        }
    }

    public enum VerificationResult {
        VALID,
        INVALID_SIGNATURE,
        STALE_TIMESTAMP
    }
}

