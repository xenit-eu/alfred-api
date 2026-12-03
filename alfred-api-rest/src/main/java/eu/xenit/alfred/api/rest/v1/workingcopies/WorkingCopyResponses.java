package eu.xenit.alfred.api.rest.v1.workingcopies;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import java.io.IOException;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptResponse;

/**
 * Response handling shared by the working copy web scripts.
 */
final class WorkingCopyResponses {

    private WorkingCopyResponses() {
    }

    /** Plain-text 404 for a node that does not exist. */
    static void writeDoesNotExist(WebScriptResponse res, NodeRef nodeRef) throws IOException {
        TextResponses.writeText(res, Status.STATUS_NOT_FOUND, String.format("%s does not exist.", nodeRef));
    }
}
