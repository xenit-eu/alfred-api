package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.ContentInputStream;
import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * GET /apix/v1/nodes/{space}/{store}/{guid}/content: the content of a node, streamed with its mimetype as the
 * Content-Type.
 * <p>
 * Read-only responses are not buffered, so the content is streamed.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.content.get")
public class ContentGetWebScript extends AbstractWebScript {

    private final INodeService nodeService;

    public ContentGetWebScript(INodeService nodeService) {
        this.nodeService = nodeService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            ContentInputStream content = nodeService.getContent(nodeRef);
            if (content == null) {
                NodeResponses.writeNotFound(res, nodeRef);
                return;
            }
            res.setStatus(Status.STATUS_OK);
            res.setContentType(content.getMimetype());
            res.setHeader("Cache-Control", "no-cache");
            OutputStream out = res.getOutputStream();
            try (InputStream in = content.getInputStream()) {
                in.transferTo(out);
            }
            // Flushing commits the HTTP response, which stops the servlet container from adding a Content-Length.
            out.flush();
        });
    }
}
