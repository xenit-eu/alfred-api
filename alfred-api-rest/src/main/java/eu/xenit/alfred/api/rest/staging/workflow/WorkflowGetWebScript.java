package eu.xenit.alfred.api.rest.staging.workflow;

import eu.xenit.alfred.api.workflow.IWorkflowService;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

@Component("webscript.eu.xenit.alfred.api.rest.staging.workflow.workflow.get")
public class WorkflowGetWebScript extends AbstractWebScript {

    private final IWorkflowService workflowService;

    public WorkflowGetWebScript(@Qualifier(WorkflowRequests.WORKFLOW_SERVICE) IWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        String id = WorkflowRequests.templateVar(req, "id");
        WorkflowRequests.writeJsonOrEmpty(res, workflowService.getWorkflowInfo(id));
    }
}