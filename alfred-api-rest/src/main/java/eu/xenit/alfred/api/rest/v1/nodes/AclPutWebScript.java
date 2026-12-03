package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.permissions.NodePermission;
import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * PUT /apix/v1/nodes/{space}/{store}/{guid}/acl: replaces the access control list of a node. A body without an
 * ownAccessList is an empty 400.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.acl.put")
public class AclPutWebScript extends AbstractWebScript {

    private final IPermissionService permissionService;

    public AclPutWebScript(IPermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        ChangeAclsOptions options = JsonRequests.readBody(req, ChangeAclsOptions.class);
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            if (options.getOwnAccessList() == null) {
                TextResponses.writeEmpty(res, Status.STATUS_BAD_REQUEST);
                return;
            }
            Set<NodePermission.Access> accessList = new HashSet<>();
            for (ChangeAclsOptions.Access access : options.getOwnAccessList()) {
                NodePermission.Access a = new NodePermission.Access();
                a.setAllowed(access.allowed);
                a.setAuthority(access.authority);
                a.setPermission(access.permission);
                accessList.add(a);
            }
            NodePermission permissions = new NodePermission();
            permissions.setInheritFromParent(options.isInheritFromParent());
            permissions.setOwnAccessList(accessList);
            permissionService.setNodePermissions(nodeRef, permissions);
            TextResponses.writeEmpty(res);
        });
    }
}
