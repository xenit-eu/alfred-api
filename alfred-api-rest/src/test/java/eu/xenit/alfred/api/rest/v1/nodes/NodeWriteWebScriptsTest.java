package eu.xenit.alfred.api.rest.v1.nodes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.data.QName;
import eu.xenit.alfred.api.filefolder.IFileFolderService;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.permissions.IPermissionService;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.alfresco.model.ContentModel;
import org.alfresco.repo.transaction.RetryingTransactionHelper;
import org.alfresco.repo.transaction.RetryingTransactionHelper.RetryingTransactionCallback;
import org.alfresco.service.ServiceRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.extensions.surf.util.Content;
import org.springframework.extensions.webscripts.Match;
import org.springframework.extensions.webscripts.WebScriptException;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;

class NodeWriteWebScriptsTest {

    private static final NodeRef NODE = new NodeRef("workspace://SpacesStore/00000000-0000-0000-0000-000000000001");
    private static final NodeRef PARENT = new NodeRef("workspace://SpacesStore/00000000-0000-0000-0000-000000000002");

    private final INodeService nodeService = mock(INodeService.class);
    private final IPermissionService permissionService = mock(IPermissionService.class);
    private final IFileFolderService fileFolderService = mock(IFileFolderService.class);
    private final RetryingTransactionHelper transactionHelper = mock(RetryingTransactionHelper.class);
    private final ServiceRegistry serviceRegistry = mock(ServiceRegistry.class);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    NodeWriteWebScriptsTest() {
        when(serviceRegistry.getRetryingTransactionHelper()).thenReturn(transactionHelper);
        when(transactionHelper.doInTransaction(any(), eq(false), eq(true)))
                .thenAnswer(invocation -> invocation.<RetryingTransactionCallback<?>>getArgument(0).execute());
    }

    @Test
    void createWithAMissingParentIsAnEmpty200() throws IOException {
        WebScriptResponse res = response();

        createNodeScript().execute(request(Map.of(), "{\"parent\":\"" + PARENT + "\",\"name\":\"x\",\"type\":\""
                + ContentModel.TYPE_CONTENT + "\"}"), res);

        verify(transactionHelper).doInTransaction(any(), eq(false), eq(true));
        verify(nodeService, never()).createNode(any(), anyString(), any());
        verify(res).setStatus(200);
        verify(res, never()).getOutputStream();
    }

    @Test
    void createTranslatesANameClashIntoA400() throws IOException {
        when(nodeService.exists(PARENT)).thenReturn(true);
        when(nodeService.createNode(eq(PARENT), eq("taken"), any())).thenThrow(
                new org.alfresco.service.cmr.model.FileExistsException(
                        new org.alfresco.service.cmr.repository.NodeRef(PARENT.getValue()), "taken"));
        WebScriptResponse res = response();

        createNodeScript().execute(request(Map.of(), "{\"parent\":\"" + PARENT + "\",\"name\":\"taken\",\"type\":\""
                + ContentModel.TYPE_CONTENT + "\"}"), res);

        verify(res).setStatus(400);
        assertTrue(body().startsWith("A file with name 'taken' already exists at " + PARENT), body());
    }

    @Test
    void deleteIsPermanentOnlyForTrue() throws IOException {
        when(nodeService.deleteNode(NODE, true)).thenReturn(true);
        new NodeDeleteWebScript(nodeService).execute(request(Map.of("permanently", "true"), null), response());
        assertEquals("Node deleted.", body());

        out.reset();
        WebScriptResponse res = response();
        new NodeDeleteWebScript(nodeService).execute(request(Map.of("permanently", "yes"), null), res);
        verify(nodeService).deleteNode(NODE, false);
        verify(res).setStatus(404);
        assertEquals("Failed to delete node, node does not exist: " + NODE, body());
    }

    @Test
    void removingAnAssociationRequiresTargetAndType() {
        WebScriptException e = assertThrows(WebScriptException.class, () -> new AssociationsDeleteWebScript(nodeService)
                .execute(request(Map.of("target", PARENT.toString()), null), response()));

        assertEquals(400, e.getStatus());
        verifyNoInteractions(nodeService);
    }

    @Test
    void removingAnAssociationPassesTheParameters() throws IOException {
        new AssociationsDeleteWebScript(nodeService).execute(
                request(Map.of("target", PARENT.toString(), "type", "cm:references"), null), response());

        verify(nodeService).removeAssociation(NODE, PARENT, new QName("cm:references"));
    }

    @Test
    void aclWithoutOwnAccessListIsAnEmpty400() throws IOException {
        WebScriptResponse res = response();

        new AclPutWebScript(permissionService).execute(request(Map.of(), "{\"inheritFromParent\":true}"), res);

        verify(res).setStatus(400);
        verify(res, never()).getOutputStream();
        verifyNoInteractions(permissionService);
    }

    @Test
    void moveTranslatesANameClashIntoA400() throws IOException {
        when(nodeService.moveNode(NODE, PARENT)).thenThrow(new org.alfresco.service.cmr.model.FileExistsException(
                new org.alfresco.service.cmr.repository.NodeRef(PARENT.getValue()), "taken"));
        WebScriptResponse res = response();

        new ParentPutWebScript(nodeService).execute(request(Map.of(), "{\"parent\":\"" + PARENT + "\"}"), res);

        verify(res).setStatus(400);
        assertTrue(body().startsWith("A file with name 'taken' already exists at " + PARENT), body());
    }

    @Test
    void metadataOfAMissingNodeIsAnEmpty200() throws IOException {
        WebScriptResponse res = response();

        new MetadataPostWebScript(nodeService).execute(request(Map.of(), "{}"), res);

        verify(res).setStatus(200);
        verify(res, never()).getOutputStream();
    }

    private NodeCreateWebScript createNodeScript() {
        return new NodeCreateWebScript(nodeService, permissionService, fileFolderService, serviceRegistry);
    }

    private String body() {
        return out.toString(StandardCharsets.UTF_8);
    }

    private static WebScriptRequest request(Map<String, String> parameters, String json) {
        WebScriptRequest req = mock(WebScriptRequest.class);
        when(req.getServiceMatch()).thenReturn(new Match("/apix/v1/nodes/{space}/{store}/{guid}",
                Map.of("space", "workspace", "store", "SpacesStore", "guid", NODE.getGuid()), "/apix/v1/nodes/"));
        parameters.forEach((name, value) -> when(req.getParameter(name)).thenReturn(value));
        if (json != null) {
            Content content = mock(Content.class);
            when(content.getInputStream()).thenReturn(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
            when(req.getContentType()).thenReturn("application/json");
            when(req.getContent()).thenReturn(content);
        }
        return req;
    }

    private WebScriptResponse response() throws IOException {
        WebScriptResponse res = mock(WebScriptResponse.class);
        when(res.getOutputStream()).thenReturn(out);
        return res;
    }
}
