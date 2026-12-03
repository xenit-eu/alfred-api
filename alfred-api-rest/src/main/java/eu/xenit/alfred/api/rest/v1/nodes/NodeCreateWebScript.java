package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.data.QName;
import eu.xenit.alfred.api.exceptions.FileExistsException;
import eu.xenit.alfred.api.filefolder.IFileFolderService;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.node.MetadataChanges;
import eu.xenit.alfred.api.permissions.IPermissionService;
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
 * POST /apix/v1/nodes: creates a node, or copies {@code copyFrom}, under {@code parent} and returns its info. A missing
 * parent or copy source is an empty 200.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.nodes.nodes.post")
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
            NodeRef created;
            try {
                // In its own transaction, so the node info below reads the committed node.
                created = serviceRegistry.getRetryingTransactionHelper()
                        .doInTransaction(() -> createNode(options), false, true);
            } catch (org.alfresco.service.cmr.model.FileExistsException e) {
                throw new FileExistsException(new NodeRef(options.getCopyFrom()),
                        new NodeRef(e.getParentNodeRef().toString()), e.getName());
            }
            NodeInfo nodeInfo = created == null ? null
                    : NodeInfos.nodeRefToNodeInfo(created, fileFolderService, nodeService, permissionService);
            JsonResponses.writeJsonOrEmpty(res, nodeInfo);
        });
    }

    /** Returns the new node, or {@code null} if the parent or the copy source does not exist. */
    private NodeRef createNode(CreateNodeOptions options) {
        NodeRef parent = new NodeRef(options.getParent());
        if (!nodeService.exists(parent)) {
            return null;
        }
        NodeRef nodeRef;
        NodeRef copyFrom = null;
        if (options.getCopyFrom() == null) {
            nodeRef = nodeService.createNode(parent, options.getName(), new QName(options.getType()));
        } else {
            copyFrom = new NodeRef(options.getCopyFrom());
            if (!nodeService.exists(copyFrom)) {
                return null;
            }
            nodeRef = nodeService.copyNode(copyFrom, parent, true);
        }
        QName type = options.getType() != null ? new QName(options.getType())
                : nodeService.getMetadata(copyFrom).getType();
        nodeService.setMetadata(nodeRef, new MetadataChanges(type, options.getAspectsToAdd(),
                options.getAspectsToRemove(), options.getProperties()));
        return nodeRef;
    }
}
