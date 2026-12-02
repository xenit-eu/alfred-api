package eu.xenit.alfred.api.rest.staging.workflow;

import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.workflow.IWorkflowService;
import eu.xenit.alfred.api.workflow.model.Task;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

@Component("webscript.eu.xenit.alfred.api.rest.staging.workflow.claim.post")
public class TaskClaimWebScript extends AbstractWebScript {

    private static final Logger logger = LoggerFactory.getLogger(TaskClaimWebScript.class);

    private final IWorkflowService workflowService;

    public TaskClaimWebScript(@Qualifier(WorkflowRequests.WORKFLOW_SERVICE) IWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        WorkflowClaimsBody body = JsonRequests.readBody(req, WorkflowClaimsBody.class);
        Task task;
        if (body.getUserName() != null) {
            logger.debug("Setting owner of task with id {} to {}", body.getId(), body.getUserName());
            task = workflowService.claimWorkflowTask(body.getId(), body.getUserName());
        } else {
            logger.debug("Setting owner of task with id {} to the current user", body.getId());
            task = workflowService.claimWorkflowTask(body.getId());
        }
        WorkflowRequests.writeJsonOrEmpty(res, task);
    }
}