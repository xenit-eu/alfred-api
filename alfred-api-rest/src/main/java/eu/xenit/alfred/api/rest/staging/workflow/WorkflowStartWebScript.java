package eu.xenit.alfred.api.rest.staging.workflow;

import com.fasterxml.jackson.core.type.TypeReference;
import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import eu.xenit.alfred.api.workflow.IWorkflowService;
import java.io.IOException;
import java.io.Serializable;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

@Component("webscript.eu.xenit.alfred.api.rest.staging.workflow.workflow-start.post")
public class WorkflowStartWebScript extends AbstractWebScript {

    private static final Logger logger = LoggerFactory.getLogger(WorkflowStartWebScript.class);

    private final IWorkflowService workflowService;

    public WorkflowStartWebScript(IWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        Map<String, Serializable> variables = JsonRequests.readBody(req, new TypeReference<>() {
        });
        logger.debug("variables: {}", variables);
        String definitionId = WebScriptRequests.templateVar(req, "id");
        JsonResponses.writeJsonOrEmpty(res, workflowService.startWorkflow(definitionId, variables));
    }
}
