package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * POST /apix/v1/nodes/{space}/{store}/{guid}/associations: creates a peer association from the node to a target.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.associations.post")
public class AssociationsPostWebScript extends AbstractWebScript {

    private final INodeService nodeService;

    public AssociationsPostWebScript(INodeService nodeService) {
        this.nodeService = nodeService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        CreateAssociationOptions options = JsonRequests.readBody(req, CreateAssociationOptions.class);
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            nodeService.createAssociation(nodeRef, options.getTarget(), options.getType());
            TextResponses.writeEmpty(res);
        });
    }
}
