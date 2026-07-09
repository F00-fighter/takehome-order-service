package io.farrel_dharmawan.take_home_test.model.enums;

import java.util.EnumSet;
import java.util.Set;

public enum OrderStatus {
    CREATED {
        @Override
        public Set<OrderStatus> allowedNextStatuses() {
            return EnumSet.of(PAID, CANCELLED);
        }
    },
    PAID {
        @Override
        public Set<OrderStatus> allowedNextStatuses() {
            return EnumSet.of(SHIPPED, CANCELLED);
        }
    },
    SHIPPED {
        @Override
        public Set<OrderStatus> allowedNextStatuses() {
            return EnumSet.of(DELIVERED, CANCELLED);
        }
    },
    DELIVERED {
        @Override
        public Set<OrderStatus> allowedNextStatuses() {
            return EnumSet.noneOf(OrderStatus.class);
        }
    },
    CANCELLED {
        @Override
        public Set<OrderStatus> allowedNextStatuses() {
            return EnumSet.noneOf(OrderStatus.class);
        }
    };

    public abstract Set<OrderStatus> allowedNextStatuses();

    public boolean canTransitionTo(OrderStatus target) {
        return allowedNextStatuses().contains(target);
    }
}