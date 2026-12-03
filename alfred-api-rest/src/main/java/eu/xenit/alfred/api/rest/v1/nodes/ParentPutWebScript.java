package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.exceptions.FileExistsException;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.alfresco.service.cmr.repository.DuplicateChildNodeNameException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * PUT /apix/v1/nodes/{space}/{store}/{guid}/parent: moves a node to another parent and returns its node reference.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.parent.put")
public class ParentPutWebScript extends AbstractWebScript {

    private final INodeService nodeService;

    public ParentPutWebScript(INodeService nodeService) {
        this.nodeService = nodeService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        ChangeParentOptions location = JsonRequests.readBody(req, ChangeParentOptions.class);
        NodeRef nodeToMove = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            NodeRef moved;
            try {
                moved = nodeService.moveNode(nodeToMove, new NodeRef(location.getParent()));
            } catch (org.alfresco.service.cmr.model.FileExistsException e) {
                throw new FileExistsException(nodeToMove, new NodeRef(e.getParentNodeRef().toString()), e.getName());
            } catch (DuplicateChildNodeNameException e) {
                // The move itself reports a name clash with this exception.
                throw new FileExistsException(nodeToMove, new NodeRef(e.getParentNodeRef().toString()), e.getName());
            }
            JsonResponses.writeJson(res, moved);
        });
    }
}
