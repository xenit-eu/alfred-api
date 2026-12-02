package eu.xenit.alfred.api.rest.staging.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.xenit.alfred.api.workflow.IWorkflowService;
import eu.xenit.alfred.api.workflow.model.Task;
import eu.xenit.alfred.api.workflow.model.WorkflowDefinition;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.extensions.surf.util.Content;
import org.springframework.extensions.webscripts.Match;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;

class WorkflowWebScriptsTest {

    private final IWorkflowService workflowService = mock(IWorkflowService.class);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    @Test
    void definitionsLeaveOutTheCommaSeparatedExcludedNames() throws IOException {
        when(workflowService.getAllDefinitions())
                .thenReturn(new ArrayList<>(List.of(definition("a"), definition("b"), definition("c"))));
        WebScriptRequest req = mock(WebScriptRequest.class);
        when(req.getParameterValues("exclude")).thenReturn(new String[]{"a, c"});
        WebScriptResponse res = response();

        new WorkflowDefinitionsGetWebScript(workflowService).execute(req, res);

        verify(res).setStatus(200);
        JsonNode data = new ObjectMapper().readTree(out.toString(StandardCharsets.UTF_8)).get("data");
        assertEquals(1, data.size());
        assertEquals("b", data.get(0).get("name").asText());
    }

    @Test
    void missingDefinitionIsAnEmpty200() throws IOException {
        WebScriptResponse res = response();

        new WorkflowDefinitionGetWebScript(workflowService)
                .execute(templateRequest(Map.of("name", "activiti$missing")), res);

        verify(res).setStatus(200);
        verify(res, never()).setContentType(anyString());
        assertEquals(0, out.size());
    }

    @Test
    void claimWithoutUserNameClaimsForTheCurrentUser() throws IOException {
        Task task = new Task();
        task.setId("activiti$42");
        when(workflowService.claimWorkflowTask("activiti$42")).thenReturn(task);
        WebScriptResponse res = response();

        new TaskClaimWebScript(workflowService).execute(jsonRequest("{\"id\":\"activiti$42\"}"), res);

        verify(workflowService, never()).claimWorkflowTask(anyString(), anyString());
        verify(res).setStatus(200);
        assertEquals("activiti$42", new ObjectMapper().readTree(out.toString(StandardCharsets.UTF_8)).get("id").asText());
    }

    @Test
    void failingTaskUpdateIsAnEmpty409() throws IOException {
        when(workflowService.updateTask(any(), any())).thenThrow(new IllegalStateException("not allowed"));
        WebScriptRequest req = jsonRequest("{}");
        Match match = new Match("/apix/tasks/{id}", Map.of("id", "activiti$42"), "/apix/tasks/");
        when(req.getServiceMatch()).thenReturn(match);
        WebScriptResponse res = response();

        new TaskPutWebScript(workflowService).execute(req, res);

        verify(res).setStatus(409);
        assertEquals(0, out.size());
    }

    private static WorkflowDefinition definition(String name) {
        WorkflowDefinition definition = new WorkflowDefinition();
        definition.name = name;
        return definition;
    }

    private static WebScriptRequest templateRequest(Map<String, String> templateVars) {
        WebScriptRequest req = mock(WebScriptRequest.class);
        when(req.getServiceMatch()).thenReturn(new Match("", templateVars, ""));
        return req;
    }

    private static WebScriptRequest jsonRequest(String body) throws IOException {
        WebScriptRequest req = mock(WebScriptRequest.class);
        when(req.getContentType()).thenReturn("application/json");
        Content content = mock(Content.class);
        when(content.getInputStream()).thenReturn(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
        when(req.getContent()).thenReturn(content);
        return req;
    }

    private WebScriptResponse response() throws IOException {
        WebScriptResponse res = mock(WebScriptResponse.class);
        when(res.getOutputStream()).thenReturn(out);
        return res;
    }
}