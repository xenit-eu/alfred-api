package eu.xenit.alfred.api.rest.staging.workflow;

import eu.xenit.alfred.api.workflow.IWorkflowService;
import eu.xenit.alfred.api.workflow.model.WorkflowDefinition;
import eu.xenit.alfred.api.workflow.model.WorkflowDefinitionList;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component("webscript.eu.xenit.alfred.api.rest.staging.workflow.definitions.get")
public class WorkflowDefinitionsGetWebScript extends AbstractWebScript {

    private final IWorkflowService workflowService;

    public WorkflowDefinitionsGetWebScript(@Qualifier(WorkflowRequests.WORKFLOW_SERVICE) IWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        List<WorkflowDefinition> definitions = workflowService.getAllDefinitions();

        Set<String> exclude = excludedNames(req);
        if (!exclude.isEmpty()) {
            definitions.removeIf(workflowDefinition -> exclude.contains(workflowDefinition.name));
        }

        WorkflowRequests.writeJsonOrEmpty(res, new WorkflowDefinitionList(definitions));
    }

    /**
     * Like Spring's {@code @RequestParam String[] exclude}: either repeated parameters, or a single comma-separated
     * one ({@code ?exclude=a,b}) with each name trimmed.
     */
    static Set<String> excludedNames(WebScriptRequest req) {
        String[] values = req.getParameterValues("exclude");
        if (values == null || values.length == 0) {
            return Set.of();
        }
        if (values.length == 1) {
            return Arrays.stream(StringUtils.commaDelimitedListToStringArray(values[0]))
                    .map(String::trim)
                    .collect(Collectors.toSet());
        }
        return new HashSet<>(Arrays.asList(values));
    }
}