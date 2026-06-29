package org.qualitified.addons;

/**
 * Raised when the file-only chatbot HTTP API returns an error or an invalid response.
 */
public class ChatbotClientException extends Exception {

    private static final long serialVersionUID = 1L;

    private final int statusCode;

    public ChatbotClientException(String message) {
        super(message);
        this.statusCode = -1;
    }

    public ChatbotClientException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = -1;
    }

    public ChatbotClientException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
