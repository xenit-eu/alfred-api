package eu.xenit.alfred.api.rest.v1.nodes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.exceptions.FileExistsException;
import jakarta.transaction.UserTransaction;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.alfresco.repo.security.permissions.AccessDeniedException;
import org.alfresco.repo.transaction.RetryingTransactionHelper;
import org.alfresco.service.cmr.repository.InvalidNodeRefException;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.extensions.webscripts.WebScriptResponse;

class NodeResponsesTest {

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final UserTransaction transaction = mock(UserTransaction.class);

    @Test
    void accessDeniedIsA403AndRollsBackTheTransaction() throws Exception {
        WebScriptResponse res = response();

        try (MockedStatic<RetryingTransactionHelper> helper = mockStatic(RetryingTransactionHelper.class)) {
            helper.when(RetryingTransactionHelper::getActiveUserTransaction).thenReturn(transaction);
            NodeResponses.handleExceptions(res, () -> {
                throw new AccessDeniedException("denied");
            });
        }

        verify(transaction).setRollbackOnly();
        verify(res).setStatus(403);
        verify(res).setContentType("text/plain;charset=UTF-8");
        assertEquals("Not authorised to execute this operation", out.toString(StandardCharsets.UTF_8));
    }

    @Test
    void fileExistsIsA400WithTheExceptionTextAndRollsBackTheTransaction() throws Exception {
        WebScriptResponse res = response();
        FileExistsException exists = new FileExistsException(null,
                new NodeRef("workspace://SpacesStore/00000000-0000-0000-0000-000000000001"), "Україна.txt");

        try (MockedStatic<RetryingTransactionHelper> helper = mockStatic(RetryingTransactionHelper.class)) {
            helper.when(RetryingTransactionHelper::getActiveUserTransaction).thenReturn(transaction);
            NodeResponses.handleExceptions(res, () -> {
                throw exists;
            });
        }

        verify(transaction).setRollbackOnly();
        verify(res).setStatus(400);
        assertEquals(exists.toString(), out.toString(StandardCharsets.UTF_8));
    }

    @Test
    void otherExceptionsPropagateWithoutAResponse() throws Exception {
        WebScriptResponse res = response();

        try (MockedStatic<RetryingTransactionHelper> helper = mockStatic(RetryingTransactionHelper.class)) {
            helper.when(RetryingTransactionHelper::getActiveUserTransaction).thenReturn(transaction);
            assertThrows(IllegalStateException.class, () -> NodeResponses.handleExceptions(res, () -> {
                throw new IllegalStateException("unexpected");
            }));
        }

        // The web script container rolls the transaction back for an exception it sees.
        verify(transaction, never()).setRollbackOnly();
        verifyNoInteractions(res);
    }

    @Test
    void accessDeniedOutsideATransactionIsStillA403() throws IOException {
        WebScriptResponse res = response();

        NodeResponses.handleExceptions(res, () -> {
            throw new AccessDeniedException("denied");
        });

        verify(res).setStatus(403);
    }

    @Test
    void theNodeRefOverloadAnswersAMissingNodeWithA404() throws Exception {
        WebScriptResponse res = response();
        NodeRef nodeRef = new NodeRef("workspace://SpacesStore/00000000-0000-0000-0000-000000000000");

        try (MockedStatic<RetryingTransactionHelper> helper = mockStatic(RetryingTransactionHelper.class)) {
            helper.when(RetryingTransactionHelper::getActiveUserTransaction).thenReturn(transaction);
            NodeResponses.handleExceptions(res, nodeRef, () -> {
                throw new InvalidNodeRefException("Node does not exist", null);
            });
        }

        verify(transaction).setRollbackOnly();
        verify(res).setStatus(404);
        verify(res).setContentType("text/plain;charset=UTF-8");
        assertEquals("Node Not Found: " + nodeRef, out.toString(StandardCharsets.UTF_8));
    }

    @Test
    void theNodeRefOverloadStillAnswersAccessDeniedWithA403() throws IOException {
        WebScriptResponse res = response();

        NodeResponses.handleExceptions(res, new NodeRef("workspace://SpacesStore/node"), () -> {
            throw new AccessDeniedException("denied");
        });

        verify(res).setStatus(403);
        assertEquals("Not authorised to execute this operation", out.toString(StandardCharsets.UTF_8));
    }

    @Test
    void theHandlerWithoutANodeRefLetsAMissingNodePropagate() {
        WebScriptResponse res = mock(WebScriptResponse.class);

        assertThrows(InvalidNodeRefException.class, () -> NodeResponses.handleExceptions(res, () -> {
            throw new InvalidNodeRefException("Node does not exist", null);
        }));

        verifyNoInteractions(res);
    }

    @Test
    void notFoundNamesTheNode() throws IOException {
        WebScriptResponse res = response();
        NodeRef nodeRef = new NodeRef("workspace://SpacesStore/00000000-0000-0000-0000-000000000000");

        NodeResponses.writeNotFound(res, nodeRef);

        verify(res).setStatus(404);
        assertEquals("Node Not Found: " + nodeRef, out.toString(StandardCharsets.UTF_8));
    }

    private WebScriptResponse response() throws IOException {
        WebScriptResponse res = mock(WebScriptResponse.class);
        when(res.getOutputStream()).thenReturn(out);
        return res;
    }
}
