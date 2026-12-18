package com.stockflow.service;

import com.stockflow.dto.OrderItemRequestDTO;
import com.stockflow.dto.OrderItemResponseDTO;
import com.stockflow.dto.OrderRequestDTO;
import com.stockflow.dto.OrderResponseDTO;
import com.stockflow.entity.Customer;
import com.stockflow.entity.Order;
import com.stockflow.entity.OrderItem;
import com.stockflow.entity.Product;
import com.stockflow.entity.Role;
import com.stockflow.entity.StockMovement;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_CONFIRMED = "CONFIRMED";
    private static final String STATUS_CANCELLED = "CANCELLED";

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final StockMovementRepository stockMovementRepository;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            ProductRepository productRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository,
            StockMovementRepository stockMovementRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    @Transactional
    public OrderResponseDTO createOrder(OrderRequestDTO request) {
        if (request == null) {
            throw new BusinessRuleViolationException("Order request is required");
        }
        if (request.getCustomerId() == null || request.getCustomerId() <= 0) {
            throw new BusinessRuleViolationException("Customer ID must be positive");
        }
        if (request.getCreatedByUserId() == null || request.getCreatedByUserId() <= 0) {
            throw new BusinessRuleViolationException("Creating user ID must be positive");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessRuleViolationException("Order must contain at least one item");
        }

        String status = request.getStatus() == null ? STATUS_CONFIRMED : request.getStatus();
        if (!STATUS_PENDING.equals(status) && !STATUS_CONFIRMED.equals(status)) {
            throw new BusinessRuleViolationException(
                    "New orders may only use PENDING or CONFIRMED status");
        }

        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer", "id", request.getCustomerId()));
        User creatingUser = userRepository.findById(request.getCreatedByUserId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User", "id", request.getCreatedByUserId()));
        validateOrderUser(creatingUser, true);

        Map<Long, Integer> requestedQuantities = aggregateQuantities(request.getItems());
        Map<Long, Product> lockedProducts = new TreeMap<>();

        for (Map.Entry<Long, Integer> requested : requestedQuantities.entrySet()) {
            Product product = productRepository.findByIdForUpdate(requested.getKey())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product", "id", requested.getKey()));
            if (!Boolean.TRUE.equals(product.getIsActive())) {
                throw new BusinessRuleViolationException(
                        "Inactive products cannot be added to an order");
            }
            if (product.getStockQuantity() == null || product.getStockQuantity() < 0) {
                throw new BusinessRuleViolationException("Product has an invalid stock quantity");
            }
            if (product.getPrice() == null || product.getPrice().signum() < 0) {
                throw new BusinessRuleViolationException("Product has an invalid price");
            }
            if (requested.getValue() > product.getStockQuantity()) {
                throw new BusinessRuleViolationException(
                        "Insufficient stock for product " + product.getProductCode());
            }
            lockedProducts.put(requested.getKey(), product);
        }

        Order order = new Order();
        order.setOrderNumber("ORD-" + UUID.randomUUID());
        order.setCustomer(customer);
        order.setCreatedBy(creatingUser);
        order.setStatus(status);
        order.setTotalAmount(BigDecimal.ZERO);
        Order savedOrder = orderRepository.save(order);

        List<OrderItem> orderItems = new ArrayList<>();
        List<StockMovement> movements = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Map.Entry<Long, Integer> requested : requestedQuantities.entrySet()) {
            Product product = lockedProducts.get(requested.getKey());
            int quantity = requested.getValue();
            BigDecimal subtotal = product.getPrice().multiply(BigDecimal.valueOf(quantity));

            OrderItem item = new OrderItem();
            item.setOrder(savedOrder);
            item.setProduct(product);
            item.setQuantity(quantity);
            item.setUnitPrice(product.getPrice());
            item.setSubtotal(subtotal);
            orderItems.add(item);
            savedOrder.getOrderItems().add(item);
            totalAmount = totalAmount.add(subtotal);

            product.setStockQuantity(product.getStockQuantity() - quantity);
            productRepository.save(product);
            movements.add(createMovement(
                    product, creatingUser, savedOrder, "OUT", quantity,
                    "Stock deducted for order " + savedOrder.getOrderNumber()));
        }

        savedOrder.setTotalAmount(totalAmount);
        orderItemRepository.saveAll(orderItems);
        stockMovementRepository.saveAll(movements);
        return toResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public List<OrderResponseDTO> getAllOrders() {
        return orderRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public OrderResponseDTO getOrderById(Long orderId) {
        return toResponse(findOrder(orderId));
    }

    @Transactional(readOnly = true)
    public List<OrderResponseDTO> getOrdersByCustomer(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException("Customer", "id", customerId);
        }
        return orderRepository.findByCustomer_CustomerIdOrderByOrderDateDesc(customerId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<OrderResponseDTO> getOrdersByStatus(String status) {
        String normalizedStatus = normalizeStatus(status);
        return orderRepository.findByStatusOrderByOrderDateDesc(normalizedStatus).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public OrderResponseDTO cancelOrder(Long orderId, Long cancellingUserId) {
        if (cancellingUserId == null || cancellingUserId <= 0) {
            throw new BusinessRuleViolationException("Cancelling user ID must be positive");
        }
        if (orderId == null || orderId <= 0) {
            throw new BusinessRuleViolationException("Order ID must be positive");
        }
        User cancellingUser = userRepository.findById(cancellingUserId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User", "id", cancellingUserId));
        validateOrderUser(cancellingUser, false);

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
        if (STATUS_CANCELLED.equals(order.getStatus())) {
            throw new BusinessRuleViolationException("Order has already been cancelled");
        }
        if (!STATUS_PENDING.equals(order.getStatus()) && !STATUS_CONFIRMED.equals(order.getStatus())) {
            throw new BusinessRuleViolationException("Order cannot be cancelled from its current status");
        }

        Map<Long, Product> lockedProducts = new TreeMap<>();
        Set<Long> productIds = new TreeSet<>();
        for (OrderItem item : order.getOrderItems()) {
            productIds.add(item.getProduct().getProductId());
        }
        for (Long productId : productIds) {
            Product product = productRepository.findByIdForUpdate(productId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product", "id", productId));
            lockedProducts.put(productId, product);
            if (product.getStockQuantity() == null || product.getStockQuantity() < 0) {
                throw new BusinessRuleViolationException("Product has an invalid stock quantity");
            }
        }

        List<StockMovement> movements = new ArrayList<>();
        for (OrderItem item : order.getOrderItems()) {
            if (item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new BusinessRuleViolationException("Order contains an invalid item quantity");
            }
            Product product = lockedProducts.get(item.getProduct().getProductId());
            int restoredStock;
            try {
                restoredStock = Math.addExact(product.getStockQuantity(), item.getQuantity());
            } catch (ArithmeticException ex) {
                throw new BusinessRuleViolationException("Restored stock exceeds the supported range");
            }
            product.setStockQuantity(restoredStock);
            productRepository.save(product);
            movements.add(createMovement(
                    product, cancellingUser, order, "IN", item.getQuantity(),
                    "Stock restored after cancellation of order " + order.getOrderNumber()));
        }

        order.setStatus(STATUS_CANCELLED);
        orderRepository.save(order);
        stockMovementRepository.saveAll(movements);
        return toResponse(order);
    }

    private Map<Long, Integer> aggregateQuantities(List<OrderItemRequestDTO> items) {
        Map<Long, Integer> quantitiesByProduct = new TreeMap<>();
        for (OrderItemRequestDTO item : items) {
            if (item == null || item.getProductId() == null || item.getProductId() <= 0
                    || item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new BusinessRuleViolationException(
                        "Each order item requires a positive product ID and quantity");
            }
            try {
                quantitiesByProduct.merge(item.getProductId(), item.getQuantity(), Math::addExact);
            } catch (ArithmeticException ex) {
                throw new BusinessRuleViolationException("Requested quantity exceeds the supported range");
            }
        }
        return quantitiesByProduct;
    }

    private void validateOrderUser(User user, boolean requireActive) {
        if (requireActive && !Boolean.TRUE.equals(user.getIsActive())) {
            throw new BusinessRuleViolationException("Inactive users cannot create orders");
        }
        Role role = user.getRole();
        String roleName = role == null || role.getRoleName() == null
                ? ""
                : role.getRoleName().toUpperCase(Locale.ROOT);
        if (!"ADMIN".equals(roleName) && !"STAFF".equals(roleName)) {
            throw new BusinessRuleViolationException("Only ADMIN and STAFF users can perform this operation");
        }
    }

    private String normalizeStatus(String status) {
        if (status == null) {
            throw new BusinessRuleViolationException("Order status is required");
        }
        String normalizedStatus = status.trim().toUpperCase(Locale.ROOT);
        if (!STATUS_PENDING.equals(normalizedStatus)
                && !STATUS_CONFIRMED.equals(normalizedStatus)
                && !STATUS_CANCELLED.equals(normalizedStatus)) {
            throw new BusinessRuleViolationException("Unknown order status");
        }
        return normalizedStatus;
    }

    private Order findOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
    }

    private StockMovement createMovement(
            Product product, User user, Order order, String movementType, int quantity, String remarks) {
        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setUser(user);
        movement.setOrder(order);
        movement.setMovementType(movementType);
        movement.setQuantity(quantity);
        movement.setRemarks(remarks);
        return movement;
    }

    private OrderResponseDTO toResponse(Order order) {
        OrderResponseDTO response = new OrderResponseDTO();
        response.setOrderId(order.getOrderId());
        response.setOrderNumber(order.getOrderNumber());
        response.setCustomerId(order.getCustomer().getCustomerId());
        response.setCustomerName(order.getCustomer().getCustomerName());
        response.setCreatedByUserId(order.getCreatedBy().getUserId());
        response.setCreatedByUsername(order.getCreatedBy().getUsername());
        response.setOrderDate(order.getOrderDate());
        response.setTotalAmount(order.getTotalAmount());
        response.setStatus(order.getStatus());

        List<OrderItemResponseDTO> items = new ArrayList<>();
        for (OrderItem orderItem : order.getOrderItems()) {
            OrderItemResponseDTO itemResponse = new OrderItemResponseDTO();
            itemResponse.setOrderItemId(orderItem.getOrderItemId());
            itemResponse.setProductId(orderItem.getProduct().getProductId());
            itemResponse.setProductCode(orderItem.getProduct().getProductCode());
            itemResponse.setProductName(orderItem.getProduct().getProductName());
            itemResponse.setQuantity(orderItem.getQuantity());
            itemResponse.setUnitPrice(orderItem.getUnitPrice());
            itemResponse.setSubtotal(orderItem.getSubtotal());
            items.add(itemResponse);
        }
        response.setItems(items);
        return response;
    }
}
