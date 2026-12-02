package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * POST /apix/v1/nodes/{space}/{store}/{guid}/acl/inheritFromParent: sets whether a node inherits its parent's
 * permissions.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.inherit-from-parent.post")
public class InheritFromParentPostWebScript extends AbstractWebScript {

    private final IPermissionService permissionService;

    public InheritFromParentPostWebScript(IPermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        InheritFromParent inherit = JsonRequests.readBody(req, InheritFromParent.class);
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            permissionService.setInheritParentPermissions(nodeRef, inherit.isInheritFromParent());
            TextResponses.writeEmpty(res);
        });
    }
}
