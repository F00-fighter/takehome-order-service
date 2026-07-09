package io.farrel_dharmawan.take_home_test.controller;

import tools.jackson.databind.ObjectMapper;
import io.farrel_dharmawan.take_home_test.dto.request.LineItemRequest;
import io.farrel_dharmawan.take_home_test.dto.request.OrderCreateRequest;
import io.farrel_dharmawan.take_home_test.dto.request.OrderUpdateRequest;
import io.farrel_dharmawan.take_home_test.dto.response.LineItemResponse;
import io.farrel_dharmawan.take_home_test.dto.response.OrderResponse;
import io.farrel_dharmawan.take_home_test.exception.ResourceNotFoundException;
import io.farrel_dharmawan.take_home_test.model.enums.OrderStatus;
import io.farrel_dharmawan.take_home_test.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OrderService orderService;

    private OrderResponse sampleOrderResponse(UUID id) {
        LineItemResponse item = LineItemResponse.builder()
                .id(UUID.randomUUID())
                .productName("Apple")
                .quantity(3)
                .unitPrice(new BigDecimal("0.50"))
                .lineItemTotal(new BigDecimal("1.50"))
                .build();

        return OrderResponse.builder()
                .orderId(id)
                .customerName("Andi Wijaya")
                .status(OrderStatus.CREATED)
                .totalAmount(new BigDecimal("1.50"))
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .items(List.of(item))
                .build();
    }

    private OrderCreateRequest validCreateRequest() {
        LineItemRequest item = new LineItemRequest();
        item.setProductName("Apple");
        item.setQuantity(3);
        item.setUnitPrice(new BigDecimal("0.50"));

        OrderCreateRequest request = new OrderCreateRequest();
        request.setCustomerName("Andi Wijaya");
        request.setItems(List.of(item));
        return request;
    }

    @Test
    void createOrder_Success_Returns201() throws Exception {
        UUID id = UUID.randomUUID();
        when(orderService.createOrder(any())).thenReturn(sampleOrderResponse(id));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.orderId").value(id.toString()))
                .andExpect(jsonPath("$.data.status").value("CREATED"))
                .andExpect(jsonPath("$.data.totalAmount").value(1.50));
    }

    @Test
    void createOrder_Failure_EmptyItems_Returns400() throws Exception {
        OrderCreateRequest request = new OrderCreateRequest();
        request.setCustomerName("Andi Wijaya");
        request.setItems(List.of());

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    @Test
    void createOrder_Failure_MissingCustomerName_Returns400() throws Exception {
        LineItemRequest item = new LineItemRequest();
        item.setProductName("Apple");
        item.setQuantity(1);
        item.setUnitPrice(BigDecimal.ONE);

        OrderCreateRequest request = new OrderCreateRequest();
        request.setItems(List.of(item));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createOrder_Failure_NegativeQuantity_Returns400() throws Exception {
        LineItemRequest item = new LineItemRequest();
        item.setProductName("Apple");
        item.setQuantity(-1);
        item.setUnitPrice(BigDecimal.ONE);

        OrderCreateRequest request = new OrderCreateRequest();
        request.setCustomerName("Andi Wijaya");
        request.setItems(List.of(item));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createOrder_Failure_MalformedJson_Returns400() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ this is not valid json "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body"));
    }


  
    @Test
    void getOrder_Success_Returns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(orderService.getOrderById(id)).thenReturn(sampleOrderResponse(id));

        mockMvc.perform(get("/api/orders/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderId").value(id.toString()));
    }

    @Test
    void getOrder_Failure_NotFound_Returns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(orderService.getOrderById(id))
                .thenThrow(new ResourceNotFoundException("Order not found with id: " + id));

        mockMvc.perform(get("/api/orders/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void getOrder_Failure_MalformedUuid_Returns400() throws Exception {
        mockMvc.perform(get("/api/orders/not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listOrders_Success_Returns200() throws Exception {
        OrderResponse order = sampleOrderResponse(UUID.randomUUID());
        Page<OrderResponse> page = new PageImpl<>(List.of(order), PageRequest.of(0, 20), 1);
        when(orderService.getAllOrders(anyInt(), anyInt(), anyString())).thenReturn(page);

        mockMvc.perform(get("/api/orders")
                        .param("page", "0")
                        .param("size", "20")
                        .param("sort", "newest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].orderId").value(order.getOrderId().toString()));
    }

    @Test
    void updateOrder_Success_Returns200() throws Exception {
        UUID id = UUID.randomUUID();
        LineItemRequest item = new LineItemRequest();
        item.setProductName("Orange");
        item.setQuantity(2);
        item.setUnitPrice(new BigDecimal("1.00"));

        OrderUpdateRequest request = new OrderUpdateRequest();
        request.setCustomerName("Andi Updated");
        request.setItems(List.of(item));

        when(orderService.updateOrder(any(), any())).thenReturn(sampleOrderResponse(id));

        mockMvc.perform(put("/api/orders/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void updateOrder_Failure_NotFound_Returns404() throws Exception {
        UUID id = UUID.randomUUID();
        LineItemRequest item = new LineItemRequest();
        item.setProductName("Apple");
        item.setQuantity(1);
        item.setUnitPrice(BigDecimal.ONE);

        OrderUpdateRequest request = new OrderUpdateRequest();
        request.setCustomerName("Andi");
        request.setItems(List.of(item));

        when(orderService.updateOrder(any(), any()))
                .thenThrow(new ResourceNotFoundException("Order not found with id: " + id));

        mockMvc.perform(put("/api/orders/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateOrder_Failure_EmptyItems_Returns400() throws Exception {
        OrderUpdateRequest request = new OrderUpdateRequest();
        request.setCustomerName("Andi");
        request.setItems(List.of());

        mockMvc.perform(put("/api/orders/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteOrder_Success_Returns200() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/orders/{id}", id))
                .andExpect(status().isOk());
    }

    @Test
    void deleteOrder_Failure_NotFound_Returns404() throws Exception {
        UUID id = UUID.randomUUID();
        org.mockito.Mockito.doThrow(new ResourceNotFoundException("Order not found with id: " + id))
                .when(orderService).deleteOrder(id);

        mockMvc.perform(delete("/api/orders/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void payOrder_Success_Returns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(orderService.payOrder(id)).thenReturn(sampleOrderResponse(id));

        mockMvc.perform(post("/api/orders/{id}/pay", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Order marked as paid"));
    }

    @Test
    void shipOrder_Success_Returns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(orderService.shipOrder(id)).thenReturn(sampleOrderResponse(id));

        mockMvc.perform(post("/api/orders/{id}/ship", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Order marked as shipped"));
    }

    @Test
    void deliverOrder_Success_Returns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(orderService.deliverOrder(id)).thenReturn(sampleOrderResponse(id));

        mockMvc.perform(post("/api/orders/{id}/deliver", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Order marked as delivered"));
    }

    @Test
    void cancelOrder_Success_Returns200() throws Exception {
        UUID id = UUID.randomUUID();
        io.farrel_dharmawan.take_home_test.dto.request.CancelOrderRequest request = 
                new io.farrel_dharmawan.take_home_test.dto.request.CancelOrderRequest();
        request.setReason("Customer changed mind");

        when(orderService.cancelOrder(any(UUID.class), any())).thenReturn(sampleOrderResponse(id));

        mockMvc.perform(post("/api/orders/{id}/cancel", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Order cancelled"));
    }

    @Test
    void payOrder_Failure_IllegalTransition_Returns409() throws Exception {
        UUID id = UUID.randomUUID();
        when(orderService.payOrder(id))
                .thenThrow(new io.farrel_dharmawan.take_home_test.exception.IllegalStatusTransitionException("Cannot transition to PAID"));

        mockMvc.perform(post("/api/orders/{id}/pay", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Cannot transition to PAID"));
    }

    @Test
    void updateOrder_Failure_ItemsImmutable_Returns409() throws Exception {
        UUID id = UUID.randomUUID();
        
        LineItemRequest item = new LineItemRequest();
        item.setProductName("Apple");
        item.setQuantity(1);
        item.setUnitPrice(BigDecimal.ONE);

        OrderUpdateRequest request = new OrderUpdateRequest();
        request.setCustomerName("Andi");
        request.setItems(List.of(item));

        when(orderService.updateOrder(any(UUID.class), any()))
                .thenThrow(new io.farrel_dharmawan.take_home_test.exception.ItemsImmutableException("Items cannot be modified"));

        mockMvc.perform(put("/api/orders/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Items cannot be modified"));
    }
}