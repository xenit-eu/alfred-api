package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * GET /apix/v1/nodes/{space}/{store}/{guid}/exists: whether a node exists.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.exists.get")
public class ExistsGetWebScript extends AbstractWebScript {

    private final INodeService nodeService;

    public ExistsGetWebScript(INodeService nodeService) {
        this.nodeService = nodeService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> JsonResponses.writeJson(res, nodeService.exists(nodeRef)));
    }
}
