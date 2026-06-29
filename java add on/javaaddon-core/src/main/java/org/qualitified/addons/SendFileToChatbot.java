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

@Operation(id = SendFileToChatbot.ID, category = Constants.CAT_DOCUMENT, label = "Send File to Chatbot", description = "Send the document file to the chatbot without asking a question.")
public class SendFileToChatbot {

    public static final String ID = "Document.SendFileToChatbot";

    @Param(name = "xpath", required = false)
    protected String xpath = "file:content";

    @OperationMethod
    public String run(DocumentModel doc) throws OperationException {
        Blob blob = (Blob) doc.getPropertyValue(xpath);
        if (blob == null) {
            throw new OperationException("Le document n'a pas de blob à " + xpath);
        }

        String baseUrl = Framework.getProperty(CallChatbot.CHATBOT_URL_PROPERTY, CallChatbot.DEFAULT_CHATBOT_URL);
        ChatbotFileOnlyClient client = new ChatbotFileOnlyClient(baseUrl);

        try (InputStream in = blob.getStream()) {
            byte[] fileBytes = in.readAllBytes();

            String filename = blob.getFilename();
            if (filename == null || filename.isBlank()) {
                filename = doc.getTitle() + ".bin";
            }

            String contentType = blob.getMimeType();
            LoadFileResult result = client.loadFile(filename, contentType, fileBytes);

            String loadedFilename = result.filename != null && !result.filename.isBlank() ? result.filename : filename;
            int chunks = result.chunks_loaded > 0 ? result.chunks_loaded : 0;
            return String.format("File sent to chatbot: %s (%d chunk%s)", loadedFilename, chunks,
                    chunks == 1 ? "" : "s");
        } catch (ChatbotClientException | IOException e) {
            throw new OperationException("Erreur lors de l'envoi du fichier au chatbot", e);
        }
    }
}
