package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import java.util.List;
import org.alfresco.repo.security.permissions.AccessDeniedException;
import org.alfresco.service.cmr.repository.InvalidNodeRefException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * GET /apix/v1/nodes/{space}/{store}/{guid}/ancestors?root=: the ancestors of a node, nearest first, up to and
 * including the optional root. A missing or unreadable node is answered with the exception message as plain text.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.ancestors.get")
public class AncestorsGetWebScript extends AbstractWebScript {

    private static final Logger logger = LoggerFactory.getLogger(AncestorsGetWebScript.class);

    private final INodeService nodeService;

    public AncestorsGetWebScript(INodeService nodeService) {
        this.nodeService = nodeService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        String root = req.getParameter("root");
        NodeRef rootRef = root == null ? null : new NodeRef(root);
        NodeResponses.handleExceptions(res, () -> {
            try {
                List<NodeRef> ancestors = nodeService.getAncestors(nodeRef, rootRef);
                JsonResponses.writeJson(res, new AncestorsObject(nodeRef, ancestors));
            } catch (InvalidNodeRefException e) {
                logger.debug("noderef does not exist", e);
                TextResponses.writeText(res, Status.STATUS_NOT_FOUND, e.getMessage());
            } catch (AccessDeniedException e) {
                logger.debug("access denied on noderef", e);
                TextResponses.writeText(res, Status.STATUS_FORBIDDEN, e.getMessage());
            }
        });
    }
}
