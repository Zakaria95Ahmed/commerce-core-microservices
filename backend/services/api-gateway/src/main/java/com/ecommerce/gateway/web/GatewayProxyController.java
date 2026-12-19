package com.ecommerce.gateway.web;

import com.ecommerce.gateway.config.GatewayRoutesProperties;
import com.ecommerce.gateway.config.GatewayRoutesProperties.RouteDefinition;
import com.ecommerce.gateway.filter.CorrelationIdFilter;
import com.ecommerce.gateway.resilience.RouteCircuitBreakerRegistry;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;

@RestController
public class GatewayProxyController {

    private static final Logger log = LoggerFactory.getLogger(GatewayProxyController.class);

    private static final long IN_MEMORY_BODY_THRESHOLD_BYTES = 10L * 1024L * 1024L; // 10 MB

    private static final Set<String> RESTRICTED_REQUEST_HEADERS = Set.of(
            "host", "connection", "keep-alive", "proxy-authenticate", "proxy-authorization",
            "te", "trailer", "transfer-encoding", "upgrade", "content-length", "expect"
    );

    private static final Set<String> HOP_BY_HOP_RESPONSE_HEADERS = Set.of(
            "connection", "keep-alive", "proxy-authenticate", "proxy-authorization",
            "te", "trailer", "transfer-encoding", "upgrade"
    );

    private final GatewayRoutesProperties properties;
    private final RouteCircuitBreakerRegistry circuitBreaker;
    private final HttpClient httpClient;

    public GatewayProxyController(
            GatewayRoutesProperties properties,
            RouteCircuitBreakerRegistry circuitBreaker
    ) {
        this.properties = properties;
        this.circuitBreaker = circuitBreaker;
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()))
                .followRedirects(HttpClient.Redirect.NEVER)
                .executor(Executors.newVirtualThreadPerTaskExecutor())
                .build();
    }

    @RequestMapping({
            "/api/**",
            "/media/**",
            "/v3/api-docs",
            "/v3/api-docs/**",
            "/swagger-ui.html",
            "/swagger-ui/**"
    })
    public StreamingResponseBody proxy(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = request.getRequestURI();
        RouteDefinition route = properties.resolveRoute(path).orElse(null);
        if (route == null) {
            writeProblem(response, HttpStatus.NOT_FOUND, "ROUTE_NOT_FOUND", "No upstream route matched " + path);
            return null;
        }

        String correlationId = String.valueOf(request.getAttribute(CorrelationIdFilter.CORRELATION_ATTR));
        if (!circuitBreaker.allowRequest(route.getId())) {
            response.setHeader("X-Gateway-Route", route.getId());
            response.setHeader("X-Circuit-State", "OPEN");
            response.setHeader(CorrelationIdFilter.CORRELATION_HEADER, correlationId);
            writeProblem(response, HttpStatus.SERVICE_UNAVAILABLE, "CIRCUIT_OPEN",
                    "Circuit breaker is OPEN for upstream route '" + route.getId() + "'; fast-failing request.");
            return null;
        }

        URI targetUri = buildTargetUri(route, path, request.getQueryString());

        HttpRequest.Builder upstreamBuilder = HttpRequest.newBuilder(targetUri)
                .method(request.getMethod(), buildBodyPublisher(request));

        if (!route.isSse()) {
            upstreamBuilder.timeout(Duration.ofMillis(properties.getReadTimeoutMs()));
        } else {
            upstreamBuilder.timeout(Duration.ofHours(1));
        }

        copyRequestHeaders(request, upstreamBuilder, correlationId, route.getId());

        HttpResponse<InputStream> upstreamResponse;
        try {
            upstreamResponse = httpClient.send(upstreamBuilder.build(), HttpResponse.BodyHandlers.ofInputStream());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            circuitBreaker.recordFailure(route.getId());
            response.setHeader("X-Circuit-State", circuitBreaker.currentState(route.getId()).name());
            writeProblem(response, HttpStatus.GATEWAY_TIMEOUT, "UPSTREAM_INTERRUPTED",
                    "Upstream request interrupted for route " + route.getId());
            return null;
        } catch (IOException ex) {
            circuitBreaker.recordFailure(route.getId());
            log.warn("[Gateway] Route '{}' -> {} failed: {}", route.getId(), targetUri, ex.getMessage());
            response.setHeader("X-Gateway-Route", route.getId());
            response.setHeader("X-Circuit-State", circuitBreaker.currentState(route.getId()).name());
            response.setHeader(CorrelationIdFilter.CORRELATION_HEADER, correlationId);
            writeProblem(response, HttpStatus.BAD_GATEWAY, "UPSTREAM_UNAVAILABLE",
                    "Upstream service '" + route.getId() + "' is unavailable");
            return null;
        }

        if (upstreamResponse.statusCode() >= 502 && upstreamResponse.statusCode() <= 504) {
            circuitBreaker.recordFailure(route.getId());
        } else {
            circuitBreaker.recordSuccess(route.getId());
        }

        String upstreamContentType = upstreamResponse.headers().firstValue("content-type").orElse("");
        boolean isSseStream = route.isSse()
                || upstreamContentType.toLowerCase(Locale.ROOT).startsWith(MediaType.TEXT_EVENT_STREAM_VALUE);

        response.setStatus(upstreamResponse.statusCode());
        copyResponseHeaders(upstreamResponse, response, isSseStream, route.getId(), correlationId,
                circuitBreaker.currentState(route.getId()).name());

        if (isSseStream) {
            response.setHeader("Cache-Control", "no-cache");
            response.setHeader("X-Accel-Buffering", "no");
        }

        InputStream upstreamBody = upstreamResponse.body();
        return outputStream -> {
            try (InputStream in = upstreamBody) {
                byte[] buffer = new byte[isSseStream ? 2048 : 16_384];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, read);
                    if (isSseStream) {
                        outputStream.flush();
                    }
                }
                outputStream.flush();
            } catch (IOException clientDisconnected) {
                log.debug("[Gateway] Downstream stream closed for route '{}': {}", route.getId(), clientDisconnected.getMessage());
            }
        };
    }

    private static URI buildTargetUri(RouteDefinition route, String path, String queryString) {
        StringBuilder sb = new StringBuilder(route.normalizedTargetUri()).append(path);
        if (queryString != null && !queryString.isBlank()) {
            sb.append('?').append(queryString);
        }
        return URI.create(sb.toString());
    }

    private static HttpRequest.BodyPublisher buildBodyPublisher(HttpServletRequest request) throws IOException {
        String method = request.getMethod().toUpperCase(Locale.ROOT);
        if ("GET".equals(method) || "HEAD".equals(method) || "OPTIONS".equals(method)) {
            return HttpRequest.BodyPublishers.noBody();
        }
        long contentLength = request.getContentLengthLong();
        if (contentLength == 0) {
            return HttpRequest.BodyPublishers.noBody();
        }
        if (contentLength > 0 && contentLength <= IN_MEMORY_BODY_THRESHOLD_BYTES) {
            byte[] bytes = request.getInputStream().readAllBytes();
            return bytes.length == 0
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofByteArray(bytes);
        }
        return HttpRequest.BodyPublishers.ofInputStream(() -> {
            try {
                return request.getInputStream();
            } catch (IOException e) {
                throw new IllegalStateException("Failed to open downstream request body stream", e);
            }
        });
    }

    private static void copyRequestHeaders(
            HttpServletRequest request,
            HttpRequest.Builder builder,
            String correlationId,
            String routeId
    ) {
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames != null && headerNames.hasMoreElements()) {
            String name = headerNames.nextElement();
            if (RESTRICTED_REQUEST_HEADERS.contains(name.toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (CorrelationIdFilter.CORRELATION_HEADER.equalsIgnoreCase(name)) {
                continue;
            }
            Enumeration<String> values = request.getHeaders(name);
            while (values.hasMoreElements()) {
                builder.header(name, values.nextElement());
            }
        }

        builder.header(CorrelationIdFilter.CORRELATION_HEADER, correlationId);
        builder.header("X-Gateway-Route", routeId);
        builder.header("X-Forwarded-Proto", request.getScheme());
        builder.header("X-Forwarded-Port", String.valueOf(request.getServerPort()));
        String incomingHost = request.getHeader("Host");
        if (incomingHost != null && !incomingHost.isBlank()) {
            builder.header("X-Forwarded-Host", incomingHost);
        }
        String remoteAddr = request.getRemoteAddr();
        if (remoteAddr != null && !remoteAddr.isBlank()) {
            String existingXff = request.getHeader("X-Forwarded-For");
            builder.header("X-Forwarded-For", existingXff == null ? remoteAddr : existingXff + ", " + remoteAddr);
        }
    }

    private static void copyResponseHeaders(
            HttpResponse<InputStream> upstream,
            HttpServletResponse downstream,
            boolean isSseStream,
            String routeId,
            String correlationId,
            String circuitState
    ) {
        for (Map.Entry<String, List<String>> entry : upstream.headers().map().entrySet()) {
            String name = entry.getKey();
            String lower = name.toLowerCase(Locale.ROOT);
            if (HOP_BY_HOP_RESPONSE_HEADERS.contains(lower)) {
                continue;
            }
            if (isSseStream && "content-length".equals(lower)) {
                continue;
            }
            if (CorrelationIdFilter.CORRELATION_HEADER.equalsIgnoreCase(name)
                    || "x-gateway-route".equals(lower)
                    || "x-circuit-state".equals(lower)) {
                continue;
            }
            for (String value : entry.getValue()) {
                downstream.addHeader(name, value);
            }
        }
        downstream.setHeader("X-Gateway-Route", routeId);
        downstream.setHeader("X-Circuit-State", circuitState);
        downstream.setHeader(CorrelationIdFilter.CORRELATION_HEADER, correlationId);
    }

    private static void writeProblem(HttpServletResponse response, HttpStatus status, String code, String detail) throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(status.getReasonPhrase());
        problem.setProperty("code", code);
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        String json = "{\"status\":" + status.value()
                + ",\"code\":\"" + code + "\""
                + ",\"title\":\"" + status.getReasonPhrase() + "\""
                + ",\"detail\":\"" + detail.replace("\"", "'") + "\"}";
        response.getWriter().write(json);
    }
}