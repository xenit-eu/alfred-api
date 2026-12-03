package eu.xenit.alfred.api.rest.webscript;

import eu.xenit.alfred.api.data.NodeRef;
import org.springframework.extensions.webscripts.WebScriptRequest;

/**
 * Request values shared by several native web scripts.
 */
public final class WebScriptRequests {

    private WebScriptRequests() {
    }

    /** The node reference in the {@code {space}/{store}/{guid}} template variables. */
    public static NodeRef nodeRef(WebScriptRequest req) {
        return new NodeRef(templateVar(req, "space"), templateVar(req, "store"), templateVar(req, "guid"));
    }

    /** The value of a URI template variable, or {@code null} if the template has no such variable. */
    public static String templateVar(WebScriptRequest req, String name) {
        return req.getServiceMatch().getTemplateVars().get(name);
    }
}
