package eu.xenit.alfred.api.rest.v1.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.data.QName;
import eu.xenit.alfred.api.exceptions.FileExistsException;
import eu.xenit.alfred.api.rest.RestCall;
import eu.xenit.alfred.api.rest.v1.nodes.CreateNodeOptions;
import java.io.IOException;
import java.util.HashMap;
import org.alfresco.model.ContentModel;
import org.alfresco.repo.security.authentication.AuthenticationUtil;
import org.apache.commons.httpclient.HttpStatus;
import org.apache.http.entity.ContentType;
import org.junit.After;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;

public class CreateNodeTest extends NodesBaseTest {

    private NodeRef mainTestFolder;
    private NodeRef parentTestFolder;


    @Before
    public void setup() {
        AuthenticationUtil.setAdminUserAsFullyAuthenticatedUser();

        final HashMap<String, NodeRef> initializedNodeRefs = init();
        mainTestFolder = c.alfredApi(getMainTestFolder());
        parentTestFolder = initializedNodeRefs.get(RestV1BaseTest.TESTFOLDER_NAME);
    }

    @Test
    public void testCreateFile() {
        String name = "newFile";
        CreateNodeOptions createNodeOptions = getCreateNodeOptions(parentTestFolder, name,
                c.alfredApi(ContentModel.TYPE_CONTENT), null, null);
        NodeRef newRef = transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    return doPostNodes(createNodeOptions, HttpStatus.SC_OK, null, null);
                }, false, true);
        checkCreatedNode(newRef, createNodeOptions);
    }

    @Test
    public void testCreateFolder() {
        String name = "newFolder";
        CreateNodeOptions createNodeOptions = getCreateNodeOptions(parentTestFolder, name,
                c.alfredApi(ContentModel.TYPE_FOLDER), null, null);
        NodeRef newRef = transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    return doPostNodes(createNodeOptions, HttpStatus.SC_OK, null, null);
                }, false, true);
        checkCreatedNode(newRef, createNodeOptions);
    }

    @Ignore
    public void testCreateFileWithNoType() {
        String name = "noType";
        CreateNodeOptions createNodeOptions = getCreateNodeOptions(parentTestFolder, name,
                null, null, null);
        //TODO : Should return SC_BAD_REQUEST
        NodeRef newRef = transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    return doPostNodes(createNodeOptions, HttpStatus.SC_INTERNAL_SERVER_ERROR, null, null);
                }, false, true);
        checkCreatedNode(newRef, createNodeOptions);
    }

    @Test
    public void testCreateFileWithProperties() {
        String name = "newFile1";
        HashMap<QName, String[]> properties = getBasicProperties();
        CreateNodeOptions createNodeOptions = getCreateNodeOptions(parentTestFolder, name,
                c.alfredApi(ContentModel.TYPE_CONTENT), properties, null);
        NodeRef newRef = transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    return doPostNodes(createNodeOptions, HttpStatus.SC_OK, null, null);
                }, false, true);
        checkCreatedNode(newRef, createNodeOptions);
    }

    @Test
    public void testCreateFileDuplicateName() {
        String name = "duplicate";
        CreateNodeOptions createNodeOptions = getCreateNodeOptions(parentTestFolder, name,
                c.alfredApi(ContentModel.TYPE_CONTENT), null, null);
        NodeRef newRef = transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    return doPostNodes(createNodeOptions, HttpStatus.SC_OK, null, null);
                }, false, true);
        checkCreatedNode(newRef, createNodeOptions);
        transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    return doPostNodes(createNodeOptions, HttpStatus.SC_BAD_REQUEST, null, null);
                }, false, true);
    }

    @Test
    public void testCreateNodeReturnsAccessDenied() {
        String name = "Forbidden";
        CreateNodeOptions createNodeOptions = getCreateNodeOptions(mainTestFolder, name,
                c.alfredApi(ContentModel.TYPE_CONTENT), null, null);
        transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    doPostNodes(createNodeOptions, HttpStatus.SC_FORBIDDEN,
                            RestV1BaseTest.USERWITHOUTRIGHTS, RestV1BaseTest.USERWITHOUTRIGHTS);
                    return null;
                }, false, true);
    }

    @Test
    public void testCreateWithAMissingParentOrCopySourceIsAnEmpty200() throws IOException {
        // Legacy: the "not found" response is lost inside the transaction callback.
        String missing = "workspace://SpacesStore/00000000-0000-0000-0000-000000000000";
        RestCall.assertEmpty(RestCall.post(getSimpleNodesUrl(), ContentType.APPLICATION_JSON, String.format(
                "{\"parent\":\"%s\",\"name\":\"x\",\"type\":\"%s\"}", missing, ContentModel.TYPE_CONTENT)), 200);
        RestCall.assertEmpty(RestCall.post(getSimpleNodesUrl(), ContentType.APPLICATION_JSON, String.format(
                "{\"parent\":\"%s\",\"copyFrom\":\"%s\"}", parentTestFolder, missing)), 200);
    }

    @Test
    public void testCreateWithoutTypeIsA500AndCreatesNothing() throws IOException {
        String name = "noTypeRegression";
        RestCall.Result result = RestCall.post(getSimpleNodesUrl(), ContentType.APPLICATION_JSON,
                String.format("{\"parent\":\"%s\",\"name\":\"%s\"}", parentTestFolder, name));

        assertEquals(500, result.status());
        assertNull(transactionHelper.doInTransaction(() -> serviceRegistry.getNodeService()
                .getChildByName(c.alfresco(parentTestFolder), ContentModel.ASSOC_CONTAINS, name), true, true));
    }

    @Test
    public void testCreateDuplicateNameMessage() throws IOException {
        String request = String.format("{\"parent\":\"%s\",\"name\":\"duplicateMessage\",\"type\":\"%s\"}",
                parentTestFolder, ContentModel.TYPE_CONTENT);
        RestCall.assertJson(RestCall.post(getSimpleNodesUrl(), ContentType.APPLICATION_JSON, request));

        RestCall.assertUtf8Text(RestCall.post(getSimpleNodesUrl(), ContentType.APPLICATION_JSON, request), 400,
                "A file with name 'duplicateMessage' already exists at " + parentTestFolder
                        + "\nThe source node is null\n" + FileExistsException.class.getName());
    }

    @After
    public void cleanUp() {
        this.removeMainTestFolder();
    }

}
