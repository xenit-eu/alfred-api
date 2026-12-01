package eu.xenit.alfred.api.rest.v2.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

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
 * POST /apix/v2/nodes. Unlike v1, it ignores aspects and has no exception handlers, so an access-denied failure is a
 * 500.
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
        assertEquals(500, create(String.format("{\"parent\":\"%s\",\"name\":\"noType\"}", folder), "admin").status());

        NodeRef unreadableFolder = transactionHelper.doInTransaction(() -> new NodeRef(serviceRegistry.getNodeService()
                .getPrimaryParent(c.alfresco(nodes.get(RestV1BaseTest.NOUSERRIGHTS_FILE_NAME))).getParentRef()
                .toString()), true, true);
        assertEquals(500, create(String.format("{\"parent\":\"%s\",\"name\":\"x\",\"type\":\"%s\"}",
                unreadableFolder, ContentModel.TYPE_CONTENT), RestV1BaseTest.USERWITHOUTRIGHTS).status());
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
