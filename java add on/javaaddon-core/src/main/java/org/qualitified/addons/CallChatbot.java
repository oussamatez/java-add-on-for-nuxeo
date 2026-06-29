package org.qualitified.addons;

import java.io.IOException;
import java.io.InputStream;

import org.nuxeo.ecm.automation.OperationException;
import org.nuxeo.ecm.automation.core.Constants;
import org.nuxeo.ecm.automation.core.annotations.Operation;
import org.nuxeo.ecm.automation.core.annotations.OperationMethod;
import org.nuxeo.ecm.automation.core.annotations.Param;
import org.nuxeo.ecm.core.api.Blob;
import org.nuxeo.ecm.core.api.DocumentModel;
import org.nuxeo.runtime.api.Framework;

@Operation(id = CallChatbot.ID, category = Constants.CAT_DOCUMENT, label = "Call Chatbot", description = "Send the document file to the chatbot and return the answer.")
public class CallChatbot {

    public static final String ID = "Document.CallChatbot";

    public static final String CHATBOT_URL_PROPERTY = "chatbot.url";

    public static final String DEFAULT_CHATBOT_URL = "http://localhost:8002";

    @Param(name = "question", required = true)
    protected String question;

    @Param(name = "xpath", required = false)
    protected String xpath = "file:content";

    @OperationMethod
    public String run(DocumentModel doc) throws OperationException {
        Blob blob = (Blob) doc.getPropertyValue(xpath);
        if (blob == null) {
            throw new OperationException("Le document n'a pas de blob à " + xpath);
        }

        String baseUrl = Framework.getProperty(CHATBOT_URL_PROPERTY, DEFAULT_CHATBOT_URL);
        ChatbotFileOnlyClient client = new ChatbotFileOnlyClient(baseUrl);

        try (InputStream in = blob.getStream()) {
            byte[] fileBytes = in.readAllBytes();

            String filename = blob.getFilename();
            if (filename == null || filename.isBlank()) {
                filename = doc.getTitle() + ".bin";
            }

            String contentType = blob.getMimeType();
            client.loadFile(filename, contentType, fileBytes);

            AskResult result = client.ask(question);
            if (result.answer == null || result.answer.isBlank()) {
                throw new OperationException("Le chatbot n'a pas renvoyé de réponse");
            }
            return result.answer;
        } catch (ChatbotClientException | IOException e) {
            throw new OperationException("Erreur lors de l'appel au chatbot", e);
        }
    }
}
