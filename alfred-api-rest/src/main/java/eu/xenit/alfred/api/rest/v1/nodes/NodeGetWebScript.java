package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.filefolder.IFileFolderService;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.alfresco.service.cmr.repository.InvalidNodeRefException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptException;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * GET /apix/v1/nodes/{space}/{store}/{guid}: the info of a node.
 * <p>
 * A missing or unreadable node is a 401, as the read permission check fails for both; a node that disappears while
 * its info is gathered is a 404, as is an unknown deeper path.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.node.get")
public class NodeGetWebScript extends AbstractWebScript {

    private static final Logger logger = LoggerFactory.getLogger(NodeGetWebScript.class);

    private final INodeService nodeService;
    private final IPermissionService permissionService;
    private final IFileFolderService fileFolderService;

    public NodeGetWebScript(INodeService nodeService, IPermissionService permissionService,
            IFileFolderService fileFolderService) {
        this.nodeService = nodeService;
        this.permissionService = permissionService;
        this.fileFolderService = fileFolderService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        // URI variables may span '/', so this route also receives unknown deeper paths, such as .../{guid}/unknown.
        if (WebScriptRequests.templateVar(req, "guid").contains("/")) {
            throw new WebScriptException(Status.STATUS_NOT_FOUND, "Unknown resource: " + req.getServicePath());
        }
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            try {
                NodeInfo nodeInfo = NodeInfos.nodeRefToNodeInfo(nodeRef, fileFolderService, nodeService,
                        permissionService);
                if (nodeInfo != null) {
                    JsonResponses.writeJson(res, nodeInfo);
                    return;
                }
                TextResponses.writeText(res, Status.STATUS_UNAUTHORIZED,
                        String.format("Insufficient permissions for node %s", nodeRef));
            } catch (InvalidNodeRefException e) {
                logger.debug("Failed to get node info, node does not exist: {}", nodeRef, e);
                TextResponses.writeText(res, Status.STATUS_NOT_FOUND, "Failed to get node info, node does not exist.");
            }
        });
    }
}
