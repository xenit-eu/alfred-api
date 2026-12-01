package eu.xenit.alfred.api.rest.v1.comments;

import eu.xenit.alfred.api.comments.Comment;
import eu.xenit.alfred.api.comments.ICommentService;
import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.rest.v1.nodes.NodeResponses;
import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * POST /apix/v1/nodes/{space}/{store}/{guid}/comments: adds a comment to a node.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.comments.comments.post")
public class CommentAddWebScript extends AbstractWebScript {

    private final ICommentService commentService;
    private final INodeService nodeService;

    public CommentAddWebScript(ICommentService commentService, INodeService nodeService) {
        this.commentService = commentService;
        this.nodeService = nodeService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        Comment newComment = JsonRequests.readBody(req, Comment.class);
        NodeRef target = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            if (!nodeService.exists(target)) {
                NodeResponses.writeNotFound(res, target);
                return;
            }
            JsonResponses.writeJson(res, commentService.addNewComment(target, newComment.getContent()));
        });
    }
}
