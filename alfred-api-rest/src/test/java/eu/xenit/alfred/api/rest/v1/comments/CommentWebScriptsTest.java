package eu.xenit.alfred.api.rest.v1.comments;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.xenit.alfred.api.comments.Conversation;
import eu.xenit.alfred.api.comments.ICommentService;
import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.permissions.IPermissionService;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.extensions.surf.util.Content;
import org.springframework.extensions.webscripts.Match;
import org.springframework.extensions.webscripts.WebScriptException;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;

class CommentWebScriptsTest {

    private static final NodeRef NODE = new NodeRef("workspace://SpacesStore/00000000-0000-0000-0000-000000000001");

    private final ICommentService commentService = mock(ICommentService.class);
    private final INodeService nodeService = mock(INodeService.class);
    private final IPermissionService permissionService = mock(IPermissionService.class);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    @Test
    void listUsesTheDefaultPageWhenNoneIsGiven() throws IOException {
        when(nodeService.exists(NODE)).thenReturn(true);
        when(permissionService.hasPermission(NODE, "Read")).thenReturn(true);
        when(commentService.getComments(NODE, 0, 10)).thenReturn(new Conversation());

        list(request(Map.of()));

        verify(commentService).getComments(NODE, 0, 10);
    }

    @Test
    void listReadsThePagingParameters() throws IOException {
        when(nodeService.exists(NODE)).thenReturn(true);
        when(permissionService.hasPermission(NODE, "Read")).thenReturn(true);
        when(commentService.getComments(NODE, 5, 2)).thenReturn(new Conversation());

        list(request(Map.of("skipcount", "5", "pagesize", "2")));

        verify(commentService).getComments(NODE, 5, 2);
    }

    @Test
    void anInvalidPageSizeIsA400() {
        WebScriptException e = assertThrows(WebScriptException.class,
                () -> list(request(Map.of("pagesize", "ten"))));
        assertEquals(400, e.getStatus());
        verifyNoInteractions(commentService);
    }

    @Test
    void theBodyIsReadBeforeTheCommentIsLookedUp() {
        WebScriptRequest req = request(Map.of());
        when(req.getContentType()).thenReturn("text/plain");

        WebScriptException e = assertThrows(WebScriptException.class, () ->
                new CommentUpdateWebScript(commentService, nodeService).execute(req, response()));
        assertEquals(415, e.getStatus());
        verifyNoInteractions(nodeService);
    }

    @Test
    void deleteAnswersWithPlainText() throws IOException {
        when(nodeService.exists(NODE)).thenReturn(true);
        WebScriptResponse res = response();

        new CommentDeleteWebScript(commentService, nodeService).execute(request(Map.of()), res);

        verify(commentService).deleteComment(NODE);
        verify(res).setContentType("text/plain;charset=UTF-8");
        assertEquals("Comment " + NODE + " deleted", out.toString(StandardCharsets.UTF_8));
    }

    @Test
    void addingToAMissingNodeIsA404() throws IOException {
        WebScriptRequest req = request(Map.of());
        Content content = mock(Content.class);
        when(content.getInputStream()).thenReturn(
                new ByteArrayInputStream("{\"content\":\"x\"}".getBytes(StandardCharsets.UTF_8)));
        when(req.getContentType()).thenReturn("application/json");
        when(req.getContent()).thenReturn(content);
        WebScriptResponse res = response();

        new CommentAddWebScript(commentService, nodeService).execute(req, res);

        verify(res).setStatus(404);
        assertEquals("Node Not Found: " + NODE, out.toString(StandardCharsets.UTF_8));
        verify(commentService, never()).addNewComment(any(), anyString());
    }

    private void list(WebScriptRequest req) throws IOException {
        new CommentsListWebScript(commentService, nodeService, permissionService).execute(req, response());
    }

    private static WebScriptRequest request(Map<String, String> parameters) {
        WebScriptRequest req = mock(WebScriptRequest.class);
        when(req.getServiceMatch()).thenReturn(new Match("/apix/v1/comments/{space}/{store}/{guid}",
                Map.of("space", "workspace", "store", "SpacesStore", "guid", NODE.getGuid()), "/apix/v1/comments/"));
        parameters.forEach((name, value) -> when(req.getParameter(name)).thenReturn(value));
        return req;
    }

    private WebScriptResponse response() throws IOException {
        WebScriptResponse res = mock(WebScriptResponse.class);
        when(res.getOutputStream()).thenReturn(out);
        return res;
    }
}
