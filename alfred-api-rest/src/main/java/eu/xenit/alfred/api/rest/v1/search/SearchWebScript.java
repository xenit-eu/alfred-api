package eu.xenit.alfred.api.rest.v1.search;

import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.search.ISearchService;
import eu.xenit.alfred.api.search.SearchQuery;
import eu.xenit.alfred.api.search.SearchQueryResult;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

@Component("webscript.eu.xenit.alfred.api.rest.v1.search.search.post")
public class SearchWebScript extends AbstractWebScript {

    private final ISearchService searchService;

    public SearchWebScript(ISearchService searchService) {
        this.searchService = searchService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        SearchQuery query = JsonRequests.readBody(req, SearchQuery.class);

        SearchQueryResult result;
        try {
            result = searchService.query(query);
        } catch (IllegalArgumentException e) {
            // The search service rejects queries it cannot run (e.g. ordering on a multivalue property).
            TextResponses.writeText(res, Status.STATUS_BAD_REQUEST, String.valueOf(e.getMessage()));
            return;
        }
        JsonResponses.writeJson(res, result);
    }
}
