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
 * PUT /apix/v1/comments/{space}/{store}/{guid}: replaces the content of a comment.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.comments.comment.put")
public class CommentUpdateWebScript extends AbstractWebScript {

    private final ICommentService commentService;
    private final INodeService nodeService;

    public CommentUpdateWebScript(ICommentService commentService, INodeService nodeService) {
        this.commentService = commentService;
        this.nodeService = nodeService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        Comment newComment = JsonRequests.readBody(req, Comment.class);
        NodeRef comment = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            if (!nodeService.exists(comment)) {
                NodeResponses.writeNotFound(res, comment);
                return;
            }
            JsonResponses.writeJson(res, commentService.updateComment(comment, newComment.getContent()));
        });
    }
}
