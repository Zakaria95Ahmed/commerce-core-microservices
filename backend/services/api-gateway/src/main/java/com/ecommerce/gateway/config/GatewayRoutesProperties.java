package com.ecommerce.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@ConfigurationProperties(prefix = "app.gateway")
public class GatewayRoutesProperties {

    private long connectTimeoutMs = 5_000L;
    private long readTimeoutMs = 60_000L;
    private List<RouteDefinition> routes = new ArrayList<>();

    public long getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(long connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }

    public long getReadTimeoutMs() {
        return readTimeoutMs;
    }

    public void setReadTimeoutMs(long readTimeoutMs) {
        this.readTimeoutMs = readTimeoutMs;
    }

    public List<RouteDefinition> getRoutes() {
        return routes;
    }

    public void setRoutes(List<RouteDefinition> routes) {
        this.routes = routes == null ? new ArrayList<>() : routes;
    }

    public Optional<RouteDefinition> resolveRoute(String requestPath) {
        if (requestPath == null || requestPath.isBlank()) {
            return Optional.empty();
        }
        for (RouteDefinition route : routes) {
            if (route.matches(requestPath)) {
                return Optional.of(route);
            }
        }
        return Optional.empty();
    }

    public static class RouteDefinition {
        private String id;
        private String pathPrefix = "/";
        private String targetUri;
        private boolean sse;

        public RouteDefinition() {
        }

        public RouteDefinition(String id, String pathPrefix, String targetUri, boolean sse) {
            this.id = id;
            this.pathPrefix = pathPrefix;
            this.targetUri = targetUri;
            this.sse = sse;
        }

        public boolean matches(String requestPath) {
            if (pathPrefix == null || pathPrefix.isBlank() || "/".equals(pathPrefix)) {
                return true;
            }
            String normalizedPrefix = pathPrefix.endsWith("/")
                    ? pathPrefix.substring(0, pathPrefix.length() - 1)
                    : pathPrefix;
            return requestPath.equals(normalizedPrefix) || requestPath.startsWith(normalizedPrefix + "/");
        }

        public String normalizedTargetUri() {
            if (targetUri == null) {
                return "";
            }
            return targetUri.endsWith("/") ? targetUri.substring(0, targetUri.length() - 1) : targetUri;
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getPathPrefix() { return pathPrefix; }
        public void setPathPrefix(String pathPrefix) { this.pathPrefix = pathPrefix; }
        public String getTargetUri() { return targetUri; }
        public void setTargetUri(String targetUri) { this.targetUri = targetUri; }
        public boolean isSse() { return sse; }
        public void setSse(boolean sse) { this.sse = sse; }
    }
}