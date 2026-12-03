package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.data.QName;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptException;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * DELETE /apix/v1/nodes/{space}/{store}/{guid}/associations?target=&type=: removes a peer association.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.associations.delete")
public class AssociationsDeleteWebScript extends AbstractWebScript {

    private final INodeService nodeService;

    public AssociationsDeleteWebScript(INodeService nodeService) {
        this.nodeService = nodeService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeRef target = new NodeRef(requiredParameter(req, "target"));
        QName type = new QName(requiredParameter(req, "type"));
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            nodeService.removeAssociation(nodeRef, target, type);
            TextResponses.writeEmpty(res);
        });
    }

    private static String requiredParameter(WebScriptRequest req, String name) {
        String value = req.getParameter(name);
        if (value == null) {
            throw new WebScriptException(Status.STATUS_BAD_REQUEST,
                    "Required request parameter '" + name + "' is not present");
        }
        return value;
    }
}
