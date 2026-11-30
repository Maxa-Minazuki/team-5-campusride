package kz.campusride.trip.matching;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import kz.campusride.common.BadRequestException;
import org.springframework.stereotype.Component;

/**
 * Finds a strategy by key. All {@link RideMatchingStrategy} beans are collected by Spring,
 * so registering a new strategy needs no change here.
 */
@Component
public class MatchingStrategyRegistry {

    private final Map<String, RideMatchingStrategy> strategies;

    public MatchingStrategyRegistry(List<RideMatchingStrategy> strategies) {
        this.strategies = strategies.stream()
                .collect(Collectors.toUnmodifiableMap(RideMatchingStrategy::key, Function.identity()));
    }

    public RideMatchingStrategy get(String key) {
        RideMatchingStrategy strategy = strategies.get(key);
        if (strategy == null) {
            throw new BadRequestException("UNKNOWN_STRATEGY",
                    "Unknown strategy '" + key + "', available: " + keys());
        }
        return strategy;
    }

    public List<String> keys() {
        return strategies.keySet().stream().sorted().toList();
    }
}
