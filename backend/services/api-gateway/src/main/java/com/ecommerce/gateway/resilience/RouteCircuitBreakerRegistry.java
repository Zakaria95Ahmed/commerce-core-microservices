package com.ecommerce.gateway.resilience;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight, thread-safe per-route Circuit Breaker (CLOSED -> OPEN -> HALF_OPEN)
 * protecting the API Gateway from cascading upstream timeouts.
 */
@Component
public class RouteCircuitBreakerRegistry {

    private static final Logger log = LoggerFactory.getLogger(RouteCircuitBreakerRegistry.class);

    public enum State {
        CLOSED,
        OPEN,
        HALF_OPEN
    }

    public record CircuitSnapshot(
            String routeId,
            State state,
            int consecutiveFailures,
            Instant openedAt
    ) {
    }

    private final int failureThreshold;
    private final long openDurationMs;
    private final ConcurrentHashMap<String, RouteCircuit> circuits = new ConcurrentHashMap<>();

    public RouteCircuitBreakerRegistry(
            @Value("${app.gateway.circuit-breaker.failure-threshold:3}") int failureThreshold,
            @Value("${app.gateway.circuit-breaker.open-duration-ms:15000}") long openDurationMs
    ) {
        this.failureThreshold = Math.max(1, failureThreshold);
        this.openDurationMs = Math.max(1_000L, openDurationMs);
    }

    public boolean allowRequest(String routeId) {
        return getOrCreate(routeId).allowRequest(openDurationMs);
    }

    public void recordSuccess(String routeId) {
        getOrCreate(routeId).recordSuccess();
    }

    public void recordFailure(String routeId) {
        getOrCreate(routeId).recordFailure(failureThreshold);
    }

    public State currentState(String routeId) {
        return getOrCreate(routeId).currentState(openDurationMs);
    }

    public Map<String, CircuitSnapshot> snapshotAll() {
        Map<String, CircuitSnapshot> result = new LinkedHashMap<>();
        circuits.forEach((id, circuit) -> result.put(id, circuit.snapshot(id, openDurationMs)));
        return result;
    }

    private RouteCircuit getOrCreate(String routeId) {
        return circuits.computeIfAbsent(routeId, RouteCircuit::new);
    }

    private static final class RouteCircuit {
        private final String routeId;
        private State state = State.CLOSED;
        private int consecutiveFailures = 0;
        private long openedAtMillis = 0L;

        private RouteCircuit(String routeId) {
            this.routeId = routeId;
        }

        synchronized boolean allowRequest(long openDurationMs) {
            if (state == State.CLOSED) {
                return true;
            }
            if (state == State.OPEN) {
                if (System.currentTimeMillis() - openedAtMillis >= openDurationMs) {
                    state = State.HALF_OPEN;
                    log.info("[CircuitBreaker] Route '{}' transitioned OPEN -> HALF_OPEN (probing upstream)", routeId);
                    return true;
                }
                return false;
            }
            // HALF_OPEN allows probe traffic
            return true;
        }

        synchronized void recordSuccess() {
            if (state != State.CLOSED) {
                log.info("[CircuitBreaker] Route '{}' recovered -> CLOSED", routeId);
            }
            state = State.CLOSED;
            consecutiveFailures = 0;
            openedAtMillis = 0L;
        }

        synchronized void recordFailure(int failureThreshold) {
            consecutiveFailures++;
            if (state == State.HALF_OPEN || consecutiveFailures >= failureThreshold) {
                if (state != State.OPEN) {
                    log.warn("[CircuitBreaker] Route '{}' TRIPPED -> OPEN (consecutiveFailures={})",
                            routeId, consecutiveFailures);
                }
                state = State.OPEN;
                openedAtMillis = System.currentTimeMillis();
            }
        }

        synchronized State currentState(long openDurationMs) {
            if (state == State.OPEN && System.currentTimeMillis() - openedAtMillis >= openDurationMs) {
                return State.HALF_OPEN;
            }
            return state;
        }

        synchronized CircuitSnapshot snapshot(String id, long openDurationMs) {
            return new CircuitSnapshot(
                    id,
                    currentState(openDurationMs),
                    consecutiveFailures,
                    openedAtMillis > 0 ? Instant.ofEpochMilli(openedAtMillis) : null
            );
        }
    }
}