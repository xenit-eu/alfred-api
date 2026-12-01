package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.node.NodeMetadata;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * GET /apix/v1/nodes/{space}/{store}/{guid}/metadata: the type, aspects and properties of a node.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.metadata.get")
public class MetadataGetWebScript extends AbstractWebScript {

    private final INodeService nodeService;

    public MetadataGetWebScript(INodeService nodeService) {
        this.nodeService = nodeService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            NodeMetadata metadata = nodeService.getMetadata(nodeRef);
            if (metadata == null) {
                TextResponses.writeEmpty(res, Status.STATUS_NOT_FOUND);
                return;
            }
            JsonResponses.writeJson(res, metadata);
        });
    }
}
