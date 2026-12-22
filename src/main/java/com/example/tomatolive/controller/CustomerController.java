package com.example.tomatolive.controller;

import com.example.tomatolive.dto.CustomerRequest;
import com.example.tomatolive.dto.CustomerResponse;
import com.example.tomatolive.entity.Customer;
import com.example.tomatolive.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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

       @PostMapping
       public ResponseEntity<CustomerResponse> registerCustomer(
            @Valid @RequestBody CustomerRequest request) {

        CustomerResponse response =
                customerService.registerCustomer(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    }

