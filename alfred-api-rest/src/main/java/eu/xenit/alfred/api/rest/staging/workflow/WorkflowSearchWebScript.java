package eu.xenit.alfred.api.rest.staging.workflow;

import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.workflow.IWorkflowService;
import eu.xenit.alfred.api.workflow.search.TaskOrWorkflowSearchResult;
import eu.xenit.alfred.api.workflow.search.WorkflowSearchQuery;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

@Component("webscript.eu.xenit.alfred.api.rest.staging.workflow.workflows-search.post")
public class WorkflowSearchWebScript extends AbstractWebScript {

    private static final Logger logger = LoggerFactory.getLogger(WorkflowSearchWebScript.class);

    private final IWorkflowService workflowService;

    public WorkflowSearchWebScript(@Qualifier(WorkflowRequests.WORKFLOW_SERVICE) IWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        WorkflowSearchQuery query = JsonRequests.readBody(req, WorkflowSearchQuery.class);
        TaskOrWorkflowSearchResult result = workflowService.searchWorkflows(query);
        logger.debug("Found results for workflows, # of results: {}", result.results.size());
        result.getFacets().CheckValidity();
        WorkflowRequests.writeJsonOrEmpty(res, result);
    }
}