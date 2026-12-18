package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.stockflow.dto.CustomerRequestDTO;
import com.stockflow.dto.CustomerResponseDTO;
import com.stockflow.entity.Customer;
import com.stockflow.exception.BusinessRuleViolationException;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.CustomerRepository;
import com.stockflow.repository.OrderRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private OrderRepository orderRepository;

    private CustomerService customerService;

    @BeforeEach
    void setUp() {
        customerService = new CustomerService(customerRepository, orderRepository);
    }

    @Test
    void createsCustomerAndAllowsMissingEmail() {
        CustomerRequestDTO request = request(null);
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> {
            Customer customer = invocation.getArgument(0);
            customer.setCustomerId(5L);
            customer.setCreatedAt(LocalDateTime.now());
            return customer;
        });

        CustomerResponseDTO response = customerService.createCustomer(request);

        assertEquals(5L, response.getCustomerId());
        assertEquals("Acme", response.getCustomerName());
        assertNull(response.getEmail());
    }

    @Test
    void rejectsDuplicateEmail() {
        when(customerRepository.existsByEmail("sales@example.com")).thenReturn(true);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> customerService.createCustomer(request("sales@example.com")));
    }

    @Test
    void rejectsMissingCustomer() {
        when(customerRepository.findById(50L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> customerService.getCustomerById(50L));
    }

    @Test
    void updatesCustomerAndAllowsItsExistingEmail() {
        Customer existing = new Customer();
        existing.setCustomerId(5L);
        existing.setCustomerName("Acme");
        existing.setEmail("sales@example.com");
        existing.setCreatedAt(LocalDateTime.now());
        when(customerRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(customerRepository.existsByEmailAndCustomerIdNot("sales@example.com", 5L)).thenReturn(false);
        when(customerRepository.save(existing)).thenReturn(existing);

        CustomerResponseDTO response = customerService.updateCustomer(5L, request("sales@example.com"));

        assertEquals("sales@example.com", response.getEmail());
        assertEquals("Acme", response.getCustomerName());
    }

    @Test
    void convertsBlankOptionalEmailToNull() {
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerResponseDTO response = customerService.createCustomer(request("   "));

        assertNull(response.getEmail());
    }

    private CustomerRequestDTO request(String email) {
        CustomerRequestDTO request = new CustomerRequestDTO();
        request.setCustomerName("Acme");
        request.setEmail(email);
        request.setPhone("555-0100");
        request.setAddress("Warehouse Road");
        return request;
    }
}
