package eu.xenit.alfred.api.rest.staging.workflow;

import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import eu.xenit.alfred.api.workflow.IWorkflowService;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptException;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/** Generates test workflows for a user. */
@Component("webscript.eu.xenit.alfred.api.rest.staging.workflow.generate.get")
public class WorkflowGenerateWebScript extends AbstractWebScript {

    private final IWorkflowService workflowService;

    public WorkflowGenerateWebScript(IWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) {
        String amount = WebScriptRequests.templateVar(req, "amount");
        int parsedAmount;
        try {
            parsedAmount = Integer.parseInt(amount);
        } catch (NumberFormatException e) {
            // Spring answered a non-integer int path variable with a 400.
            throw new WebScriptException(Status.STATUS_BAD_REQUEST, "amount must be an integer, got '" + amount + "'");
        }
        workflowService.GenerateWorkflows(parsedAmount, WebScriptRequests.templateVar(req, "username"));
        TextResponses.writeEmpty(res);
    }
}
