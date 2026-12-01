package eu.xenit.alfred.api.rest.v1.nodes;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.xenit.alfred.api.data.ContentInputStream;
import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.filefolder.IFileFolderService;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.permissions.IPermissionService;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.alfresco.repo.security.permissions.AccessDeniedException;
import org.alfresco.service.cmr.repository.InvalidNodeRefException;
import org.junit.jupiter.api.Test;
import org.springframework.extensions.webscripts.Match;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;

class NodeReadWebScriptsTest {

    private static final NodeRef NODE = new NodeRef("workspace://SpacesStore/00000000-0000-0000-0000-000000000001");

    private final INodeService nodeService = mock(INodeService.class);
    private final IPermissionService permissionService = mock(IPermissionService.class);
    private final IFileFolderService fileFolderService = mock(IFileFolderService.class);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    @Test
    void nodeInfoOfAnUnreadableNodeIsA401() throws IOException {
        WebScriptResponse res = response();

        new NodeGetWebScript(nodeService, permissionService, fileFolderService).execute(request(Map.of()), res);

        verify(res).setStatus(401);
        assertEquals("Insufficient permissions for node " + NODE, body());
    }

    @Test
    void missingMetadataIsA404WithoutBody() throws IOException {
        WebScriptResponse res = response();

        new MetadataGetWebScript(nodeService).execute(request(Map.of()), res);

        verify(res).setStatus(404);
        verify(res, never()).setContentType(anyString());
        verify(res, never()).getOutputStream();
    }

    @Test
    void ancestorsStopAtTheRootParameter() throws IOException {
        NodeRef root = new NodeRef("workspace://SpacesStore/00000000-0000-0000-0000-000000000002");
        when(nodeService.getAncestors(NODE, root)).thenReturn(List.of(root));

        new AncestorsGetWebScript(nodeService).execute(request(Map.of("root", root.toString())), response());

        assertEquals("{\"node\":\"" + NODE + "\",\"ancestors\":[\"" + root + "\"]}", body());
    }

    @Test
    void ancestorsOfAMissingNodeAreA404WithTheExceptionMessage() throws IOException {
        when(nodeService.getAncestors(NODE, null)).thenThrow(new InvalidNodeRefException("gone", null));
        WebScriptResponse res = response();

        new AncestorsGetWebScript(nodeService).execute(request(Map.of()), res);

        verify(res).setStatus(404);
        assertEquals("gone", body());
    }

    @Test
    void ancestorsOfAnUnreadableNodeAreA403WithTheExceptionMessage() throws IOException {
        when(nodeService.getAncestors(NODE, null)).thenThrow(new AccessDeniedException("denied"));
        WebScriptResponse res = response();

        new AncestorsGetWebScript(nodeService).execute(request(Map.of()), res);

        verify(res).setStatus(403);
        // Alfresco prefixes the message with an error number.
        assertTrue(body().endsWith("denied"), body());
    }

    @Test
    void contentIsStreamedWithItsMimetype() throws IOException {
        byte[] bytes = "Україна".getBytes(StandardCharsets.UTF_8);
        when(nodeService.getContent(NODE)).thenReturn(
                new ContentInputStream(new ByteArrayInputStream(bytes), "text/plain", bytes.length, "UTF-8", null));
        WebScriptResponse res = response();

        new ContentGetWebScript(nodeService).execute(request(Map.of()), res);

        verify(res).setStatus(200);
        verify(res).setContentType("text/plain");
        verify(res).setHeader("Cache-Control", "no-cache");
        verify(res, never()).setHeader(eq("Content-Disposition"), any());
        verify(res, never()).setHeader(eq("Content-Length"), any());
        assertArrayEquals(bytes, out.toByteArray());
    }

    @Test
    void contentOfANodeWithoutContentIsNotFound() throws IOException {
        WebScriptResponse res = response();

        new ContentGetWebScript(nodeService).execute(request(Map.of()), res);

        verify(res).setStatus(404);
        assertEquals("Node Not Found: " + NODE, body());
    }

    @Test
    void pdfPreviewIsNotImplemented() {
        WebScriptResponse res = mock(WebScriptResponse.class);

        new PdfPreviewGetWebScript().execute(request(Map.of()), res);

        verify(res).setStatus(501);
        verify(res, never()).setContentType(anyString());
    }

    private String body() {
        return out.toString(StandardCharsets.UTF_8);
    }

    private static WebScriptRequest request(Map<String, String> parameters) {
        WebScriptRequest req = mock(WebScriptRequest.class);
        when(req.getServiceMatch()).thenReturn(new Match("/apix/v1/nodes/{space}/{store}/{guid}",
                Map.of("space", "workspace", "store", "SpacesStore", "guid", NODE.getGuid()), "/apix/v1/nodes/"));
        parameters.forEach((name, value) -> when(req.getParameter(name)).thenReturn(value));
        return req;
    }

    private WebScriptResponse response() throws IOException {
        WebScriptResponse res = mock(WebScriptResponse.class);
        when(res.getOutputStream()).thenReturn(out);
        return res;
    }
}
