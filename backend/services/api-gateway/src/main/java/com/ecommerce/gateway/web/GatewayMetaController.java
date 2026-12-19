package com.ecommerce.gateway.web;

import com.ecommerce.gateway.config.GatewayRoutesProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
public class GatewayMetaController {

    private final GatewayRoutesProperties properties;

    public GatewayMetaController(GatewayRoutesProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/api/v1/gateway/routes")
    public Map<String, Object> inspectRoutes() {
        List> routeViews = properties.getRoutes().stream()
                .map(r -> Map.<String, Object>of(
                        "id", r.getId(),
                        "pathPrefix", r.getPathPrefix(),
                        "targetUri", r.normalizedTargetUri(),
                        "sse", r.isSse()
                ))
                .toList();

        return Map.of(
                "gateway", "ecommerce-api-gateway",
                "pattern", "Strangler-Fig Microservices Evolution",
                "timestamp", Instant.now().toString(),
                "routes", routeViews
        );
    }
}