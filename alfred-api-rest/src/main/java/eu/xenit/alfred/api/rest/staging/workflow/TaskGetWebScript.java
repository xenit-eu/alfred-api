package eu.xenit.alfred.api.rest.staging.workflow;

import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import eu.xenit.alfred.api.workflow.IWorkflowService;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * Looks up the task but answers with an empty 200: the task info is not returned.
 */
@Component("webscript.eu.xenit.alfred.api.rest.staging.workflow.task.get")
public class TaskGetWebScript extends AbstractWebScript {

    private final IWorkflowService workflowService;

    public TaskGetWebScript(IWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) {
        workflowService.getTaskInfo(WebScriptRequests.templateVar(req, "id"));
        TextResponses.writeEmpty(res);
    }
}
