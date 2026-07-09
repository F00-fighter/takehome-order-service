package io.farrel_dharmawan.take_home_test.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;


@Data
public class OrderUpdateRequest {

    @NotBlank(message = "Customer name is required")
    private String customerName;

    @Size(min = 1, message = "Order must contain at least one item")
    @Valid
    private List<LineItemRequest> items;

}