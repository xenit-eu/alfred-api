package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.node.MetadataChanges;
import eu.xenit.alfred.api.node.NodeMetadata;
import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * POST /apix/v1/nodes/{space}/{store}/{guid}/metadata: changes the type, aspects and properties of a node. A missing
 * node is an empty 200.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.metadata.post")
public class MetadataPostWebScript extends AbstractWebScript {

    private final INodeService nodeService;

    public MetadataPostWebScript(INodeService nodeService) {
        this.nodeService = nodeService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        MetadataChanges changes = JsonRequests.readBody(req, MetadataChanges.class);
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            NodeMetadata metadata = nodeService.setMetadata(nodeRef, changes);
            if (metadata == null) {
                TextResponses.writeEmpty(res);
                return;
            }
            JsonResponses.writeJson(res, metadata);
        });
    }
}
