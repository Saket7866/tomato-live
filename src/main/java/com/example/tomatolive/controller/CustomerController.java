package com.example.tomatolive.controller;

import com.example.tomatolive.entity.Customer;
import com.example.tomatolive.service.CustomerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;


@RestController
@RequestMapping("/api/customers")
public class CustomerController {
    
        private final CustomerService customerService;

        public CustomerController(CustomerService customerService) {
            this.customerService = customerService;
        }

        @GetMapping
        public List<Customer> getAllCustomers() {
            return customerService.getAllCustomers();
        }

        @GetMapping("/{id}")
        public Customer getCustomerById(@PathVariable Long id) {
            return customerService.getCustomerById(id);
        }
    }

