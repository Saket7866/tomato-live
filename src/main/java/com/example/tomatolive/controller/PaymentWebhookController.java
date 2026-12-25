
package com.example.tomatolive.controller;

import com.example.tomatolive.dto.PaymentWebhookRequest;
import com.example.tomatolive.dto.PaymentWebhookResponse;
import com.example.tomatolive.security.WebhookSignatureVerifier;
import com.example.tomatolive.service.PaymentWebhookService;
import com.example.tomatolive.exception.ApiException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/payments")
public class PaymentWebhookController {

    private final WebhookSignatureVerifier signatureVerifier;
    private final PaymentWebhookService paymentWebhookService;
    private final ObjectMapper objectMapper;

    public PaymentWebhookController(
            WebhookSignatureVerifier signatureVerifier,
            PaymentWebhookService paymentWebhookService,
            ObjectMapper objectMapper
    ) {
        this.signatureVerifier = signatureVerifier;
        this.paymentWebhookService = paymentWebhookService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/webhook")
    public ResponseEntity<PaymentWebhookResponse> handleWebhook(
            @RequestHeader(value = "X-Signature", required = false)
            String signature,

            @RequestBody byte[] rawBody
    ) throws Exception {

        var result = signatureVerifier.verify(signature, rawBody);

        if (result == WebhookSignatureVerifier.VerificationResult.INVALID_SIGNATURE) {
            throw ApiException.unauthorized(
                    "INVALID_SIGNATURE",
                    "Webhook signature is invalid"
            );
        }

        if (result == WebhookSignatureVerifier.VerificationResult.STALE_TIMESTAMP) {
            throw ApiException.unauthorized(
                    "STALE_TIMESTAMP",
                    "Webhook timestamp is outside the allowed 5-minute window"
            );
        }

        PaymentWebhookRequest request =
                objectMapper.readValue(rawBody, PaymentWebhookRequest.class);

        String status = paymentWebhookService.process(request);

        return ResponseEntity.ok(new PaymentWebhookResponse(status));
    }
}
