package eu.xenit.alfred.api.rest.webscript;

import eu.xenit.alfred.api.data.NodeRef;
import java.util.Map;
import org.springframework.extensions.webscripts.WebScriptRequest;

/**
 * Request values shared by several native web scripts.
 */
public final class WebScriptRequests {

    private WebScriptRequests() {
    }

    /** The node reference in the {@code {space}/{store}/{guid}} template variables. */
    public static NodeRef nodeRef(WebScriptRequest req) {
        Map<String, String> vars = req.getServiceMatch().getTemplateVars();
        return new NodeRef(vars.get("space"), vars.get("store"), vars.get("guid"));
    }
}
