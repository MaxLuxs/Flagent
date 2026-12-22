package com.flagent.openfeature;

import com.sun.net.httpserver.HttpServer;
import dev.openfeature.sdk.Client;
import dev.openfeature.sdk.ImmutableContext;
import dev.openfeature.sdk.OpenFeatureAPI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlagentProviderTest {

    private HttpServer server;
    private String baseUrl;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/evaluation", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String response;
            int status = 200;
            if (body.contains("\"flagKey\":\"missing\"")) {
                status = 404;
                response = "{\"message\":\"not found\"}";
            } else if (body.contains("\"flagKey\":\"new_checkout\"")) {
                response = "{\"flagKey\":\"new_checkout\",\"variantKey\":\"on\",\"variantAttachment\":{\"value\":\"yes\"}}";
            } else {
                response = "{\"flagKey\":\"off_flag\"}";
            }
            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
        OpenFeatureAPI.getInstance().shutdown();
    }

    @Test
    void resolvesBooleanFromVariant() {
        OpenFeatureAPI api = OpenFeatureAPI.getInstance();
        api.setProviderAndWait(new FlagentProvider(baseUrl));
        Client client = api.getClient();
        ImmutableContext ctx = new ImmutableContext("user-1");

        assertTrue(client.getBooleanValue("new_checkout", false, ctx));
        assertFalse(client.getBooleanValue("off_flag", false, ctx));
        assertFalse(client.getBooleanValue("missing", false, ctx));
        assertEquals("Flagent", api.getProviderMetadata().getName());
    }
}
