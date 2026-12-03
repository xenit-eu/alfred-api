package eu.xenit.alfred.api.rest.staging.workflow;

import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import eu.xenit.alfred.api.workflow.IWorkflowService;
import eu.xenit.alfred.api.workflow.model.WorkflowOrTaskChanges;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

@Component("webscript.eu.xenit.alfred.api.rest.staging.workflow.workflow.put")
public class WorkflowPutWebScript extends AbstractWebScript {

    private final IWorkflowService workflowService;

    public WorkflowPutWebScript(IWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        WorkflowOrTaskChanges changes = JsonRequests.readBody(req, WorkflowOrTaskChanges.class);
        String id = WebScriptRequests.templateVar(req, "id");
        JsonResponses.writeJsonOrEmpty(res, workflowService.updateWorkflow(id, changes));
    }
}
