
package com.example.tomatolive.service;

import com.example.tomatolive.dto.PaymentWebhookRequest;
import com.example.tomatolive.entity.PaymentEvent;
import com.example.tomatolive.repository.PaymentEventRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

@Service
public class PaymentWebhookService {

    private final PaymentEventRepository paymentEventRepository;
    private final OrderService orderService;
    private final TransactionTemplate transactionTemplate;

    public PaymentWebhookService(
            PaymentEventRepository paymentEventRepository,
            OrderService orderService,
            PlatformTransactionManager transactionManager
    ) {
        this.paymentEventRepository = paymentEventRepository;
        this.orderService = orderService;
        this.transactionTemplate =
                new TransactionTemplate(transactionManager);
    }

    public String process(PaymentWebhookRequest request) {

        try {
            return transactionTemplate.execute(status -> {

                PaymentEvent event = new PaymentEvent(
                        request.id(),
                        request.type()
                );

                paymentEventRepository.saveAndFlush(event);

                if ("payment.succeeded".equals(request.type())) {

                    UUID orderId = UUID.fromString(
                            request.data().orderId()
                    );

                    orderService.processSuccessfulPayment(
                            orderId,
                            request.data().amount()
                    );

                    return "processed";
                }

                return "ignored";
            });

        } catch (DataIntegrityViolationException ex) {

            if (paymentEventRepository.existsById(request.id())) {
                return "duplicate";
            }

            throw ex;
        }
    }
}
