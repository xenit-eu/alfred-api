package eu.xenit.alfred.api.rest.v1.nodes;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.exceptions.FileExistsException;
import eu.xenit.alfred.api.rest.webscript.TextResponses;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import java.io.IOException;
import org.alfresco.error.AlfrescoRuntimeException;
import org.alfresco.repo.security.permissions.AccessDeniedException;
import org.alfresco.repo.transaction.RetryingTransactionHelper;
import org.alfresco.service.cmr.repository.InvalidNodeRefException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptResponse;

/**
 * Error responses shared by node and comment web scripts.
 */
public final class NodeResponses {

    private static final Logger logger = LoggerFactory.getLogger(NodeResponses.class);

    private static final String NOT_AUTHORISED = "Not authorised to execute this operation";

    private NodeResponses() {
    }

    /** The body of a web script, which may throw the exceptions {@link #handleExceptions} maps. */
    @FunctionalInterface
    public interface Operation {

        void run() throws IOException;
    }

    public static void writeNotFound(WebScriptResponse res, NodeRef nodeRef) throws IOException {
        String message = String.format("Node Not Found: %s", nodeRef);
        logger.debug(message);
        TextResponses.writeText(res, Status.STATUS_NOT_FOUND, message);
    }

    public static void writeNotAuthorised(WebScriptResponse res) throws IOException {
        TextResponses.writeText(res, Status.STATUS_FORBIDDEN, NOT_AUTHORISED);
    }

    /**
     * Runs the operation, answering an {@link AccessDeniedException} with a 403 and a {@link FileExistsException} with
     * a 400, both with a plain-text body. Other exceptions propagate.
     * <p>
     * A handled exception does not reach the web script container, which would therefore commit the transaction, so
     * the transaction is marked for rollback.
     */
    public static void handleExceptions(WebScriptResponse res, Operation operation) throws IOException {
        try {
            operation.run();
        } catch (AccessDeniedException e) {
            logger.debug("Not Authorized", e);
            markRollbackOnly();
            writeNotAuthorised(res);
        } catch (FileExistsException e) {
            String message = e.toString();
            logger.debug(message, e);
            markRollbackOnly();
            TextResponses.writeText(res, Status.STATUS_BAD_REQUEST, message);
        }
    }

    /**
     * Like {@link #handleExceptions(WebScriptResponse, Operation)}, and also answers an
     * {@link InvalidNodeRefException} with the 404 of {@link #writeNotFound} for {@code nodeRef}.
     */
    public static void handleExceptions(WebScriptResponse res, NodeRef nodeRef, Operation operation)
            throws IOException {
        handleExceptions(res, () -> {
            try {
                operation.run();
            } catch (InvalidNodeRefException e) {
                logger.debug("Node does not exist: {}", nodeRef, e);
                markRollbackOnly();
                writeNotFound(res, nodeRef);
            }
        });
    }

    private static void markRollbackOnly() {
        UserTransaction transaction = RetryingTransactionHelper.getActiveUserTransaction();
        if (transaction == null) {
            return;
        }
        try {
            transaction.setRollbackOnly();
        } catch (SystemException e) {
            throw new AlfrescoRuntimeException("Failed to mark the transaction for rollback", e);
        }
    }
}
