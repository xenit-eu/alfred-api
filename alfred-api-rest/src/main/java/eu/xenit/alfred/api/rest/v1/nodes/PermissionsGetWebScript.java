package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * GET /apix/v1/nodes/{space}/{store}/{guid}/permissions: the permissions of the current user on a node.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.permissions.get")
public class PermissionsGetWebScript extends AbstractWebScript {

    private final IPermissionService permissionService;

    public PermissionsGetWebScript(IPermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> JsonResponses.writeJson(res, permissionService.getPermissions(nodeRef)));
    }
}
