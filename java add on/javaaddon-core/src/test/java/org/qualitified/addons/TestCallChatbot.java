package org.qualitified.addons;

import static org.junit.Assert.assertEquals;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import jakarta.inject.Inject;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.nuxeo.ecm.automation.AutomationService;
import org.nuxeo.ecm.automation.OperationContext;
import org.nuxeo.ecm.automation.OperationException;
import org.nuxeo.ecm.automation.test.AutomationFeature;
import org.nuxeo.ecm.core.api.CoreSession;
import org.nuxeo.ecm.core.api.DocumentModel;
import org.nuxeo.ecm.core.test.DefaultRepositoryInit;
import org.nuxeo.ecm.core.test.annotations.Granularity;
import org.nuxeo.ecm.core.test.annotations.RepositoryConfig;
import org.nuxeo.ecm.core.api.impl.blob.StringBlob;
import org.nuxeo.runtime.api.Framework;
import org.nuxeo.runtime.test.runner.Deploy;
import org.nuxeo.runtime.test.runner.Features;
import org.nuxeo.runtime.test.runner.FeaturesRunner;

@RunWith(FeaturesRunner.class)
@Features(AutomationFeature.class)
@RepositoryConfig(init = DefaultRepositoryInit.class, cleanup = Granularity.METHOD)
@Deploy("org.qualitified.addons.javaaddon-core")
public class TestCallChatbot {

    @Inject
    protected CoreSession session;

    @Inject
    protected AutomationService automationService;

    private MockChatbotServer mockServer;

    private String previousChatbotUrl;

    @Before
    public void setUp() throws Exception {
        mockServer = new MockChatbotServer();
        previousChatbotUrl = Framework.getProperty(CallChatbot.CHATBOT_URL_PROPERTY);
        Framework.getProperties().setProperty(CallChatbot.CHATBOT_URL_PROPERTY, mockServer.getBaseUrl());
    }

    @After
    public void tearDown() {
        if (mockServer != null) {
            mockServer.close();
        }
        if (previousChatbotUrl == null) {
            Framework.getProperties().remove(CallChatbot.CHATBOT_URL_PROPERTY);
        } else {
            Framework.getProperties().setProperty(CallChatbot.CHATBOT_URL_PROPERTY, previousChatbotUrl);
        }
    }

    @Test
    public void shouldCallChatbotOnDocumentFile() throws Exception {
        DocumentModel doc = session.createDocumentModel("/", "policy", "File");
        doc.setPropertyValue("dc:title", "Refund policy");
        String content = new String(MockChatbotServer.readClasspathResource("test_sample.txt"),
                StandardCharsets.UTF_8);
        StringBlob blob = new StringBlob(content, "text/plain");
        blob.setFilename("test_sample.txt");
        doc.setPropertyValue("file:content", blob);
        doc = session.createDocument(doc);
        session.save();

        OperationContext ctx = new OperationContext(session);
        ctx.setInput(doc);
        Map<String, Object> params = new HashMap<>();
        params.put("question", "What is the refund policy?");

        String answer = (String) automationService.run(ctx, CallChatbot.ID, params);

        assertEquals("Returns are allowed within 30 days.", answer);
        assertEquals(1, mockServer.getLoadFileCalls());
        assertEquals(1, mockServer.getAskCalls());
        assertEquals("What is the refund policy?", mockServer.getLastQuestion());
    }

    @Test(expected = OperationException.class)
    public void shouldFailWhenDocumentHasNoFile() throws Exception {
        DocumentModel doc = session.createDocumentModel("/", "empty", "File");
        doc.setPropertyValue("dc:title", "Empty");
        doc = session.createDocument(doc);
        session.save();

        OperationContext ctx = new OperationContext(session);
        ctx.setInput(doc);
        Map<String, Object> params = new HashMap<>();
        params.put("question", "Any question?");

        automationService.run(ctx, CallChatbot.ID, params);
    }
}
