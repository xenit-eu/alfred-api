package eu.xenit.alfred.api.rest.v1.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.xenit.alfred.api.search.ISearchService;
import eu.xenit.alfred.api.search.SearchQuery;
import eu.xenit.alfred.api.search.SearchQueryResult;
import eu.xenit.alfred.api.search.json.SearchNodeJsonParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.extensions.surf.util.Content;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;

/**
 * Created by jasper on 04/04/17.
 */

public class SearchWebscriptTest {

    private static final String QUERY = "{\"query\":{\"property\":{\"name\":\"cm:name\",\"value\":\"Company Home\"}},"
            + "\"paging\":{\"limit\":1,\"skip\":0},\"facets\":{\"enabled\":false}}";

    private final ISearchService searchService = mock(ISearchService.class);

    @Test
    public void Test() throws IOException {
        ObjectMapper m = new SearchNodeJsonParser().getObjectMapper();
        InputStream stream = new ByteArrayInputStream(QUERY.getBytes(StandardCharsets.UTF_8));
        SearchQuery q = m.readValue(stream, SearchQuery.class);
        Assertions.assertNotNull(q);
    }

    @Test
    void passesTheQueryToTheServiceAndWritesTheResult() throws IOException {
        SearchQueryResult result = new SearchQueryResult();
        result.setTotalResultCount(42);
        when(searchService.query(any())).thenReturn(result);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        WebScriptResponse res = responseWritingTo(out);

        new SearchWebScript(searchService).execute(requestWithBody(QUERY), res);

        ArgumentCaptor<SearchQuery> query = ArgumentCaptor.forClass(SearchQuery.class);
        verify(searchService).query(query.capture());
        assertEquals(1, query.getValue().getPaging().getLimit());
        assertEquals(false, query.getValue().getFacets().isEnabled());

        verify(res).setStatus(200);
        verify(res).setContentType("application/json");
        verify(res).setHeader("Cache-Control", "no-cache");
        assertEquals(42, new ObjectMapper().readTree(out.toString(StandardCharsets.UTF_8))
                .get("totalResultCount").asLong());
    }

    @Test
    void queryRejectedByTheServiceIs400WithTheMessage() throws IOException {
        when(searchService.query(any())).thenThrow(new IllegalArgumentException("cannot order on cm:taggable"));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        WebScriptResponse res = responseWritingTo(out);

        new SearchWebScript(searchService).execute(requestWithBody(QUERY), res);

        verify(res).setStatus(400);
        verify(res).setContentType("text/plain;charset=UTF-8");
        assertEquals("cannot order on cm:taggable", out.toString(StandardCharsets.UTF_8));
    }

    private static WebScriptRequest requestWithBody(String body) throws IOException {
        WebScriptRequest req = mock(WebScriptRequest.class);
        when(req.getContentType()).thenReturn("application/json");
        Content content = mock(Content.class);
        when(content.getInputStream()).thenReturn(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
        when(req.getContent()).thenReturn(content);
        return req;
    }

    private static WebScriptResponse responseWritingTo(ByteArrayOutputStream out) throws IOException {
        WebScriptResponse res = mock(WebScriptResponse.class);
        when(res.getOutputStream()).thenReturn(out);
        return res;
    }
}