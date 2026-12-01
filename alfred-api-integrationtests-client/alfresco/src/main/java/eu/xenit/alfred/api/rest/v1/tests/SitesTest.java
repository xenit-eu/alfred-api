package eu.xenit.alfred.api.rest.v1.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.alfresco.repo.security.authentication.AuthenticationUtil;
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

    private static final String SITE_SHORT_NAME = "alfred-api-sites-test";

    private SiteService siteService;

    @Before
    public void setup() {
        AuthenticationUtil.setAdminUserAsFullyAuthenticatedUser();
        siteService = serviceRegistry.getSiteService();
        transactionHelper.doInTransaction(() -> {
            if (siteService.getSite(SITE_SHORT_NAME) == null) {
                siteService.createSite("site-dashboard", SITE_SHORT_NAME, "Alfred API sites test", "",
                        SiteVisibility.PUBLIC);
            }
            return null;
        }, false, true);
    }

    @After
    public void cleanup() {
        AuthenticationUtil.setAdminUserAsFullyAuthenticatedUser();
        transactionHelper.doInTransaction(() -> {
            if (siteService.getSite(SITE_SHORT_NAME) != null) {
                siteService.deleteSite(SITE_SHORT_NAME);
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
            if (SITE_SHORT_NAME.equals(siteInfo.get("site").get("shortName").asText())) {
                site = siteInfo;
            }
        }
        assertNotNull("mySites should contain " + SITE_SHORT_NAME + ": " + body, site);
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