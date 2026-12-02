package eu.xenit.alfred.api.rest.staging.workflow;

import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.workflow.IWorkflowService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/** Ends a task by following the given transition. */
@Component("webscript.eu.xenit.alfred.api.rest.staging.workflow.task-end.post")
public class TaskEndWebScript extends AbstractWebScript {

    private final IWorkflowService workflowService;

    public TaskEndWebScript(@Qualifier(WorkflowRequests.WORKFLOW_SERVICE) IWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) {
        workflowService.endTask(WorkflowRequests.templateVar(req, "id"),
                WorkflowRequests.templateVar(req, "transition"));
        TextResponses.writeEmpty(res);
    }
}