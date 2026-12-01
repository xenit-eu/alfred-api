package eu.xenit.alfred.api.rest.v1.sites;

import eu.xenit.alfred.api.filefolder.IFileFolderService;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.permissions.IPermissionService;
import eu.xenit.alfred.api.rest.v1.AlfredApiV1Webscript;
import eu.xenit.alfred.api.rest.v1.nodes.NodeInfo;
import eu.xenit.alfred.api.rest.webscript.JsonResponses;
import eu.xenit.alfred.api.sites.ISite;
import eu.xenit.alfred.api.sites.ISiteService;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.alfresco.service.ServiceRegistry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptException;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;
import org.springframework.stereotype.Component;

/**
 * Returns the sites of the current user, each with the node info of the site node.
 */
@Component("webscript.eu.xenit.alfred.api.rest.v1.sites.mysites.get")
public class MySitesWebScript extends AbstractWebScript {

    // The values Spring's StringToBooleanConverter accepted for the MVC @RequestParam booleans.
    private static final Set<String> TRUE_VALUES = Set.of("true", "on", "yes", "1");
    private static final Set<String> FALSE_VALUES = Set.of("false", "off", "no", "0");

    private final INodeService nodeService;
    private final IPermissionService permissionService;
    private final IFileFolderService fileFolderService;
    private final ISiteService siteService;
    private final ServiceRegistry serviceRegistry;

    public MySitesWebScript(INodeService nodeService, IPermissionService permissionService,
            IFileFolderService fileFolderService, ISiteService siteService,
            @Qualifier("ServiceRegistry") ServiceRegistry serviceRegistry) {
        this.nodeService = nodeService;
        this.permissionService = permissionService;
        this.fileFolderService = fileFolderService;
        this.siteService = siteService;
        this.serviceRegistry = serviceRegistry;
    }

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res) throws IOException {
        boolean retrieveMetadata = booleanParameter(req, "retrieveMetadata");
        boolean retrievePath = booleanParameter(req, "retrievePath");
        boolean retrievePermissions = booleanParameter(req, "retrievePermissions");
        boolean retrieveChildAssocs = booleanParameter(req, "retrieveChildAssocs");
        boolean retrieveParentAssocs = booleanParameter(req, "retrieveParentAssocs");
        boolean retrieveTargetAssocs = booleanParameter(req, "retrieveTargetAssocs");
        boolean retrieveSourceAssocs = booleanParameter(req, "retrieveSourceAssocs");

        String userName = serviceRegistry.getAuthenticationService().getCurrentUserName();
        List<SiteInfo> siteInfoList = new ArrayList<>();
        for (ISite site : siteService.getUserSites(userName)) {
            // Null when the user cannot read the site node; the site is still listed, as before.
            NodeInfo nodeInfo = AlfredApiV1Webscript.nodeRefToNodeInfo(site.getNodeRef(), fileFolderService,
                    nodeService, permissionService, retrievePath, retrieveMetadata, retrievePermissions, true,
                    retrieveChildAssocs, retrieveParentAssocs, retrieveTargetAssocs, retrieveSourceAssocs);
            siteInfoList.add(new SiteInfo(site, nodeInfo));
        }
        JsonResponses.writeJson(res, siteInfoList);
    }

    /** An optional boolean query parameter: false when absent or empty, 400 when it is not a boolean. */
    static boolean booleanParameter(WebScriptRequest req, String name) {
        String value = req.getParameter(name);
        if (value == null || value.isBlank()) {
            return false;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (TRUE_VALUES.contains(normalized)) {
            return true;
        }
        if (FALSE_VALUES.contains(normalized)) {
            return false;
        }
        throw new WebScriptException(Status.STATUS_BAD_REQUEST,
                "Invalid boolean value '" + value + "' for parameter '" + name + "'");
    }
}