package com.stockflow.service;

import com.stockflow.dto.CustomerRequestDTO;
import com.stockflow.dto.CustomerResponseDTO;
import com.stockflow.entity.Customer;
import com.stockflow.exception.BusinessRuleViolationException;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.CustomerRepository;
import com.stockflow.repository.OrderRepository;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;

    public CustomerService(CustomerRepository customerRepository, OrderRepository orderRepository) {
        this.customerRepository = customerRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public CustomerResponseDTO createCustomer(CustomerRequestDTO request) {
        String email = normalizeOptionalEmail(request.getEmail());
        if (email != null && customerRepository.existsByEmail(email)) {
            throw new BusinessRuleViolationException("Customer email is already in use");
        }

        Customer customer = new Customer();
        applyRequest(customer, request, email);
        return toResponse(customerRepository.save(customer));
    }

    @Transactional(readOnly = true)
    public List<CustomerResponseDTO> getAllCustomers() {
        return customerRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CustomerResponseDTO getCustomerById(Long customerId) {
        return toResponse(findCustomer(customerId));
    }

    @Transactional
    public CustomerResponseDTO updateCustomer(Long customerId, CustomerRequestDTO request) {
        Customer customer = findCustomer(customerId);
        String email = normalizeOptionalEmail(request.getEmail());
        if (email != null && customerRepository.existsByEmailAndCustomerIdNot(email, customerId)) {
            throw new BusinessRuleViolationException("Customer email is already in use");
        }

        applyRequest(customer, request, email);
        return toResponse(customerRepository.save(customer));
    }

    @Transactional
    public void deleteCustomer(Long customerId) {
        Customer customer = findCustomer(customerId);
        if (orderRepository.existsByCustomer_CustomerId(customerId)) {
            throw new BusinessRuleViolationException("Cannot delete a customer with order history");
        }
        customerRepository.delete(customer);
    }

    @Transactional(readOnly = true)
    public List<CustomerResponseDTO> searchCustomers(String searchText) {
        if (searchText == null || searchText.isBlank()) {
            return getAllCustomers();
        }
        String query = searchText.trim();
        return customerRepository
                .findByCustomerNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrPhoneContainingIgnoreCase(
                        query, query, query)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private Customer findCustomer(Long customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", customerId));
    }

    private String normalizeOptionalEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim();
    }

    private void applyRequest(Customer customer, CustomerRequestDTO request, String email) {
        customer.setCustomerName(request.getCustomerName());
        customer.setEmail(email);
        customer.setPhone(request.getPhone());
        customer.setAddress(request.getAddress());
    }

    private CustomerResponseDTO toResponse(Customer customer) {
        CustomerResponseDTO response = new CustomerResponseDTO();
        response.setCustomerId(customer.getCustomerId());
        response.setCustomerName(customer.getCustomerName());
        response.setEmail(customer.getEmail());
        response.setPhone(customer.getPhone());
        response.setAddress(customer.getAddress());
        response.setCreatedAt(customer.getCreatedAt());
        return response;
    }
}
