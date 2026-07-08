package io.farrel_dharmawan.take_home_test.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class OrderCreateRequest {

    @NotBlank(message = "Customer name is required")
    private String customerName;

    @NotEmpty(message = "Items list cannot be empty")
    @Valid // Validates the items inside the list
    private List<LineItemRequest> items;
}