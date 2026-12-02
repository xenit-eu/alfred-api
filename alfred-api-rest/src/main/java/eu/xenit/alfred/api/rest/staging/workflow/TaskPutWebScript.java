package eu.xenit.alfred.api.rest.staging.workflow;

import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.workflow.IWorkflowService;
import eu.xenit.alfred.api.workflow.model.Task;
import eu.xenit.alfred.api.workflow.model.WorkflowOrTaskChanges;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

@Component("webscript.eu.xenit.alfred.api.rest.staging.workflow.task.put")
public class TaskPutWebScript extends AbstractWebScript {

    private static final Logger logger = LoggerFactory.getLogger(TaskPutWebScript.class);

    private final IWorkflowService workflowService;

    public TaskPutWebScript(@Qualifier(WorkflowRequests.WORKFLOW_SERVICE) IWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        WorkflowOrTaskChanges changes = JsonRequests.readBody(req, WorkflowOrTaskChanges.class);
        String id = WorkflowRequests.templateVar(req, "id");
        Task task;
        try {
            task = workflowService.updateTask(id, changes);
        } catch (Exception e) {
            // Like the MVC implementation, any failure to update the task is a 409 without a body.
            logger.debug("Updating task {} failed", id, e);
            res.setStatus(Status.STATUS_CONFLICT);
            res.setHeader("Cache-Control", "no-cache");
            return;
        }
        WorkflowRequests.writeJsonOrEmpty(res, task);
    }
}