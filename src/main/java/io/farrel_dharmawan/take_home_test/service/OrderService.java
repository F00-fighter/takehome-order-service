package io.farrel_dharmawan.take_home_test.service;

import io.farrel_dharmawan.take_home_test.dto.request.OrderCreateRequest;
import io.farrel_dharmawan.take_home_test.dto.request.OrderUpdateRequest;
import io.farrel_dharmawan.take_home_test.dto.response.OrderResponse;
import io.farrel_dharmawan.take_home_test.dto.response.LineItemResponse;
import io.farrel_dharmawan.take_home_test.exception.ResourceNotFoundException;
import io.farrel_dharmawan.take_home_test.model.LineItem;
import io.farrel_dharmawan.take_home_test.model.Order;
import io.farrel_dharmawan.take_home_test.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;

    @Transactional
    public OrderResponse createOrder(OrderCreateRequest request) {
        Order order = new Order();
        order.setCustomerName(request.getCustomerName());

        request.getItems().forEach(itemDto -> {
            LineItem lineItem = new LineItem();
            lineItem.setProductName(itemDto.getProductName());
            lineItem.setQuantity(itemDto.getQuantity());
            lineItem.setUnitPrice(itemDto.getUnitPrice());
            order.addItem(lineItem);
        });

        order.recalculateTotal();
        Order savedOrder = orderRepository.saveAndFlush(order);
        
        return mapToResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(UUID id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));
        return mapToResponse(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(Pageable pageable) {
        return orderRepository.findAll(pageable).map(this::mapToResponse);
    }

    @Transactional
    public void deleteOrder(UUID id) {
        if (!orderRepository.existsById(id)) {
            throw new ResourceNotFoundException("Order not found with id: " + id);
        }
        orderRepository.deleteById(id);
    }

    @Transactional
    public OrderResponse updateOrder(UUID id, OrderUpdateRequest request) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));
        order.setCustomerName(request.getCustomerName());
        order.getItems().clear();
        request.getItems().forEach(itemDto -> {
            LineItem lineItem = new LineItem();
            lineItem.setProductName(itemDto.getProductName());
            lineItem.setQuantity(itemDto.getQuantity());
            lineItem.setUnitPrice(itemDto.getUnitPrice());
            order.addItem(lineItem);
        });
        if (request.getStatus() != null) {
            order.setStatus(request.getStatus());
        }
        order.recalculateTotal();

        Order updatedOrder = orderRepository.saveAndFlush(order);

        return mapToResponse(updatedOrder);
    }
    
    private OrderResponse mapToResponse(Order order) {
        return OrderResponse.builder()
                .orderId(order.getOrderId())
                .customerName(order.getCustomerName())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .items(order.getItems().stream().map(item -> LineItemResponse.builder()
                        .id(item.getId())
                        .productName(item.getProductName())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .lineItemTotal(item.getLineItemTotal())
                        .build()).collect(Collectors.toList()))
                .build();
    }
}