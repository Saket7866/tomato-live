package com.example.tomatolive.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class WebhookSignatureVerifierTest {

    private WebhookSignatureVerifier verifier;

    private final String secret = "whsec_aiopen_r2_test";

    @BeforeEach
    void setUp() {
        verifier = new WebhookSignatureVerifier();

        ReflectionTestUtils.setField(
                verifier, "webhookSecret", secret
        );
    }

    @Test
    void validSignatureShouldBeAccepted() {
        byte[] body = "{\"id\":\"evt_1\"}".getBytes(StandardCharsets.UTF_8);
        long timestamp = Instant.now().getEpochSecond();

        String signature = generateSignature(timestamp, body);

        assertEquals(
                WebhookSignatureVerifier.VerificationResult.VALID,
                verifier.verify(signature, body)
        );
    }

    @Test
    void forgedSignatureShouldBeRejected() {
        byte[] body = "{\"id\":\"evt_1\"}".getBytes(StandardCharsets.UTF_8);
        long timestamp = Instant.now().getEpochSecond();

        String signature = "t=" + timestamp + ",v1=" + "0".repeat(64);

        assertEquals(
                WebhookSignatureVerifier.VerificationResult.INVALID_SIGNATURE,
                verifier.verify(signature, body)
        );
    }

    @Test
    void oldTimestampShouldBeRejected() {
        byte[] body = "{\"id\":\"evt_1\"}".getBytes(StandardCharsets.UTF_8);
        long timestamp = Instant.now().minusSeconds(600).getEpochSecond();

        String signature = generateSignature(timestamp, body);

        assertEquals(
                WebhookSignatureVerifier.VerificationResult.STALE_TIMESTAMP,
                verifier.verify(signature, body)
        );
    }

    private String generateSignature(long timestamp, byte[] body) {
        try {
            byte[] prefix = (timestamp + ".")
                    .getBytes(StandardCharsets.UTF_8);

            byte[] payload = new byte[prefix.length + body.length];

            System.arraycopy(prefix, 0, payload, 0, prefix.length);
            System.arraycopy(body, 0, payload, prefix.length, body.length);

            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            ));

            return "t=" + timestamp + ",v1="
                    + HexFormat.of().formatHex(mac.doFinal(payload));

        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
