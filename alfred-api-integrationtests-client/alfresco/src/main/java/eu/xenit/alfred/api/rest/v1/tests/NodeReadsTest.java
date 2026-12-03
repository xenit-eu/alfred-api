package eu.xenit.alfred.api.rest.v1.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.rest.RestCall;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import org.alfresco.repo.security.authentication.AuthenticationUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * The v1 node read routes for a node that does not exist and for a node the caller may not read. Some of these
 * responses are legacy behaviour (such as a 401 for a missing node); they are recorded here so that the native
 * implementation keeps them until a change is agreed.
 */
public class NodeReadsTest extends RestV1BaseTest {

    private static final NodeRef MISSING = new NodeRef("workspace://SpacesStore/00000000-0000-0000-0000-000000000000");
    private static final String NOT_AUTHORISED = "Not authorised to execute this operation";

    @Before
    public void setup() {
        AuthenticationUtil.setAdminUserAsFullyAuthenticatedUser();
    }

    @Test
    public void testMissingNode() throws IOException {
        init();

        RestCall.assertUtf8Text(get(MISSING, ""), 401, "Insufficient permissions for node " + MISSING);
        RestCall.assertEmpty(get(MISSING, "/metadata"), 404);
        RestCall.assertUtf8Text(get(MISSING, "/ancestors"), 404,
                "node with node reference " + MISSING + " does not exist");
        for (String route : List.of("/path", "/associations", "/associations/parents", "/associations/children",
                "/associations/targets")) {
            RestCall.assertUtf8Text(get(MISSING, route), 404, "Node Not Found: " + MISSING);
        }
        assertFalse(RestCall.assertJson(get(MISSING, "/exists")).asBoolean());
        assertEquals("DENY", RestCall.assertJson(get(MISSING, "/permissions")).get("Read").asText());
        JsonNode acl = RestCall.assertJson(get(MISSING, "/acl"));
        assertTrue(acl.get("inheritFromParent").asBoolean());
        assertEquals(0, acl.get("ownAccessList").size());
        RestCall.assertUtf8Text(get(MISSING, "/content"), 404, "Node Not Found: " + MISSING);
    }

    @Test
    public void testNodeTheCallerCannotRead() throws IOException {
        NodeRef node = init().get(NOUSERRIGHTS_FILE_NAME);

        // The same response as for a missing node.
        RestCall.assertUtf8Text(getWithoutRights(node, ""), 401, "Insufficient permissions for node " + node);
        for (String route : List.of("/metadata", "/path", "/associations", "/acl", "/content")) {
            RestCall.assertUtf8Text(getWithoutRights(node, route), 403, NOT_AUTHORISED);
        }
        // Ancestors reports the exception message instead, which starts with Alfresco's error number.
        RestCall.Result ancestors = getWithoutRights(node, "/ancestors");
        assertEquals(403, ancestors.status());
        assertEquals("text/plain;charset=UTF-8", ancestors.contentType());
        assertTrue(ancestors.text(), ancestors.text().contains("no read access on node with node reference " + node));
        assertTrue(RestCall.assertJson(getWithoutRights(node, "/exists")).asBoolean());
        assertEquals("DENY", RestCall.assertJson(getWithoutRights(node, "/permissions")).get("Read").asText());
    }

    @Test
    public void testAncestorsStopAtTheRoot() throws IOException {
        HashMap<String, NodeRef> nodes = init();
        NodeRef file = nodes.get(TESTFILE_NAME);

        JsonNode all = RestCall.assertJson(get(file, "/ancestors"));
        assertEquals(file.toString(), all.get("node").asText());
        List<String> ancestors = values(all.get("ancestors"));
        assertEquals(nodes.get(TESTFOLDER_NAME).toString(), ancestors.get(0));

        String root = ancestors.get(1);
        JsonNode limited = RestCall.assertJson(get(file, "/ancestors?root=" + root));
        assertEquals(ancestors.subList(0, 2), values(limited.get("ancestors")));
    }

    @Test
    public void testUnknownDeeperPathIsA404() throws IOException {
        NodeRef file = init().get(TESTFILE_NAME);
        for (String route : List.of("/bogus", "/metadata/bogus")) {
            RestCall.Result result = get(file, route);
            assertEquals(404, result.status());
            // The web script framework's error response.
            assertTrue(result.contentType(), result.contentType().startsWith("application/json"));
            JsonNode error = new ObjectMapper().readTree(result.body());
            assertEquals(404, error.get("status").get("code").asInt());
            assertTrue(error.get("message").asText(), error.get("message").asText().contains("Unknown resource"));
        }
        // The node itself and its known sub-routes are unaffected.
        RestCall.assertJson(get(file, ""));
        RestCall.assertJson(get(file, "/metadata"));
    }

    private RestCall.Result get(NodeRef node, String route) throws IOException {
        return RestCall.get(makeNodesUrl(node, route, "admin", "admin"));
    }

    private RestCall.Result getWithoutRights(NodeRef node, String route) throws IOException {
        return RestCall.get(makeNodesUrl(node, route, USERWITHOUTRIGHTS, USERWITHOUTRIGHTS));
    }

    private static List<String> values(JsonNode array) {
        List<String> values = new ArrayList<>();
        array.forEach(value -> values.add(value.asText()));
        return values;
    }

    @After
    public void cleanUp() {
        removeMainTestFolder();
    }
}
