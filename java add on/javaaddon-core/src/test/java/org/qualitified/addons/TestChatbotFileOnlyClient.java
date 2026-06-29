package org.qualitified.addons;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TestChatbotFileOnlyClient {

    @Test
    public void shouldLoadFileAndAsk() throws Exception {
        try (MockChatbotServer mock = new MockChatbotServer()) {
            ChatbotFileOnlyClient client = new ChatbotFileOnlyClient(mock.getBaseUrl());
            byte[] fileBytes = MockChatbotServer.readClasspathResource("test_sample.txt");

            LoadFileResult loadResult = client.loadFile("test_sample.txt", "text/plain", fileBytes);
            assertEquals("test_sample.txt", loadResult.filename);
            assertEquals(1, loadResult.chunks_loaded);

            AskResult askResult = client.ask("What is the refund policy?");
            assertEquals("Returns are allowed within 30 days.", askResult.answer);
            assertEquals("What is the refund policy?", mock.getLastQuestion());
            assertEquals(1, mock.getLoadFileCalls());
            assertEquals(1, mock.getAskCalls());
        }
    }

    @Test
    public void shouldBuildMultipartBodyWithFileField() throws Exception {
        byte[] body = ChatbotFileOnlyClient.buildMultipartBody("abc", "doc.pdf", "application/pdf",
                new byte[] { 1, 2, 3 });
        String text = new String(body);
        assertTrue(text.contains("name=\"file\""));
        assertTrue(text.contains("filename=\"doc.pdf\""));
        assertTrue(text.contains("Content-Type: application/pdf"));
    }

    @Test(expected = ChatbotClientException.class)
    public void shouldFailOnHttpError() throws Exception {
        try (MockChatbotServer mock = new MockChatbotServer()) {
            ChatbotFileOnlyClient client = new ChatbotFileOnlyClient(mock.getBaseUrl() + "/missing");
            client.loadFile("test.txt", "text/plain", "hello".getBytes());
        }
    }
}
