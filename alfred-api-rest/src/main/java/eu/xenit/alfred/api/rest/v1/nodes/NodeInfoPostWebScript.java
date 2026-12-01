package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.filefolder.IFileFolderService;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * POST /apix/v1/nodes/nodeInfo: the info of several nodes. Nodes that do not exist or that the caller may not read are
 * left out.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.nodeinfo.post")
public class NodeInfoPostWebScript extends AbstractWebScript {

    private final INodeService nodeService;
    private final IPermissionService permissionService;
    private final IFileFolderService fileFolderService;

    public NodeInfoPostWebScript(INodeService nodeService, IPermissionService permissionService,
            IFileFolderService fileFolderService) {
        this.nodeService = nodeService;
        this.permissionService = permissionService;
        this.fileFolderService = fileFolderService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeInfoRequest nodeInfoRequest = JsonRequests.readBody(req, NodeInfoRequest.class);
        NodeResponses.handleExceptions(res, () -> JsonResponses.writeJson(res,
                NodeInfos.nodeRefToNodeInfo(nodeInfoRequest, fileFolderService, nodeService, permissionService)));
    }
}
