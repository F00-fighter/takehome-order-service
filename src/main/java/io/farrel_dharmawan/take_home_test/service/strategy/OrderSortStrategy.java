package io.farrel_dharmawan.take_home_test.service.strategy;

import org.springframework.data.domain.Sort;

public interface OrderSortStrategy {
    String getStrategyName(); 
    Sort getSort();

}