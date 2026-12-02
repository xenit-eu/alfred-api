package eu.xenit.alfred.api.rest.staging.workflow;

import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import java.io.IOException;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;

final class WorkflowRequests {

    static final String WORKFLOW_SERVICE = "eu.xenit.alfred.api.workflow.IWorkflowService";

    private WorkflowRequests() {
    }

    static String templateVar(WebScriptRequest req, String name) {
        return req.getServiceMatch().getTemplateVars().get(name);
    }

    /** Writes the body as JSON, or an empty 200 for {@code null}, like MVC's {@code ResponseEntity.ok(null)}. */
    static void writeJsonOrEmpty(WebScriptResponse res, Object body) throws IOException {
        if (body == null) {
            TextResponses.writeEmpty(res);
        } else {
            JsonResponses.writeJson(res, body);
        }
    }
}