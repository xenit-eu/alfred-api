package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.rest.webscript.TextResponses;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * GET /apix/v1/nodes/{space}/{store}/{guid}/content/previews/pdf: not implemented, always a 501 without a body.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.pdf-preview.get")
public class PdfPreviewGetWebScript extends AbstractWebScript {

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) {
        TextResponses.writeEmpty(res, Status.STATUS_NOT_IMPLEMENTED);
    }
}
