package com.ecommerce.gateway.web;

import com.ecommerce.gateway.config.GatewayRoutesProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
public class GatewayMetaController {

    private final GatewayRoutesProperties properties;

    public GatewayMetaController(GatewayRoutesProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/api/v1/gateway/routes")
    public GatewayRoutesResponse inspectRoutes() {
        List<RouteView> routeViews = properties.getRoutes().stream()
                .map(r -> new RouteView(
                        r.getId(),
                        r.getPathPrefix(),
                        r.normalizedTargetUri(),
                        r.isSse()
                ))
                .toList();

        return new GatewayRoutesResponse(
                "ecommerce-api-gateway",
                "Strangler-Fig Microservices Evolution",
                Instant.now().toString(),
                routeViews
        );
    }

    public record RouteView(String id, String pathPrefix, String targetUri, boolean sse) {
    }

    public record GatewayRoutesResponse(
            String gateway,
            String pattern,
            String timestamp,
            List<RouteView> routes
    ) {
    }
}