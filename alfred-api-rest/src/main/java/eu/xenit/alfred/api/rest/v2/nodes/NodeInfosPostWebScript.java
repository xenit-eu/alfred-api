package eu.xenit.alfred.api.rest.v2.nodes;

import eu.xenit.alfred.api.filefolder.IFileFolderService;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.rest.v1.AlfredApiV1Webscript;
import eu.xenit.alfred.api.rest.v1.nodes.NodeInfoRequest;
import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * POST /apix/v2/nodes/nodeInfo: the info of several nodes. Nodes that do not exist or are not readable are left out.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v2.nodes.nodeinfo.post")
public class NodeInfosPostWebScript extends AbstractWebScript {

    private final INodeService nodeService;
    private final IPermissionService permissionService;
    private final IFileFolderService fileFolderService;

    public NodeInfosPostWebScript(INodeService nodeService, IPermissionService permissionService,
            IFileFolderService fileFolderService) {
        this.nodeService = nodeService;
        this.permissionService = permissionService;
        this.fileFolderService = fileFolderService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeInfoRequest nodeInfoRequest = JsonRequests.readBody(req, NodeInfoRequest.class);
        // Deliberately the v1 lookup, as in the MVC implementation.
        JsonResponses.writeJson(res, AlfredApiV1Webscript.nodeRefToNodeInfo(nodeInfoRequest, fileFolderService,
                nodeService, permissionService));
    }
}