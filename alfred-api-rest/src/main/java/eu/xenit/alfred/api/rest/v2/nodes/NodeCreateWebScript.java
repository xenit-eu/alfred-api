package eu.xenit.alfred.api.rest.v2.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.data.QName;
import eu.xenit.alfred.api.filefolder.IFileFolderService;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.node.MetadataChanges;
import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.rest.v1.nodes.CreateNodeOptions;
import eu.xenit.alfred.api.rest.v1.nodes.NodeInfos;
import eu.xenit.alfred.api.rest.v1.nodes.NodeResponses;
import eu.xenit.alfred.api.rest.webscript.JsonRequests;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import java.io.IOException;
import org.alfresco.service.ServiceRegistry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * POST /apix/v2/nodes: creates a node, or copies {@code copyFrom}, under {@code parent} and returns its info.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v2.nodes.nodes.post")
public class NodeCreateWebScript extends AbstractWebScript {

    private static final String MISSING_TYPE = "Please provide parameter \"type\" when creating a new node";

    private final INodeService nodeService;
    private final IPermissionService permissionService;
    private final IFileFolderService fileFolderService;
    private final ServiceRegistry serviceRegistry;

    public NodeCreateWebScript(INodeService nodeService, IPermissionService permissionService,
            IFileFolderService fileFolderService, @Qualifier("ServiceRegistry") ServiceRegistry serviceRegistry) {
        this.nodeService = nodeService;
        this.permissionService = permissionService;
        this.fileFolderService = fileFolderService;
        this.serviceRegistry = serviceRegistry;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        CreateNodeOptions options = JsonRequests.readBody(req, CreateNodeOptions.class);
        if (options.getType() == null && options.getCopyFrom() == null) {
            TextResponses.writeText(res, Status.STATUS_BAD_REQUEST, MISSING_TYPE);
            return;
        }

        NodeResponses.handleExceptions(res, () -> {
            // Created in its own (new) transaction, so the node info below reads the committed node.
            Result result = serviceRegistry.getRetryingTransactionHelper()
                    .doInTransaction(() -> createNode(options), false, true);

            if (result.errorStatus != 0) {
                TextResponses.writeText(res, result.errorStatus, result.errorMessage);
                return;
            }
            // Null when the caller cannot read the new node.
            JsonResponses.writeJsonOrEmpty(res, NodeInfos.nodeRefToNodeInfo(result.nodeRef, fileFolderService,
                    nodeService, permissionService));
        });
    }

    private Result createNode(CreateNodeOptions options) {
        NodeRef parent = new NodeRef(options.getParent());
        if (!nodeService.exists(parent)) {
            return Result.error(Status.STATUS_NOT_FOUND, "Parent does not exist");
        }

        NodeRef nodeRef;
        NodeRef copyFrom = null;
        if (options.getCopyFrom() == null) {
            nodeRef = nodeService.createNode(parent, options.getName(), new QName(options.getType()));
        } else {
            copyFrom = new NodeRef(options.getCopyFrom());
            if (!nodeService.exists(copyFrom)) {
                return Result.error(Status.STATUS_NOT_FOUND, "CopyFrom does not exist");
            }
            nodeRef = nodeService.copyNode(copyFrom, parent, true);
        }

        QName type = options.getType() != null ? new QName(options.getType())
                : nodeService.getMetadata(copyFrom).getType();
        nodeService.setMetadata(nodeRef, new MetadataChanges(type, null, null, options.getProperties()));
        return Result.created(nodeRef);
    }

    /** The outcome of the creation transaction: the new node, or an error status with a plain-text message. */
    private static final class Result {

        private final NodeRef nodeRef;
        private final int errorStatus;
        private final String errorMessage;

        private Result(NodeRef nodeRef, int errorStatus, String errorMessage) {
            this.nodeRef = nodeRef;
            this.errorStatus = errorStatus;
            this.errorMessage = errorMessage;
        }

        static Result created(NodeRef nodeRef) {
            return new Result(nodeRef, 0, null);
        }

        static Result error(int status, String message) {
            return new Result(null, status, message);
        }
    }
}
