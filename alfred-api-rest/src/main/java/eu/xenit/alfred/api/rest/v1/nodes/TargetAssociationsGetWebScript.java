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
 * GET /apix/v1/nodes/{space}/{store}/{guid}/associations/targets: the target (peer) associations of a node.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.target-associations.get")
public class TargetAssociationsGetWebScript extends AbstractWebScript {

    private final INodeService nodeService;

    public TargetAssociationsGetWebScript(INodeService nodeService) {
        this.nodeService = nodeService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, nodeRef,
                () -> JsonResponses.writeJson(res, nodeService.getTargetAssociations(nodeRef)));
    }
}
