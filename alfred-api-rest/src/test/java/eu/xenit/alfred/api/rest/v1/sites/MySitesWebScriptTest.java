package eu.xenit.alfred.api.rest.v1.sites;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.filefolder.IFileFolderService;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.sites.ISite;
import eu.xenit.alfred.api.sites.ISiteService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.alfresco.service.ServiceRegistry;
import org.alfresco.service.cmr.security.MutableAuthenticationService;
import org.junit.jupiter.api.Test;
import org.springframework.extensions.webscripts.WebScriptException;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;

class MySitesWebScriptTest {

    private static final NodeRef SITE_REF = new NodeRef("workspace://SpacesStore/site");

    private final INodeService nodeService = mock(INodeService.class);
    private final IPermissionService permissionService = mock(IPermissionService.class);
    private final IFileFolderService fileFolderService = mock(IFileFolderService.class);
    private final ISiteService siteService = mock(ISiteService.class);
    private final ServiceRegistry serviceRegistry = mock(ServiceRegistry.class);

    @Test
    void listsTheSitesOfTheCurrentUserRetrievingOnlyWhatIsAskedFor() throws IOException {
        MutableAuthenticationService authenticationService = mock(MutableAuthenticationService.class);
        when(serviceRegistry.getAuthenticationService()).thenReturn(authenticationService);
        when(authenticationService.getCurrentUserName()).thenReturn("jdoe");
        when(siteService.getUserSites("jdoe")).thenReturn(List.of(new TestSite()));
        when(permissionService.hasPermission(SITE_REF, IPermissionService.READ)).thenReturn(true);
        when(nodeService.exists(SITE_REF)).thenReturn(true);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        WebScriptResponse res = mock(WebScriptResponse.class);
        when(res.getOutputStream()).thenReturn(out);

        webScript().execute(request(Map.of("retrieveMetadata", "true", "retrievePath", "false")), res);

        verify(nodeService).getMetadata(SITE_REF);
        verify(fileFolderService, never()).getPath(any());
        verify(permissionService, never()).getPermissions(any());
        verify(res).setStatus(200);
        verify(res).setContentType("application/json");
        verify(res).setHeader("Cache-Control", "no-cache");
        JsonNode body = new ObjectMapper().readTree(out.toString(StandardCharsets.UTF_8));
        assertEquals(1, body.size());
        assertEquals("my-site", body.get(0).get("site").get("shortName").asText());
        assertTrue(body.get(0).has("nodeInfo"));
    }

    @Test
    void booleanParametersAcceptSpringsValuesAndRejectOthers() {
        assertEquals(false, MySitesWebScript.booleanParameter(request(Map.of()), "retrievePath"));
        assertEquals(false, MySitesWebScript.booleanParameter(request(Map.of("retrievePath", "")), "retrievePath"));
        assertEquals(true, MySitesWebScript.booleanParameter(request(Map.of("retrievePath", "YES")), "retrievePath"));
        assertEquals(false, MySitesWebScript.booleanParameter(request(Map.of("retrievePath", "0")), "retrievePath"));

        WebScriptException e = assertThrows(WebScriptException.class,
                () -> webScript().execute(request(Map.of("retrievePath", "maybe")), mock(WebScriptResponse.class)));
        assertEquals(400, e.getStatus());
        verify(siteService, never()).getUserSites(any());
    }

    private MySitesWebScript webScript() {
        return new MySitesWebScript(nodeService, permissionService, fileFolderService, siteService, serviceRegistry);
    }

    private static WebScriptRequest request(Map<String, String> parameters) {
        WebScriptRequest req = mock(WebScriptRequest.class);
        parameters.forEach((name, value) -> when(req.getParameter(name)).thenReturn(value));
        return req;
    }

    private static class TestSite implements ISite {

        public NodeRef getNodeRef() {
            return SITE_REF;
        }

        public String getShortName() {
            return "my-site";
        }

        public String getTitle() {
            return "My site";
        }

        public String getDescription() {
            return null;
        }

        public boolean isPublic() {
            return true;
        }

        public Map<String, NodeRef> getComponents() {
            return Map.of();
        }
    }
}
