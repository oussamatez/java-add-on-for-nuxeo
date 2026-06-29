package org.qualitified.addons;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Minimal HTTP server that mimics {@code api_file_only.py} for unit tests.
 */
public final class MockChatbotServer implements AutoCloseable {

    private final HttpServer server;

    private int loadFileCalls;

    private int askCalls;

    private String lastQuestion;

    public MockChatbotServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/load-file", this::handleLoadFile);
        server.createContext("/ask", this::handleAsk);
        server.start();
    }

    public String getBaseUrl() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    public int getLoadFileCalls() {
        return loadFileCalls;
    }

    public int getAskCalls() {
        return askCalls;
    }

    public String getLastQuestion() {
        return lastQuestion;
    }

    private void handleLoadFile(HttpExchange exchange) throws IOException {
        loadFileCalls++;
        if (!"POST".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "{\"detail\":\"Method not allowed\"}");
            return;
        }
        respond(exchange, 200,
                "{\"filename\":\"test_sample.txt\",\"chunks_loaded\":1,\"message\":\"Loaded 1 chunk(s)\"}");
    }

    private void handleAsk(HttpExchange exchange) throws IOException {
        askCalls++;
        if (!"POST".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "{\"detail\":\"Method not allowed\"}");
            return;
        }

        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        int questionStart = body.indexOf("\"question\"");
        int valueStart = body.indexOf(':', questionStart) + 1;
        int quoteStart = body.indexOf('"', valueStart) + 1;
        int quoteEnd = body.indexOf('"', quoteStart);
        lastQuestion = body.substring(quoteStart, quoteEnd);

        respond(exchange, 200,
                "{\"answer\":\"Returns are allowed within 30 days.\",\"filename\":\"test_sample.txt\",\"sources\":[\"chunk\"]}");
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }

    public static byte[] readClasspathResource(String path) throws IOException {
        try (InputStream in = MockChatbotServer.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("Missing test resource: " + path);
            }
            return in.readAllBytes();
        }
    }
}
