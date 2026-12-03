package eu.xenit.alfred.api.rest.v1.comments;

import eu.xenit.alfred.api.comments.ICommentService;
import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.rest.v1.nodes.NodeResponses;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * DELETE /apix/v1/comments/{space}/{store}/{guid}: deletes a comment.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.comments.comment.delete")
public class CommentDeleteWebScript extends AbstractWebScript {

    private final ICommentService commentService;
    private final INodeService nodeService;

    public CommentDeleteWebScript(ICommentService commentService, INodeService nodeService) {
        this.commentService = commentService;
        this.nodeService = nodeService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeRef comment = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            if (!nodeService.exists(comment)) {
                NodeResponses.writeNotFound(res, comment);
                return;
            }
            commentService.deleteComment(comment);
            TextResponses.writeText(res, Status.STATUS_OK, String.format("Comment %s deleted", comment));
        });
    }
}
