package eu.xenit.alfred.api.rest.v2.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.xenit.alfred.api.data.NodeRef;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import org.alfresco.repo.security.authentication.AuthenticationUtil;
import org.apache.http.HttpResponse;
import org.apache.http.client.fluent.Request;
import org.apache.http.entity.ContentType;
import org.apache.http.util.EntityUtils;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests GET /apix/v2/nodes/{space}/{store}/{guid}/permissions and POST /apix/v2/nodes. The node info endpoints are
 * covered by {@link AllNodeInfoTest}.
 */
public class NodesV2Test extends RestV2BaseTest {

    private HashMap<String, NodeRef> nodes;

    @Before
    public void setup() {
        AuthenticationUtil.setAdminUserAsFullyAuthenticatedUser();
        nodes = init();
    }

    @After
    public void cleanUp() {
        removeMainTestFolder();
    }

    @Test
    public void testGetPermissions() throws IOException {
        HttpResponse response = Request.Get(makeNodesUrl(nodes.get(TESTFILE_NAME), "/permissions", "admin", "admin"))
                .execute().returnResponse();
        String body = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);

        assertEquals(body, 200, response.getStatusLine().getStatusCode());
        JsonNode permissions = new ObjectMapper().readTree(body);
        // A permissions map, not the node info of the generic /{space}/{store}/{guid} endpoint.
        assertTrue(body, permissions.has("Read"));
        assertTrue(body, !permissions.has("noderef"));
    }

    @Test
    public void testCreateNode() throws IOException {
        HttpResponse response = post(String.format("{'parent':'%s','name':'v2-created.txt','type':'cm:content'}",
                nodes.get(TESTFOLDER_NAME)));
        String body = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);

        assertEquals(body, 200, response.getStatusLine().getStatusCode());
        JsonNode nodeInfo = new ObjectMapper().readTree(body);
        NodeRef created = new NodeRef(nodeInfo.get("noderef").asText());
        assertTrue(transactionHelper.doInTransaction(
                () -> serviceRegistry.getNodeService().exists(c.alfresco(created)), true, false));
    }

    @Test
    public void testCreateNodeUnderMissingParentIs404() throws IOException {
        HttpResponse response = post(
                "{'parent':'workspace://SpacesStore/12345678-1234-1234-1234-123456789012','type':'cm:content'}");

        assertEquals(404, response.getStatusLine().getStatusCode());
        assertEquals("Parent does not exist", EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8));
    }

    private HttpResponse post(String body) throws IOException {
        return Request.Post(makeAlfrescoBaseurlAdmin() + "/apix/v2/nodes")
                .bodyString(json(body), ContentType.APPLICATION_JSON)
                .execute()
                .returnResponse();
    }
}
