package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.stockflow.dto.OrderItemRequestDTO;
import com.stockflow.dto.OrderRequestDTO;
import com.stockflow.dto.OrderResponseDTO;
import com.stockflow.entity.Customer;
import com.stockflow.entity.Order;
import com.stockflow.entity.OrderItem;
import com.stockflow.entity.Product;
import com.stockflow.entity.Role;
import com.stockflow.entity.User;
import com.stockflow.exception.BusinessRuleViolationException;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.CustomerRepository;
import com.stockflow.repository.OrderItemRepository;
import com.stockflow.repository.OrderRepository;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.StockMovementRepository;
import com.stockflow.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    private OrderService orderService;
    private Customer customer;
    private User admin;
    private Product product;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(
                orderRepository,
                orderItemRepository,
                productRepository,
                customerRepository,
                userRepository,
                stockMovementRepository);

        customer = new Customer();
        customer.setCustomerId(4L);
        customer.setCustomerName("Acme");

        admin = user(2L, "ADMIN");

        product = product(8L, 10, true);
    }

    @Test
    void createsOrderCalculatesTotalsAndReducesStock() {
        when(customerRepository.findById(4L)).thenReturn(Optional.of(customer));
        when(userRepository.findById(2L)).thenReturn(Optional.of(admin));
        when(productRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(product));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setOrderId(12L);
            order.setOrderDate(LocalDateTime.now());
            return order;
        });

        OrderResponseDTO response = orderService.createOrder(request(8L, 2));

        assertEquals(12L, response.getOrderId());
        assertEquals("CONFIRMED", response.getStatus());
        assertEquals(new BigDecimal("25.00"), response.getTotalAmount());
        assertEquals(8, product.getStockQuantity());
        assertEquals(1, response.getItems().size());
        assertEquals(new BigDecimal("25.00"), response.getItems().get(0).getSubtotal());
        verify(orderItemRepository).saveAll(any());
        verify(stockMovementRepository).saveAll(any());
    }

    @Test
    void rejectsMissingCustomer() {
        when(customerRepository.findById(4L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> orderService.createOrder(request(8L, 1)));
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void rejectsMissingProduct() {
        when(customerRepository.findById(4L)).thenReturn(Optional.of(customer));
        when(userRepository.findById(2L)).thenReturn(Optional.of(admin));
        when(productRepository.findByIdForUpdate(8L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> orderService.createOrder(request(8L, 1)));
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void rejectsInsufficientStock() {
        product.setStockQuantity(1);
        when(customerRepository.findById(4L)).thenReturn(Optional.of(customer));
        when(userRepository.findById(2L)).thenReturn(Optional.of(admin));
        when(productRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(product));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> orderService.createOrder(request(8L, 2)));
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void rejectsInactiveProduct() {
        product.setIsActive(false);
        when(customerRepository.findById(4L)).thenReturn(Optional.of(customer));
        when(userRepository.findById(2L)).thenReturn(Optional.of(admin));
        when(productRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(product));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> orderService.createOrder(request(8L, 1)));
    }

    @Test
    void rejectsStaffUserWithoutActiveStatus() {
        User staff = user(3L, "STAFF");
        staff.setIsActive(false);
        when(customerRepository.findById(4L)).thenReturn(Optional.of(customer));
        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> orderService.createOrder(request(8L, 1)));
    }

    @Test
    void rejectsInitiallyCancelledOrder() {
        OrderRequestDTO request = request(8L, 1);
        request.setStatus("CANCELLED");

        assertThrows(
                BusinessRuleViolationException.class,
                () -> orderService.createOrder(request));
    }

    @Test
    void staffCanCancelAndRestoreStock() {
        User staff = user(3L, "STAFF");
        Order order = existingOrder("CONFIRMED", product, 2);
        product.setStockQuantity(0);
        when(userRepository.findById(3L)).thenReturn(Optional.of(staff));
        when(orderRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(order));
        when(productRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(product));

        OrderResponseDTO response = orderService.cancelOrder(12L, 3L);

        assertEquals("CANCELLED", response.getStatus());
        assertEquals(2, product.getStockQuantity());
        verify(stockMovementRepository).saveAll(any());
    }

    @Test
    void adminCanCancelEligibleOrder() {
        Order order = existingOrder("PENDING", product, 1);
        when(userRepository.findById(2L)).thenReturn(Optional.of(admin));
        when(orderRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(order));
        when(productRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(product));

        assertEquals("CANCELLED", orderService.cancelOrder(12L, 2L).getStatus());
    }

    @Test
    void repeatedCancellationDoesNotRestoreStockTwice() {
        User staff = user(3L, "STAFF");
        Order order = existingOrder("CONFIRMED", product, 2);
        product.setStockQuantity(0);
        when(userRepository.findById(3L)).thenReturn(Optional.of(staff));
        when(orderRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(order));
        when(productRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(product));

        orderService.cancelOrder(12L, 3L);
        assertThrows(
                BusinessRuleViolationException.class,
                () -> orderService.cancelOrder(12L, 3L));

        assertEquals(2, product.getStockQuantity());
        verify(stockMovementRepository).saveAll(any());
    }

    @Test
    void rejectsUnauthorizedRoleForCancellation() {
        User guest = user(9L, "GUEST");
        when(userRepository.findById(9L)).thenReturn(Optional.of(guest));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> orderService.cancelOrder(12L, 9L));
    }

    private OrderRequestDTO request(Long productId, int quantity) {
        OrderRequestDTO request = new OrderRequestDTO();
        request.setCustomerId(4L);
        request.setCreatedByUserId(2L);
        request.setItems(List.of(new OrderItemRequestDTO(productId, quantity)));
        return request;
    }

    private Order existingOrder(String status, Product orderProduct, int quantity) {
        Order order = new Order();
        order.setOrderId(12L);
        order.setOrderNumber("ORD-12");
        order.setCustomer(customer);
        order.setCreatedBy(admin);
        order.setStatus(status);
        order.setOrderDate(LocalDateTime.now());
        order.setTotalAmount(new BigDecimal("25.00"));
        List<OrderItem> items = new ArrayList<>();
        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(orderProduct);
        item.setQuantity(quantity);
        item.setUnitPrice(new BigDecimal("12.50"));
        item.setSubtotal(new BigDecimal("25.00"));
        items.add(item);
        order.setOrderItems(items);
        return order;
    }

    private Product product(Long id, int quantity, boolean active) {
        Product product = new Product();
        product.setProductId(id);
        product.setProductCode("PRD-" + id);
        product.setProductName("Widget");
        product.setPrice(new BigDecimal("12.50"));
        product.setStockQuantity(quantity);
        product.setIsActive(active);
        return product;
    }

    private User user(Long id, String roleName) {
        Role role = new Role();
        role.setRoleName(roleName);
        User user = new User();
        user.setUserId(id);
        user.setUsername("user-" + id);
        user.setIsActive(true);
        user.setRole(role);
        return user;
    }
}
