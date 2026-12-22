package com.example.tomatolive.repository;

import com.example.tomatolive.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {
}
