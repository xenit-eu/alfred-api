package eu.xenit.alfred.api.rest.v2.nodes;

import eu.xenit.alfred.api.filefolder.IFileFolderService;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.rest.v1.AlfredApiV1Webscript;
import eu.xenit.alfred.api.rest.v1.nodes.NodeInfo;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * GET /apix/v2/nodes/{space}/{store}/{guid}: all info (metadata, permissions, associations, path) of a node.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v2.nodes.node.get")
public class NodeInfoGetWebScript extends AbstractWebScript {

    private final INodeService nodeService;
    private final IPermissionService permissionService;
    private final IFileFolderService fileFolderService;

    public NodeInfoGetWebScript(INodeService nodeService, IPermissionService permissionService,
            IFileFolderService fileFolderService) {
        this.nodeService = nodeService;
        this.permissionService = permissionService;
        this.fileFolderService = fileFolderService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeInfo nodeInfo = AlfredApiV1Webscript.nodeRefToNodeInfo(NodesV2Requests.nodeRef(req), fileFolderService,
                nodeService, permissionService);
        if (nodeInfo == null) {
            // The node does not exist or is not readable: an empty 200, as MVC did for a null body.
            TextResponses.writeEmpty(res);
            return;
        }
        JsonResponses.writeJson(res, nodeInfo);
    }
}