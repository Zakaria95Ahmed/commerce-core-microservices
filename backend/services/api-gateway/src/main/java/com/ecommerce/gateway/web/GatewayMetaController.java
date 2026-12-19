package com.ecommerce.gateway.web;

import com.ecommerce.gateway.config.GatewayRoutesProperties;
import com.ecommerce.gateway.resilience.RouteCircuitBreakerRegistry;
import com.ecommerce.gateway.resilience.RouteCircuitBreakerRegistry.CircuitSnapshot;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
public class GatewayMetaController {

    private final GatewayRoutesProperties properties;
    private final RouteCircuitBreakerRegistry circuitBreaker;

    public GatewayMetaController(
            GatewayRoutesProperties properties,
            RouteCircuitBreakerRegistry circuitBreaker
    ) {
        this.properties = properties;
        this.circuitBreaker = circuitBreaker;
    }

    @GetMapping("/api/v1/gateway/routes")
    public GatewayRoutesResponse inspectRoutes() {
        List<RouteView> routeViews = properties.getRoutes().stream()
                .map(r -> new RouteView(
                        r.getId(),
                        r.getPathPrefix(),
                        r.normalizedTargetUri(),
                        r.isSse(),
                        circuitBreaker.currentState(r.getId()).name()
                ))
                .toList();

        return new GatewayRoutesResponse(
                "ecommerce-api-gateway",
                "Strangler-Fig Microservices Evolution",
                Instant.now().toString(),
                routeViews
        );
    }

    @GetMapping("/api/v1/gateway/circuits")
    public Map<String, CircuitSnapshot> inspectCircuits() {
        return circuitBreaker.snapshotAll();
    }

    public record RouteView(String id, String pathPrefix, String targetUri, boolean sse, String circuitState) {
    }

    public record GatewayRoutesResponse(
            String gateway,
            String pattern,
            String timestamp,
            List<RouteView> routes
    ) {
    }
}