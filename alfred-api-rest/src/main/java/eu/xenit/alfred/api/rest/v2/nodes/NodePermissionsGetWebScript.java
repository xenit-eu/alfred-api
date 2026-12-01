package eu.xenit.alfred.api.rest.v2.nodes;

import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * GET /apix/v2/nodes/{space}/{store}/{guid}/permissions: the permissions of the current user on a node.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v2.nodes.permissions.get")
public class NodePermissionsGetWebScript extends AbstractWebScript {

    private final IPermissionService permissionService;

    public NodePermissionsGetWebScript(IPermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        JsonResponses.writeJson(res, permissionService.getPermissionsFast(NodesV2Requests.nodeRef(req)));
    }
}