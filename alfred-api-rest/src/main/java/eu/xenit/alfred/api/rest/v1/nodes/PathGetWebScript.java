package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.filefolder.IFileFolderService;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.WebScriptRequests;
import java.io.IOException;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * GET /apix/v1/nodes/{space}/{store}/{guid}/path: the display and QName paths of a node.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.path.get")
public class PathGetWebScript extends AbstractWebScript {

    private final IFileFolderService fileFolderService;

    public PathGetWebScript(IFileFolderService fileFolderService) {
        this.fileFolderService = fileFolderService;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        NodeRef nodeRef = WebScriptRequests.nodeRef(req);
        NodeResponses.handleExceptions(res, nodeRef,
                () -> JsonResponses.writeJson(res, fileFolderService.getPath(nodeRef)));
    }
}
