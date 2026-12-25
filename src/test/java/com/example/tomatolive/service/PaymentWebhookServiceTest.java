package com.example.tomatolive.service;

import com.example.tomatolive.dto.PaymentWebhookRequest;
import com.example.tomatolive.entity.PaymentEvent;
import com.example.tomatolive.repository.PaymentEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class PaymentWebhookServiceTest {

    private PaymentEventRepository paymentEventRepository;
    private OrderService orderService;
    private PaymentWebhookService paymentWebhookService;

    @BeforeEach
    void setUp() {
        paymentEventRepository = mock(PaymentEventRepository.class);
        orderService = mock(OrderService.class);

        PlatformTransactionManager transactionManager =
                mock(PlatformTransactionManager.class);

        when(transactionManager.getTransaction(any()))
                .thenReturn(mock(TransactionStatus.class));

        paymentWebhookService = new PaymentWebhookService(
                paymentEventRepository,
                orderService,
                transactionManager
        );
    }

    @Test
    void successfulPaymentShouldBeProcessed() {
        String orderId = "11111111-1111-1111-1111-111111111111";

        PaymentWebhookRequest request = new PaymentWebhookRequest(
                "evt_123",
                "payment.succeeded",
                new PaymentWebhookRequest.Data(
                        orderId,
                        new BigDecimal("100.00")
                )
        );

        when(paymentEventRepository.saveAndFlush(any(PaymentEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        String result = paymentWebhookService.process(request);

        assertEquals("processed", result);

        verify(orderService).processSuccessfulPayment(
                java.util.UUID.fromString(orderId),
                new BigDecimal("100.00")
        );
    }

    @Test
    void unsupportedEventShouldBeIgnored() {
        PaymentWebhookRequest request = new PaymentWebhookRequest(
                "evt_456",
                "payment.failed",
                null
        );

        when(paymentEventRepository.saveAndFlush(any(PaymentEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        String result = paymentWebhookService.process(request);

        assertEquals("ignored", result);
        verifyNoInteractions(orderService);
    }
    @Test
    void amountMismatchShouldPropagateException() {
        PaymentWebhookRequest request = new PaymentWebhookRequest(
                "evt_789",
                "payment.succeeded",
                new PaymentWebhookRequest.Data(
                        "11111111-1111-1111-1111-111111111111",
                        new BigDecimal("200.00")
                )
        );

        when(paymentEventRepository.saveAndFlush(any(PaymentEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        doThrow(com.example.tomatolive.exception.ApiException.unprocessable(
                "AMOUNT_MISMATCH",
                "Payment amount does not match order total"
        )).when(orderService).processSuccessfulPayment(
                any(),
                any(BigDecimal.class)
        );

        assertThrows(
                com.example.tomatolive.exception.ApiException.class,
                () -> paymentWebhookService.process(request)
        );
    }
}