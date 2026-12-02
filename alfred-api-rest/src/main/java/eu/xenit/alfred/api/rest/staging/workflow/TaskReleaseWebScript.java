package eu.xenit.alfred.api.rest.staging.workflow;

import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.workflow.IWorkflowService;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

@Component("webscript.eu.xenit.alfred.api.rest.staging.workflow.release.post")
public class TaskReleaseWebScript extends AbstractWebScript {

    private static final Logger logger = LoggerFactory.getLogger(TaskReleaseWebScript.class);

    private final IWorkflowService workflowService;

    public TaskReleaseWebScript(@Qualifier(WorkflowRequests.WORKFLOW_SERVICE) IWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        WorkflowReleaseBody body = JsonRequests.readBody(req, WorkflowReleaseBody.class);
        logger.debug("Releasing task {}", body);
        WorkflowRequests.writeJsonOrEmpty(res, workflowService.releaseWorkflowTask(body.getId()));
    }
}