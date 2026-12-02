package eu.xenit.alfred.api.rest.staging.workflow;

import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.workflow.IWorkflowService;
import eu.xenit.alfred.api.workflow.search.TaskSearchQuery;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

@Component("webscript.eu.xenit.alfred.api.rest.staging.workflow.tasks-search.post")
public class TaskSearchWebScript extends AbstractWebScript {

    private final IWorkflowService workflowService;

    public TaskSearchWebScript(@Qualifier(WorkflowRequests.WORKFLOW_SERVICE) IWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        TaskSearchQuery query = JsonRequests.readBody(req, TaskSearchQuery.class);
        WorkflowRequests.writeJsonOrEmpty(res, workflowService.searchTasks(query));
    }
}