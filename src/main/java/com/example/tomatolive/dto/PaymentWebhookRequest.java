
package com.example.tomatolive.dto;



import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record PaymentWebhookRequest(

        String id,

        String type,

        Data data

) {

    public record Data(

            @JsonProperty("order_id")
            String orderId,

            BigDecimal amount

    ) {

    }
}

