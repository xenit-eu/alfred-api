package eu.xenit.alfred.api.rest.v1.comments;

import eu.xenit.alfred.api.comments.Conversation;
import eu.xenit.alfred.api.comments.ICommentService;
import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.rest.v1.nodes.NodeResponses;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.alfresco.service.cmr.security.PermissionService;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptException;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.NumberUtils;

/**
 * GET /apix/v1/nodes/{space}/{store}/{guid}/comments?skipcount=&pagesize=: a page of the comments on a node.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.comments.comments.get")
public class CommentsListWebScript extends AbstractWebScript {

    private static final int DEFAULT_SKIP_COUNT = 0;
    private static final int DEFAULT_PAGE_SIZE = 10;

    private final ICommentService commentService;
    private final INodeService nodeService;
    private final IPermissionService permissionService;

    public CommentsListWebScript(ICommentService commentService, INodeService nodeService,
            IPermissionService permissionService) {
        this.commentService = commentService;
        this.nodeService = nodeService;
        this.permissionService = permissionService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        int skipCount = intParameter(req, "skipcount", DEFAULT_SKIP_COUNT);
        int pageSize = intParameter(req, "pagesize", DEFAULT_PAGE_SIZE);
        NodeRef target = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            if (!nodeService.exists(target)) {
                NodeResponses.writeNotFound(res, target);
                return;
            }
            if (!permissionService.hasPermission(target, PermissionService.READ)) {
                NodeResponses.writeNotAuthorised(res);
                return;
            }
            Conversation comments = commentService.getComments(target, skipCount, pageSize);
            comments.setCreatable(permissionService.hasPermission(target, PermissionService.CREATE_CHILDREN));
            JsonResponses.writeJson(res, comments);
        });
    }

    /** Missing or empty is the default value; anything Spring's number parsing rejects is a 400. */
    private static int intParameter(WebScriptRequest req, String name, int defaultValue) {
        String value = req.getParameter(name);
        if (value == null || value.isEmpty()) {
            return defaultValue;
        }
        try {
            return NumberUtils.parseNumber(value, Integer.class);
        } catch (NumberFormatException e) {
            throw new WebScriptException(Status.STATUS_BAD_REQUEST,
                    "Parameter '" + name + "' must be an integer: " + value);
        }
    }
}
