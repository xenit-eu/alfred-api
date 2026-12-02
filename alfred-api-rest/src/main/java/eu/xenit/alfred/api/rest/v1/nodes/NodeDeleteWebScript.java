package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * DELETE /apix/v1/nodes/{space}/{store}/{guid}?permanently=: deletes a node, to the archive unless permanently is
 * "true".
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.node.delete")
public class NodeDeleteWebScript extends AbstractWebScript {

    private final INodeService nodeService;

    public NodeDeleteWebScript(INodeService nodeService) {
        this.nodeService = nodeService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        boolean permanently = "true".equals(req.getParameter("permanently"));
        NodeResponses.handleExceptions(res, () -> {
            if (nodeService.deleteNode(nodeRef, permanently)) {
                TextResponses.writeText(res, Status.STATUS_OK, "Node deleted.");
                return;
            }
            TextResponses.writeText(res, Status.STATUS_NOT_FOUND,
                    String.format("Failed to delete node, node does not exist: %s", nodeRef));
        });
    }
}
