package eu.xenit.alfred.api.rest.v1.workingcopies;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

@Component("webscript.eu.xenit.alfred.api.rest.v1.workingcopies.original.get")
public class WorkingCopyOriginalWebScript extends AbstractWebScript {

    private final INodeService nodeService;

    public WorkingCopyOriginalWebScript(INodeService nodeService) {
        this.nodeService = nodeService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeRef workingCopyRef = WebScriptRequests.nodeRef(req);

        if (!nodeService.exists(workingCopyRef)) {
            WorkingCopyResponses.writeDoesNotExist(res, workingCopyRef);
            return;
        }

        NodeRef originalRef = nodeService.getWorkingCopySource(workingCopyRef);
        JsonResponses.writeJson(res, new NoderefResult(originalRef));
    }
}
