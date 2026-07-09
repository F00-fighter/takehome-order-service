package io.farrel_dharmawan.take_home_test.service.strategy;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
public class NewestSortStrategy implements OrderSortStrategy {
    @Override
    public String getStrategyName() {
        return "newest";
    }

    @Override
    public Sort getSort() {
        return Sort.by(Sort.Direction.DESC, "createdAt");
    }
}