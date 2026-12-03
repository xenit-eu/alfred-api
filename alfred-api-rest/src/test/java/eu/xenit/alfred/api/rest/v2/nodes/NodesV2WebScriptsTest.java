package eu.xenit.alfred.api.rest.v2.nodes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.data.QName;
import eu.xenit.alfred.api.filefolder.IFileFolderService;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.permissions.PermissionValue;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.alfresco.repo.security.permissions.AccessDeniedException;
import org.alfresco.repo.transaction.RetryingTransactionHelper;
import org.alfresco.repo.transaction.RetryingTransactionHelper.RetryingTransactionCallback;
import org.alfresco.service.ServiceRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.extensions.surf.util.Content;
import org.springframework.extensions.webscripts.Match;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;

class NodesV2WebScriptsTest {

    private static final NodeRef NODE = new NodeRef("workspace://SpacesStore/node");
    private static final NodeRef PARENT = new NodeRef("workspace://SpacesStore/parent");

    private final INodeService nodeService = mock(INodeService.class);
    private final IPermissionService permissionService = mock(IPermissionService.class);
    private final IFileFolderService fileFolderService = mock(IFileFolderService.class);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    @Test
    void nodeInfoOfAnUnreadableNodeIsAnEmpty200() throws IOException {
        when(nodeService.exists(NODE)).thenReturn(true);
        when(permissionService.hasPermission(NODE, IPermissionService.READ)).thenReturn(false);

        assertNodeInfoIsAnEmpty200();
    }

    @Test
    void nodeInfoOfAMissingNodeIsAnEmpty200() throws IOException {
        when(nodeService.exists(NODE)).thenReturn(false);
        when(permissionService.hasPermission(NODE, IPermissionService.READ)).thenReturn(true);

        assertNodeInfoIsAnEmpty200();
    }

    private void assertNodeInfoIsAnEmpty200() throws IOException {
        WebScriptResponse res = response();

        new NodeInfoGetWebScript(nodeService, permissionService, fileFolderService).execute(nodeRequest(), res);

        verify(res).setStatus(200);
        verify(res, never()).setContentType(anyString());
        assertEquals(0, out.size());
    }

    @Test
    void permissionsAreWrittenForTheTemplateNode() throws IOException {
        when(permissionService.getPermissionsFast(NODE)).thenReturn(Map.of("Read", PermissionValue.ALLOW));
        WebScriptResponse res = response();

        new NodePermissionsGetWebScript(permissionService).execute(nodeRequest(), res);

        verify(res).setStatus(200);
        verify(res).setContentType("application/json");
        assertEquals("ALLOW", new ObjectMapper().readTree(out.toString(StandardCharsets.UTF_8)).get("Read").asText());
    }

    @Test
    void createNodeWritesTheInfoOfTheNewNode() throws IOException {
        when(nodeService.exists(PARENT)).thenReturn(true);
        when(nodeService.exists(NODE)).thenReturn(true);
        when(permissionService.hasPermission(NODE, IPermissionService.READ)).thenReturn(true);
        when(nodeService.createNode(PARENT, "doc.txt", new QName("cm:content"))).thenReturn(NODE);
        WebScriptResponse res = response();

        createWebScript().execute(jsonRequest(
                "{\"parent\":\"" + PARENT + "\",\"name\":\"doc.txt\",\"type\":\"cm:content\"}"), res);

        verify(nodeService).setMetadata(any(), any());
        verify(res).setStatus(200);
        JsonNode body = new ObjectMapper().readTree(out.toString(StandardCharsets.UTF_8));
        assertEquals(NODE.toString(), body.get("noderef").asText());
    }

    @Test
    void createNodeUnderAMissingParentIs404() throws IOException {
        WebScriptResponse res = response();

        createWebScript().execute(jsonRequest("{\"parent\":\"" + PARENT + "\",\"type\":\"cm:content\"}"), res);

        verify(res).setStatus(404);
        verify(res).setContentType("text/plain;charset=UTF-8");
        assertEquals("Parent does not exist", out.toString(StandardCharsets.UTF_8));
        verify(nodeService, never()).createNode(any(), any(), any());
    }

    @Test
    void createNodeWithoutTypeOrCopySourceIs400AndCreatesNothing() throws IOException {
        when(nodeService.exists(PARENT)).thenReturn(true);
        WebScriptResponse res = response();

        createWebScript().execute(jsonRequest("{\"parent\":\"" + PARENT + "\",\"name\":\"doc.txt\"}"), res);

        verify(res).setStatus(400);
        verify(res).setContentType("text/plain;charset=UTF-8");
        assertEquals("Please provide parameter \"type\" when creating a new node", out.toString(StandardCharsets.UTF_8));
        verify(nodeService, never()).createNode(any(), any(), any());
        verify(nodeService, never()).copyNode(any(), any(), anyBoolean());
    }

    @Test
    void createNodeWithoutPermissionIs403() throws IOException {
        when(nodeService.exists(PARENT)).thenReturn(true);
        when(nodeService.createNode(PARENT, "doc.txt", new QName("cm:content")))
                .thenThrow(new AccessDeniedException("denied"));
        WebScriptResponse res = response();

        createWebScript().execute(jsonRequest(
                "{\"parent\":\"" + PARENT + "\",\"name\":\"doc.txt\",\"type\":\"cm:content\"}"), res);

        verify(res).setStatus(403);
        verify(res).setContentType("text/plain;charset=UTF-8");
        assertEquals("Not authorised to execute this operation", out.toString(StandardCharsets.UTF_8));
    }

    @Test
    void createdNodeTheCallerCannotReadIsAnEmpty200() throws IOException {
        when(nodeService.exists(PARENT)).thenReturn(true);
        when(nodeService.exists(NODE)).thenReturn(true);
        when(permissionService.hasPermission(NODE, IPermissionService.READ)).thenReturn(false);
        when(nodeService.createNode(PARENT, "doc.txt", new QName("cm:content"))).thenReturn(NODE);
        WebScriptResponse res = response();

        createWebScript().execute(jsonRequest(
                "{\"parent\":\"" + PARENT + "\",\"name\":\"doc.txt\",\"type\":\"cm:content\"}"), res);

        verify(res).setStatus(200);
        verify(res, never()).setContentType(anyString());
        assertEquals(0, out.size());
    }

    @SuppressWarnings("unchecked")
    private NodeCreateWebScript createWebScript() {
        // Runs the creation callback directly instead of in a new transaction.
        RetryingTransactionHelper transactionHelper = mock(RetryingTransactionHelper.class);
        when(transactionHelper.doInTransaction(any(RetryingTransactionCallback.class), anyBoolean(), anyBoolean()))
                .thenAnswer(invocation -> ((RetryingTransactionCallback<Object>) invocation.getArgument(0)).execute());
        ServiceRegistry serviceRegistry = mock(ServiceRegistry.class);
        when(serviceRegistry.getRetryingTransactionHelper()).thenReturn(transactionHelper);
        return new NodeCreateWebScript(nodeService, permissionService, fileFolderService, serviceRegistry);
    }

    private static WebScriptRequest nodeRequest() {
        WebScriptRequest req = mock(WebScriptRequest.class);
        when(req.getServiceMatch()).thenReturn(new Match("/apix/v2/nodes/{space}/{store}/{guid}",
                Map.of("space", NODE.getStoreRefProtocol(), "store", NODE.getStoreRefId(), "guid", NODE.getGuid()),
                "/apix/v2/nodes/"));
        return req;
    }

    private static WebScriptRequest jsonRequest(String body) {
        WebScriptRequest req = mock(WebScriptRequest.class);
        when(req.getContentType()).thenReturn("application/json");
        Content content = mock(Content.class);
        when(content.getInputStream()).thenReturn(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
        when(req.getContent()).thenReturn(content);
        return req;
    }

    private WebScriptResponse response() throws IOException {
        WebScriptResponse res = mock(WebScriptResponse.class);
        when(res.getOutputStream()).thenReturn(out);
        return res;
    }
}
