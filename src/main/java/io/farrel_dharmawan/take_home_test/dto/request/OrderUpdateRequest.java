package io.farrel_dharmawan.take_home_test.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

import io.farrel_dharmawan.take_home_test.model.enums.OrderStatus;

@Data
public class OrderUpdateRequest {

    @NotBlank(message = "Customer name is required")
    private String customerName;

    @NotEmpty(message = "Items list cannot be empty")
    @Valid
    private List<LineItemRequest> items;

    private OrderStatus status;
}