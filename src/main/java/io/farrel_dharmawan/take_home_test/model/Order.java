package io.farrel_dharmawan.take_home_test.model;

import io.farrel_dharmawan.take_home_test.model.enums.OrderStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID orderId; 

    @NotBlank(message = "Customer name is required")
    private String customerName;

    @NotEmpty(message = "Order must contain at least one item")
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LineItem> items = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status = OrderStatus.CREATED;

    @Column(nullable = false)
    private BigDecimal totalAmount = BigDecimal.ZERO; 

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    @Column(length = 300)
    private String cancellationReason;

    private boolean paid = false;

    public void addItem(LineItem item) {
        items.add(item);
        item.setOrder(this);
    }

    public void removeItem(LineItem item) {
        items.remove(item);
        item.setOrder(null);
    }

    public void recalculateTotal() {
        this.totalAmount = items.stream()
                .map(LineItem::getLineItemTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}