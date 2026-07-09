package io.farrel_dharmawan.take_home_test.controller;

import io.farrel_dharmawan.take_home_test.dto.request.OrderCreateRequest;
import io.farrel_dharmawan.take_home_test.dto.request.OrderUpdateRequest;
import io.farrel_dharmawan.take_home_test.dto.response.OrderResponse;
import io.farrel_dharmawan.take_home_test.service.OrderService;

import io.farrel_dharmawan.take_home_test.dto.ApiResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(@Valid @RequestBody OrderCreateRequest request) {
        OrderResponse orderData = orderService.createOrder(request);
        
        ApiResponse<OrderResponse> response = ApiResponse.<OrderResponse>builder()
                .status(HttpStatus.CREATED.value())
                .message("Order created successfully")
                .data(orderData)
                .build();
                
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrder(@PathVariable UUID id) {
        OrderResponse orderData = orderService.getOrderById(id);
        
        ApiResponse<OrderResponse> response = ApiResponse.<OrderResponse>builder()
                .status(HttpStatus.OK.value())
                .message("Order retrieved successfully")
                .data(orderData)
                .build();
                
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> listOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sort) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, sort));
        Page<OrderResponse> ordersData = orderService.getAllOrders(pageable);
        
        ApiResponse<Page<OrderResponse>> response = ApiResponse.<Page<OrderResponse>>builder()
                .status(HttpStatus.OK.value())
                .message("Orders retrieved successfully")
                .data(ordersData)
                .build();
                
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteOrder(@PathVariable UUID id) {
        orderService.deleteOrder(id);
        
        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value()) 
                .message("Order deleted successfully")
                .build();
                
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<OrderResponse>> updateOrder(
            @PathVariable UUID id, 
            @Valid @RequestBody OrderUpdateRequest request) {
        
        OrderResponse orderData = orderService.updateOrder(id, request);
        
        ApiResponse<OrderResponse> response = ApiResponse.<OrderResponse>builder()
                .status(HttpStatus.OK.value())
                .message("Order updated successfully")
                .data(orderData)
                .build();
                
        return ResponseEntity.ok(response);
    }
}