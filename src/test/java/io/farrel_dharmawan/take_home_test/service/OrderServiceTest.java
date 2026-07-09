package io.farrel_dharmawan.take_home_test.service;

import io.farrel_dharmawan.take_home_test.dto.request.CancelOrderRequest;
import io.farrel_dharmawan.take_home_test.dto.request.LineItemRequest;
import io.farrel_dharmawan.take_home_test.dto.request.OrderCreateRequest;
import io.farrel_dharmawan.take_home_test.dto.request.OrderUpdateRequest;
import io.farrel_dharmawan.take_home_test.dto.response.OrderResponse;
import io.farrel_dharmawan.take_home_test.exception.IllegalStatusTransitionException;
import io.farrel_dharmawan.take_home_test.exception.ItemsImmutableException;
import io.farrel_dharmawan.take_home_test.exception.ResourceNotFoundException;
import io.farrel_dharmawan.take_home_test.model.Order;
import io.farrel_dharmawan.take_home_test.model.enums.OrderStatus;
import io.farrel_dharmawan.take_home_test.repository.OrderRepository;
import io.farrel_dharmawan.take_home_test.service.strategy.OrderSortFactory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderSortFactory sortFactory;

    @InjectMocks
    private OrderService orderService;

    @Test
    void createOrder_Success_CalculatesTotalCorrectly() {
        LineItemRequest item = new LineItemRequest();
        item.setProductName("Apple");
        item.setQuantity(3);
        item.setUnitPrice(new BigDecimal("0.50"));

        OrderCreateRequest request = new OrderCreateRequest();
        request.setCustomerName("Andi Wijaya");
        request.setItems(List.of(item));

        when(orderRepository.saveAndFlush(any(Order.class))).thenAnswer(invocation -> {
            Order savedOrder = invocation.getArgument(0);
            savedOrder.setOrderId(UUID.randomUUID());
            return savedOrder;
        });

        OrderResponse response = orderService.createOrder(request);

        assertNotNull(response.getOrderId());
        assertEquals("Andi Wijaya", response.getCustomerName());
        assertEquals(new BigDecimal("1.50"), response.getTotalAmount());
        assertEquals(OrderStatus.CREATED, response.getStatus());
        verify(orderRepository, times(1)).saveAndFlush(any(Order.class));
    }

    @Test
    void getOrderById_Success_ReturnsOrder() {
        UUID id = UUID.randomUUID();
        Order order = new Order();
        order.setOrderId(id);
        order.setCustomerName("Andi Wijaya");

        when(orderRepository.findById(id)).thenReturn(Optional.of(order));

        OrderResponse response = orderService.getOrderById(id);

        assertEquals(id, response.getOrderId());
        assertEquals("Andi Wijaya", response.getCustomerName());
        verify(orderRepository, times(1)).findById(id);
    }

    @Test
    void getOrderById_Failure_ThrowsNotFoundException() {
        UUID fakeId = UUID.randomUUID();
        when(orderRepository.findById(fakeId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            orderService.getOrderById(fakeId);
        });

        assertTrue(exception.getMessage().contains("Order not found"));
        verify(orderRepository, times(1)).findById(fakeId);
    }

    @Test
    void getAllOrders_Success_ReturnsPagedResults() {
        Order order1 = new Order(); order1.setOrderId(UUID.randomUUID()); order1.setCustomerName("Andi");
        Order order2 = new Order(); order2.setOrderId(UUID.randomUUID()); order2.setCustomerName("Budi");

        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt");
        when(sortFactory.getSort("newest")).thenReturn(sort);

        Pageable pageable = PageRequest.of(0, 20, sort);
        Page<Order> orderPage = new PageImpl<>(List.of(order1, order2), pageable, 2);
        when(orderRepository.findAll(pageable)).thenReturn(orderPage);

        Page<OrderResponse> result = orderService.getAllOrders(0, 20, "newest");

        assertEquals(2, result.getTotalElements());
        assertEquals("Andi", result.getContent().get(0).getCustomerName());
    }
    @Test
    void getAllOrders_Success_ReturnsEmptyPageWhenNoOrders() {
        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt");
        when(sortFactory.getSort("newest")).thenReturn(sort);

        Pageable pageable = PageRequest.of(0, 20, sort);
        Page<Order> emptyPage = new PageImpl<>(List.of(), pageable, 0);
        when(orderRepository.findAll(pageable)).thenReturn(emptyPage);

        Page<OrderResponse> result = orderService.getAllOrders(0, 20, "newest");

        assertEquals(0, result.getTotalElements());
        assertTrue(result.getContent().isEmpty());
    }

    @Test
    void getAllOrders_Success_RespectsPageableSecondPage() {
        Order order3 = new Order();
        order3.setOrderId(UUID.randomUUID());
        order3.setCustomerName("Citra");

        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt");
        when(sortFactory.getSort("newest")).thenReturn(sort);

        Pageable pageable = PageRequest.of(1, 2, sort);
        Page<Order> orderPage = new PageImpl<>(List.of(order3), pageable, 3);
        when(orderRepository.findAll(pageable)).thenReturn(orderPage);

        Page<OrderResponse> result = orderService.getAllOrders(1, 2, "newest");

        assertEquals(1, result.getNumber());
        assertEquals(3, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
    }

    @Test
    void updateOrder_Success_RecalculatesTotalWhenItemsChange() {
        UUID id = UUID.randomUUID();
        Order existing = new Order();
        existing.setOrderId(id);
        existing.setCustomerName("Old Name");

        LineItemRequest newItem = new LineItemRequest();
        newItem.setProductName("Orange");
        newItem.setQuantity(2);
        newItem.setUnitPrice(new BigDecimal("1.00"));

        OrderUpdateRequest request = new OrderUpdateRequest();
        request.setCustomerName("New Name");
        request.setItems(List.of(newItem));

        when(orderRepository.findById(id)).thenReturn(Optional.of(existing));
        when(orderRepository.saveAndFlush(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.updateOrder(id, request);

        assertEquals("New Name", response.getCustomerName());
        assertEquals(new BigDecimal("2.00"), response.getTotalAmount());
        assertEquals(1, response.getItems().size());
        assertEquals("Orange", response.getItems().get(0).getProductName());
    }

    @Test
    void updateOrder_Success_UpdatesNameOnlyWhenPaid() {
        UUID id = UUID.randomUUID();
        Order existing = new Order();
        existing.setOrderId(id);
        existing.setCustomerName("Old Name");
        existing.setStatus(OrderStatus.PAID); 

        OrderUpdateRequest request = new OrderUpdateRequest();
        request.setCustomerName("New Name");
     
        request.setItems(null); 

        when(orderRepository.findById(id)).thenReturn(Optional.of(existing));
        when(orderRepository.saveAndFlush(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.updateOrder(id, request);

        assertEquals("New Name", response.getCustomerName());
        assertEquals(OrderStatus.PAID, response.getStatus()); 
    }

    @Test
    void updateOrder_Failure_ThrowsItemsImmutableExceptionWhenPaidAndItemsProvided() {
        UUID id = UUID.randomUUID();
        Order existing = new Order();
        existing.setOrderId(id);
        existing.setStatus(OrderStatus.PAID);
        existing.setPaid(true);

        LineItemRequest newItem = new LineItemRequest(); 
        newItem.setProductName("Orange");

        OrderUpdateRequest request = new OrderUpdateRequest();
        request.setCustomerName("New Name");
        request.setItems(List.of(newItem)); 

        when(orderRepository.findById(id)).thenReturn(Optional.of(existing));

        assertThrows(ItemsImmutableException.class, () -> orderService.updateOrder(id, request));
        verify(orderRepository, never()).saveAndFlush(any());
    }



    @Test
    void updateOrder_Failure_ThrowsNotFoundException() {
        UUID fakeId = UUID.randomUUID();
        when(orderRepository.findById(fakeId)).thenReturn(Optional.empty());

        OrderUpdateRequest request = new OrderUpdateRequest();
        request.setCustomerName("Andi");
        request.setItems(List.of());

        assertThrows(ResourceNotFoundException.class, () ->
                orderService.updateOrder(fakeId, request));

        verify(orderRepository, never()).saveAndFlush(any());
    }

    @Test
    void deleteOrder_Success_DeletesWhenExists() {
        UUID id = UUID.randomUUID();
        when(orderRepository.existsById(id)).thenReturn(true);

        orderService.deleteOrder(id);

        verify(orderRepository, times(1)).deleteById(id);
    }

    @Test
    void deleteOrder_Failure_ThrowsNotFoundException() {
        UUID fakeId = UUID.randomUUID();
        when(orderRepository.existsById(fakeId)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> {
            orderService.deleteOrder(fakeId);
        });

        verify(orderRepository, times(1)).existsById(fakeId);
        verify(orderRepository, never()).deleteById(any());
    }

    @Test
    void payOrder_Success_TransitionsToPaidAndSetsBoolean() {
        UUID id = UUID.randomUUID();
        Order existing = new Order();
        existing.setOrderId(id);
        existing.setStatus(OrderStatus.CREATED);
        existing.setPaid(false);

        when(orderRepository.findById(id)).thenReturn(Optional.of(existing));
        when(orderRepository.saveAndFlush(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.payOrder(id);

        assertEquals(OrderStatus.PAID, response.getStatus());
        assertTrue(existing.isPaid()); 
    }

    @Test
    void shipOrder_Failure_ThrowsIllegalTransitionWhenNotPaid() {
        UUID id = UUID.randomUUID();
        Order existing = new Order();
        existing.setOrderId(id);
        existing.setStatus(OrderStatus.CREATED); 

        when(orderRepository.findById(id)).thenReturn(Optional.of(existing));

        assertThrows(IllegalStatusTransitionException.class, () -> orderService.shipOrder(id));
    }

    @Test
    void cancelOrder_Success_SetsReasonAndStatus() {
        UUID id = UUID.randomUUID();
        Order existing = new Order();
        existing.setOrderId(id);
        existing.setStatus(OrderStatus.CREATED);

        CancelOrderRequest request = new CancelOrderRequest();
        request.setReason("Changed my mind");

        when(orderRepository.findById(id)).thenReturn(Optional.of(existing));
        when(orderRepository.saveAndFlush(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.cancelOrder(id, request);

        assertEquals(OrderStatus.CANCELLED, response.getStatus());
        assertEquals("Changed my mind", existing.getCancellationReason());
    }
}