package eu.xenit.alfred.api.rest.staging.workflow;

import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import eu.xenit.alfred.api.workflow.IWorkflowService;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

@Component("webscript.eu.xenit.alfred.api.rest.staging.workflow.definition.get")
public class WorkflowDefinitionGetWebScript extends AbstractWebScript {

    private final IWorkflowService workflowService;

    public WorkflowDefinitionGetWebScript(IWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        String name = WebScriptRequests.templateVar(req, "name");
        JsonResponses.writeJsonOrEmpty(res, workflowService.getWorkflowDefinition(name));
    }
}
