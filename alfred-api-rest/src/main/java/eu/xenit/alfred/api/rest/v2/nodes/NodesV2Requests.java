package eu.xenit.alfred.api.rest.v2.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import java.util.Map;
import org.springframework.extensions.webscripts.WebScriptRequest;

/**
 * Request handling shared by the v2 node web scripts.
 */
final class NodesV2Requests {

    private NodesV2Requests() {
    }

    /** Builds the node reference from the {space}/{store}/{guid} template variables. */
    static NodeRef nodeRef(WebScriptRequest req) {
        Map<String, String> vars = req.getServiceMatch().getTemplateVars();
        return new NodeRef(vars.get("space"), vars.get("store"), vars.get("guid"));
    }
}
