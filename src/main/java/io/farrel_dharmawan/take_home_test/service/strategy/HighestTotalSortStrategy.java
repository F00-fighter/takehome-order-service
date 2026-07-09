package io.farrel_dharmawan.take_home_test.service.strategy;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
public class HighestTotalSortStrategy implements OrderSortStrategy {
    @Override
    public String getStrategyName() {
        return "highest-total";
    }

    @Override
    public Sort getSort() {
        return Sort.by(Sort.Direction.DESC, "totalAmount");
    }
}