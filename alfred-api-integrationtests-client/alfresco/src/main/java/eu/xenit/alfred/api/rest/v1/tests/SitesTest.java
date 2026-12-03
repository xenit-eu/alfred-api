package eu.xenit.alfred.api.rest.v1.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.alfresco.repo.node.archive.NodeArchiveService;
import org.alfresco.repo.security.authentication.AuthenticationUtil;
import org.alfresco.service.cmr.repository.NodeRef;
import org.alfresco.service.cmr.site.SiteService;
import org.alfresco.service.cmr.site.SiteVisibility;
import org.apache.http.HttpResponse;
import org.apache.http.client.fluent.Request;
import org.apache.http.util.EntityUtils;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests GET /apix/v1/sites/mySites.
 */
public class SitesTest extends RestV1BaseTest {

    private SiteService siteService;
    // Unique per test: a deleted site goes to the trashcan, where it keeps its short name reserved.
    private String siteShortName;
    private NodeRef siteRef;

    @Before
    public void setup() {
        AuthenticationUtil.setAdminUserAsFullyAuthenticatedUser();
        siteService = serviceRegistry.getSiteService();
        siteShortName = "alfred-api-sites-test-" + UUID.randomUUID();
        siteRef = transactionHelper.doInTransaction(() -> siteService.createSite("site-dashboard", siteShortName,
                "Alfred API sites test", "", SiteVisibility.PUBLIC).getNodeRef(), false, true);
    }

    @After
    public void cleanup() {
        AuthenticationUtil.setAdminUserAsFullyAuthenticatedUser();
        NodeArchiveService nodeArchiveService = getBean("nodeArchiveService", NodeArchiveService.class);
        transactionHelper.doInTransaction(() -> {
            siteService.deleteSite(siteShortName);
            NodeRef archivedRef = nodeArchiveService.getArchivedNode(siteRef);
            if (archivedRef != null && serviceRegistry.getNodeService().exists(archivedRef)) {
                nodeArchiveService.purgeArchivedNode(archivedRef);
            }
            return null;
        }, false, true);
    }

    @Test
    public void testMySitesContainsTheSiteOfTheUser() throws IOException {
        HttpResponse response = get("?retrieveMetadata=true");
        String body = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);

        assertEquals(body, 200, response.getStatusLine().getStatusCode());
        assertEquals("application/json", response.getFirstHeader("Content-Type").getValue());
        assertEquals("no-cache", response.getFirstHeader("Cache-Control").getValue());

        JsonNode site = null;
        for (JsonNode siteInfo : new ObjectMapper().readTree(body)) {
            if (siteShortName.equals(siteInfo.get("site").get("shortName").asText())) {
                site = siteInfo;
            }
        }
        assertNotNull("mySites should contain " + siteShortName + ": " + body, site);
        assertTrue("metadata was requested", site.get("nodeInfo").has("metadata"));
    }

    @Test
    public void testInvalidBooleanParameterIs400() throws IOException {
        assertEquals(400, get("?retrievePath=maybe").getStatusLine().getStatusCode());
    }

    private HttpResponse get(String query) throws IOException {
        return Request.Get(makeAlfrescoBaseurlAdmin() + "/apix/v1/sites/mySites" + query)
                .execute()
                .returnResponse();
    }
}
