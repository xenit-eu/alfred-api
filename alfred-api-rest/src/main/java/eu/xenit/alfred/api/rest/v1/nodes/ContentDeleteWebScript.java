package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.alfresco.service.ServiceRegistry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * DELETE /apix/v1/nodes/{space}/{store}/{guid}/content: removes the content of a node.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.content.delete")
public class ContentDeleteWebScript extends AbstractWebScript {

    private final INodeService nodeService;
    private final ServiceRegistry serviceRegistry;

    public ContentDeleteWebScript(INodeService nodeService,
            @Qualifier("ServiceRegistry") ServiceRegistry serviceRegistry) {
        this.nodeService = nodeService;
        this.serviceRegistry = serviceRegistry;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, () -> {
            serviceRegistry.getRetryingTransactionHelper().doInTransaction(() -> {
                nodeService.setContent(nodeRef, null, null);
                return null;
            }, false, true);
            TextResponses.writeEmpty(res);
        });
    }
}
