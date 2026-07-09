package io.farrel_dharmawan.take_home_test.service.strategy;

import org.springframework.stereotype.Component;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class OrderSortFactory {

    private final Map<String, OrderSortStrategy> strategies;

    public OrderSortFactory(List<OrderSortStrategy> strategyList) {
        this.strategies = strategyList.stream()
                .collect(Collectors.toMap(OrderSortStrategy::getStrategyName, strategy -> strategy));
    }

    public Sort getSort(String sortParam) {
        OrderSortStrategy strategy = strategies.get(sortParam);
        
        if (strategy == null) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        
        return strategy.getSort();
    }
}