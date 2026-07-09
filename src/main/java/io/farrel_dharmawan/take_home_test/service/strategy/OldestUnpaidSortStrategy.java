package io.farrel_dharmawan.take_home_test.service.strategy;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
public class OldestUnpaidSortStrategy implements OrderSortStrategy {
    @Override
    public String getStrategyName() {
        return "oldest-unpaid";
    }

    @Override
    public Sort getSort() {
        return Sort.by(Sort.Direction.ASC, "paid")
                   .and(Sort.by(Sort.Direction.ASC, "createdAt"));
    }
}