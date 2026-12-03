package eu.xenit.alfred.api.rest.v2.tests;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.rest.RestCall;
import eu.xenit.alfred.api.rest.v1.tests.RestV1BaseTest;
import java.io.IOException;
import java.util.HashMap;
import org.alfresco.model.ContentModel;
import org.alfresco.repo.security.authentication.AuthenticationUtil;
import org.apache.http.entity.ContentType;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * POST /apix/v2/nodes. Unlike v1, it ignores aspects.
 */
public class CreateNodeTest extends RestV2BaseTest {

    private static final String MISSING = "workspace://SpacesStore/00000000-0000-0000-0000-000000000000";

    private HashMap<String, NodeRef> nodes;

    @Before
    public void setup() {
        AuthenticationUtil.setAdminUserAsFullyAuthenticatedUser();
        nodes = init();
    }

    @Test
    public void testCreateIgnoresAspects() throws IOException {
        String request = String.format("{\"parent\":\"%s\",\"name\":\"v2Node\",\"type\":\"%s\",\"aspectsToAdd\":[\"%s\"]}",
                nodes.get(RestV1BaseTest.TESTFOLDER_NAME), ContentModel.TYPE_CONTENT, ContentModel.ASPECT_TITLED);

        NodeRef created = new NodeRef(RestCall.assertJson(create(request, "admin")).get("noderef").asText());
        assertFalse(transactionHelper.doInTransaction(() -> serviceRegistry.getNodeService()
                .hasAspect(c.alfresco(created), ContentModel.ASPECT_TITLED), true, true));
    }

    @Test
    public void testCreateErrors() throws IOException {
        NodeRef folder = nodes.get(RestV1BaseTest.TESTFOLDER_NAME);
        RestCall.assertText(create(String.format("{\"parent\":\"%s\",\"name\":\"x\",\"type\":\"%s\"}", MISSING,
                ContentModel.TYPE_CONTENT), "admin"), 404, "Parent does not exist");
        RestCall.assertText(create(String.format("{\"parent\":\"%s\",\"copyFrom\":\"%s\"}", folder, MISSING),
                "admin"), 404, "CopyFrom does not exist");
    }

    @Test
    public void testCreateWithoutTypeIsA400AndCreatesNothing() throws IOException {
        NodeRef folder = nodes.get(RestV1BaseTest.TESTFOLDER_NAME);
        RestCall.assertUtf8Text(create(String.format("{\"parent\":\"%s\",\"name\":\"noType\"}", folder), "admin"),
                400, "Please provide parameter \"type\" when creating a new node");
        assertNull(childByName(folder, "noType"));
    }

    @Test
    public void testCreateWithoutPermissionIsA403AndCreatesNothing() throws IOException {
        NodeRef unreadableFolder = transactionHelper.doInTransaction(() -> new NodeRef(serviceRegistry.getNodeService()
                .getPrimaryParent(c.alfresco(nodes.get(RestV1BaseTest.NOUSERRIGHTS_FILE_NAME))).getParentRef()
                .toString()), true, true);
        RestCall.assertUtf8Text(create(String.format("{\"parent\":\"%s\",\"name\":\"denied\",\"type\":\"%s\"}",
                unreadableFolder, ContentModel.TYPE_CONTENT), RestV1BaseTest.USERWITHOUTRIGHTS), 403,
                "Not authorised to execute this operation");
        assertNull(childByName(unreadableFolder, "denied"));
    }

    private org.alfresco.service.cmr.repository.NodeRef childByName(NodeRef folder, String name) {
        return transactionHelper.doInTransaction(() -> serviceRegistry.getNodeService()
                .getChildByName(c.alfresco(folder), ContentModel.ASSOC_CONTAINS, name), true, true);
    }

    private RestCall.Result create(String request, String user) throws IOException {
        // The test users' passwords are their user names.
        return RestCall.post(makeAlfrescoBaseurl(user, user) + "/apix/v2/nodes",
                ContentType.APPLICATION_JSON, request);
    }

    @After
    public void cleanUp() {
        removeMainTestFolder();
    }
}
