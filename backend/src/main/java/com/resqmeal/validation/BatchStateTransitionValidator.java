package com.resqmeal.validation;

import com.resqmeal.enums.BatchStatus;
import com.resqmeal.exception.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class BatchStateTransitionValidator {

    private static final Map<BatchStatus, Set<BatchStatus>> ALLOWED = new EnumMap<>(BatchStatus.class);

    static {
        ALLOWED.put(BatchStatus.LOGGED, EnumSet.of(BatchStatus.AVAILABLE_FOR_CLAIM, BatchStatus.DIVERTED_BIOWASTE));
        ALLOWED.put(BatchStatus.AVAILABLE_FOR_CLAIM, EnumSet.of(BatchStatus.CLAIMED, BatchStatus.DIVERTED_BIOWASTE));
        ALLOWED.put(BatchStatus.CLAIMED, EnumSet.of(BatchStatus.IN_TRANSIT, BatchStatus.DIVERTED_BIOWASTE));
        ALLOWED.put(BatchStatus.IN_TRANSIT, EnumSet.of(BatchStatus.DELIVERED, BatchStatus.REJECTED_AT_DELIVERY, BatchStatus.DIVERTED_BIOWASTE));
        ALLOWED.put(BatchStatus.DELIVERED, EnumSet.noneOf(BatchStatus.class));
        ALLOWED.put(BatchStatus.REJECTED_AT_DELIVERY, EnumSet.of(BatchStatus.DIVERTED_BIOWASTE));
        ALLOWED.put(BatchStatus.DIVERTED_BIOWASTE, EnumSet.noneOf(BatchStatus.class));
    }

    public void validateTransition(BatchStatus from, BatchStatus to) {
        Set<BatchStatus> allowedTargets = ALLOWED.getOrDefault(from, EnumSet.noneOf(BatchStatus.class));
        if (!allowedTargets.contains(to)) {
            throw new BusinessRuleException("Invalid batch state transition from " + from + " to " + to);
        }
    }
}
