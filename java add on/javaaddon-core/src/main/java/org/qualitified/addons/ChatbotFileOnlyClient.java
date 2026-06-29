package org.qualitified.addons;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * HTTP client for the file-only RAG API ({@code api_file_only.py}).
 */
public class ChatbotFileOnlyClient {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final int CONNECT_TIMEOUT_MS = 30_000;

    private static final int READ_TIMEOUT_MS = 120_000;

    private final String baseUrl;

    public ChatbotFileOnlyClient(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("Chatbot base URL is required");
        }
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public LoadFileResult loadFile(String filename, String contentType, byte[] fileBytes)
            throws ChatbotClientException, IOException {
        if (filename == null || filename.isBlank()) {
            throw new IllegalArgumentException("Filename is required");
        }
        if (fileBytes == null || fileBytes.length == 0) {
            throw new IllegalArgumentException("File content is empty");
        }

        String boundary = "JavaBoundary" + UUID.randomUUID().toString().replace("-", "");
        if (contentType == null || contentType.isBlank()) {
            contentType = "application/octet-stream";
        }

        byte[] body = buildMultipartBody(boundary, filename, contentType, fileBytes);
        HttpURLConnection connection = openConnection(baseUrl + "/load-file", "POST");
        connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

        try (OutputStream output = connection.getOutputStream()) {
            output.write(body);
        }

        return readJsonResponse(connection, LoadFileResult.class, "load-file");
    }

    public AskResult ask(String question) throws ChatbotClientException, IOException {
        return ask(question, 4);
    }

    public AskResult ask(String question, int topK) throws ChatbotClientException, IOException {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("Question is required");
        }

        String jsonBody = "{\"question\":\"" + escapeJson(question) + "\",\"top_k\":" + topK + "}";
        HttpURLConnection connection = openConnection(baseUrl + "/ask", "POST");
        connection.setRequestProperty("Content-Type", "application/json");

        try (OutputStream output = connection.getOutputStream()) {
            output.write(jsonBody.getBytes(StandardCharsets.UTF_8));
        }

        return readJsonResponse(connection, AskResult.class, "ask");
    }

    private HttpURLConnection openConnection(String url, String method) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestMethod(method);
        connection.setDoOutput(true);
        connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(READ_TIMEOUT_MS);
        return connection;
    }

    private <T> T readJsonResponse(HttpURLConnection connection, Class<T> type, String step)
            throws ChatbotClientException, IOException {
        int status = connection.getResponseCode();
        String responseBody = readResponse(status >= 400 ? connection.getErrorStream() : connection.getInputStream());
        connection.disconnect();

        if (status < 200 || status >= 300) {
            throw new ChatbotClientException(status, "Chatbot " + step + " failed (" + status + "): " + responseBody);
        }

        try {
            return MAPPER.readValue(responseBody, type);
        } catch (IOException e) {
            throw new ChatbotClientException("Invalid chatbot " + step + " response: " + responseBody, e);
        }
    }

    static String escapeJson(String value) {
        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
    }

    static byte[] buildMultipartBody(String boundary, String filename, String contentType, byte[] fileBytes)
            throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        writeUtf8(output, "--" + boundary + "\r\n");
        writeUtf8(output, "Content-Disposition: form-data; name=\"file\"; filename=\"" + filename + "\"\r\n");
        writeUtf8(output, "Content-Type: " + contentType + "\r\n");
        writeUtf8(output, "\r\n");
        output.write(fileBytes);
        writeUtf8(output, "\r\n");
        writeUtf8(output, "--" + boundary + "--\r\n");
        return output.toByteArray();
    }

    private static void writeUtf8(ByteArrayOutputStream output, String value) throws IOException {
        output.write(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String readResponse(InputStream input) throws IOException {
        if (input == null) {
            return "";
        }
        try (InputStream stream = input) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
