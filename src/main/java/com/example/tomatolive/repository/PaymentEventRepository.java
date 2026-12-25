
package com.example.tomatolive.repository;

import com.example.tomatolive.entity.PaymentEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentEventRepository
        extends JpaRepository<PaymentEvent, String> {
}
