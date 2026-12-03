package eu.xenit.alfred.api.rest.webscript;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import eu.xenit.alfred.api.data.NodeRef;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.extensions.webscripts.Match;
import org.springframework.extensions.webscripts.WebScriptRequest;

class WebScriptRequestsTest {

    @Test
    void templateVarReturnsTheValueOrNull() {
        WebScriptRequest req = request(Map.of("qname", "{http://www.alfresco.org/model/content/1.0}name"));

        assertEquals("{http://www.alfresco.org/model/content/1.0}name", WebScriptRequests.templateVar(req, "qname"));
        assertNull(WebScriptRequests.templateVar(req, "missing"));
    }

    @Test
    void nodeRefIsBuiltFromSpaceStoreAndGuid() {
        WebScriptRequest req = request(Map.of("space", "workspace", "store", "SpacesStore", "guid", "abc"));

        assertEquals(new NodeRef("workspace://SpacesStore/abc"), WebScriptRequests.nodeRef(req));
    }

    private static WebScriptRequest request(Map<String, String> vars) {
        WebScriptRequest req = mock(WebScriptRequest.class);
        when(req.getServiceMatch()).thenReturn(new Match("/template", vars, "/"));
        return req;
    }
}
