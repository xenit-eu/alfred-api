package eu.xenit.alfred.api.rest.v1.comments;

import eu.xenit.alfred.api.comments.ICommentService;
import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.rest.v1.nodes.NodeResponses;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.alfresco.repo.security.permissions.AccessDeniedException;
import org.alfresco.service.cmr.security.PermissionService;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * GET /apix/v1/comments/{space}/{store}/{guid}: a single comment.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.comments.comment.get")
public class CommentGetWebScript extends AbstractWebScript {

    private final ICommentService commentService;
    private final INodeService nodeService;
    private final IPermissionService permissionService;

    public CommentGetWebScript(ICommentService commentService, INodeService nodeService,
            IPermissionService permissionService) {
        this.commentService = commentService;
        this.nodeService = nodeService;
        this.permissionService = permissionService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeRef comment = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            if (!nodeService.exists(comment)) {
                NodeResponses.writeNotFound(res, comment);
                return;
            }
            if (!permissionService.hasPermission(comment, PermissionService.READ)) {
                throw new AccessDeniedException(
                        String.format("User does not have permission to read the comment node %s", comment));
            }
            JsonResponses.writeJson(res, commentService.getComment(comment));
        });
    }
}
