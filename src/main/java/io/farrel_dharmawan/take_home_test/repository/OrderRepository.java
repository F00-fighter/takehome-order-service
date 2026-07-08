package io.farrel_dharmawan.take_home_test.repository;

import io.farrel_dharmawan.take_home_test.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    
}