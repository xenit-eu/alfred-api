package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * DELETE /apix/v1/nodes/{space}/{store}/{guid}/permissions/authority/{authority}/permission/{permission}: removes a
 * permission on a node from an authority.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.permission.delete")
public class PermissionDeleteWebScript extends AbstractWebScript {

    private final IPermissionService permissionService;

    public PermissionDeleteWebScript(IPermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        String authority = WebScriptRequests.templateVar(req, "authority");
        String permission = WebScriptRequests.templateVar(req, "permission");
        NodeResponses.handleExceptions(res, () -> {
            permissionService.deletePermission(nodeRef, authority, permission);
            TextResponses.writeEmpty(res);
        });
    }
}
