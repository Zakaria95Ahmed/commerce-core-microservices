package com.ecommerce.gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayProxyIntegrationTest {

    private static HttpServer coreUpstream;
    private static HttpServer notificationUpstream;

    @LocalServerPort
    private int gatewayPort;

    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeAll
    static void startMockUpstreams() throws IOException {
        coreUpstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        coreUpstream.createContext("/api/v1/catalog/products", ex -> {
            String auth = ex.getRequestHeaders().getFirst("Authorization");
            String corr = ex.getRequestHeaders().getFirst("X-Correlation-Id");
            String query = ex.getRequestURI().getQuery();
            String body = "{\"service\":\"core\",\"auth\":\"" + auth + "\",\"corr\":\"" + corr + "\",\"q\":\"" + query + "\"}";
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.getResponseHeaders().add("Set-Cookie", "refresh_token=abc; HttpOnly; Path=/");
            ex.getResponseHeaders().add("Set-Cookie", "XSRF-TOKEN=xyz; Path=/");
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        });
        coreUpstream.start();

        notificationUpstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        notificationUpstream.createContext("/api/v1/admin/notifications/stream", ex -> {
            ex.getResponseHeaders().add("Content-Type", "text/event-stream;charset=UTF-8");
            ex.sendResponseHeaders(200, 0);
            try (OutputStream os = ex.getResponseBody()) {
                os.write("event: connected\ndata: {\"status\":\"CONNECTED\"}\n\n".getBytes(StandardCharsets.UTF_8));
                os.flush();
            }
        });
        notificationUpstream.start();
    }

    @AfterAll
    static void stopMockUpstreams() {
        if (coreUpstream != null) coreUpstream.stop(0);
        if (notificationUpstream != null) notificationUpstream.stop(0);
    }

    @DynamicPropertySource
    static void registerUpstreams(DynamicPropertyRegistry registry) {
        registry.add("CORE_PLATFORM_URL", () -> "http://127.0.0.1:" + coreUpstream.getAddress().getPort());
        registry.add("NOTIFICATION_SERVICE_URL", () -> "http://127.0.0.1:" + notificationUpstream.getAddress().getPort());
        registry.add("REPORTING_SERVICE_URL", () -> "http://127.0.0.1:1"); // unreachable port to test 502 + Circuit Breaker
    }

    @Test
    void routesCoreRequestsPreservingHeadersMultiSetCookieAndCorrelationId() throws Exception {
        HttpRequest req = HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + gatewayPort + "/api/v1/catalog/products?page=0&size=5"))
                .header("Authorization", "Bearer test-jwt-123")
                .GET()
                .build();

        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertThat(res.statusCode()).isEqualTo(200);
        assertThat(res.headers().firstValue("X-Gateway-Route")).contains("core-platform");
        assertThat(res.headers().firstValue("X-Circuit-State")).contains("CLOSED");
        String corrId = res.headers().firstValue("X-Correlation-Id").orElse("");
        assertThat(corrId).isNotBlank();
        assertThat(res.body()).contains("\"service\":\"core\"");
        assertThat(res.body()).contains("\"auth\":\"Bearer test-jwt-123\"");
        assertThat(res.body()).contains("\"corr\":\"" + corrId + "\"");

        List<String> cookies = res.headers().allValues("Set-Cookie");
        assertThat(cookies).hasSize(2);
    }

    @Test
    void routesNotificationSseStreamToNotificationUpstream() throws Exception {
        HttpRequest req = HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + gatewayPort + "/api/v1/admin/notifications/stream"))
                .GET()
                .build();

        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertThat(res.statusCode()).isEqualTo(200);
        assertThat(res.headers().firstValue("X-Gateway-Route")).contains("notification-sse");
        assertThat(res.headers().firstValue("Content-Type").orElse("")).startsWith("text/event-stream");
        assertThat(res.body()).contains("event: connected");
    }

    @Test
    void returns502ThenTripsCircuitBreakerTo503AfterThreshold() throws Exception {
        HttpRequest req = HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + gatewayPort + "/api/v1/admin/reports/summary"))
                .GET()
                .build();

        // First 3 failures return 502 Bad Gateway and trip the circuit breaker
        for (int i = 0; i < 3; i++) {
            HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
            assertThat(res.statusCode()).isEqualTo(502);
            assertThat(res.body()).contains("UPSTREAM_UNAVAILABLE");
        }

        // 4th request fast-fails immediately with 503 CIRCUIT_OPEN
        HttpResponse<String> openRes = client.send(req, HttpResponse.BodyHandlers.ofString());
        assertThat(openRes.statusCode()).isEqualTo(503);
        assertThat(openRes.headers().firstValue("X-Circuit-State")).contains("OPEN");
        assertThat(openRes.body()).contains("CIRCUIT_OPEN");

        // Circuits diagnostic endpoint reflects OPEN state
        HttpRequest circuitsReq = HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + gatewayPort + "/api/v1/gateway/circuits"))
                .GET()
                .build();
        HttpResponse<String> circuitsRes = client.send(circuitsReq, HttpResponse.BodyHandlers.ofString());
        assertThat(circuitsRes.statusCode()).isEqualTo(200);
        assertThat(circuitsRes.body()).contains("\"reporting-service\"").contains("\"state\":\"OPEN\"");
    }

    @Test
    void exposesGatewayRoutesDiagnosticEndpoint() throws Exception {
        HttpRequest req = HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + gatewayPort + "/api/v1/gateway/routes"))
                .GET()
                .build();

        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertThat(res.statusCode()).isEqualTo(200);
        assertThat(res.body()).contains("notification-sse");
        assertThat(res.body()).contains("core-platform");
    }
}