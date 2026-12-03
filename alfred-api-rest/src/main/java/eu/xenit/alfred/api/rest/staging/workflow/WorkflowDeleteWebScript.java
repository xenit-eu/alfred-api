package eu.xenit.alfred.api.rest.staging.workflow;

import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import eu.xenit.alfred.api.workflow.IWorkflowService;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/** Cancels a workflow. */
@Component("webscript.eu.xenit.alfred.api.rest.staging.workflow.workflow.delete")
public class WorkflowDeleteWebScript extends AbstractWebScript {

    private final IWorkflowService workflowService;

    public WorkflowDeleteWebScript(IWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) {
        workflowService.cancelWorkflow(WebScriptRequests.templateVar(req, "id"));
        TextResponses.writeEmpty(res);
    }
}
