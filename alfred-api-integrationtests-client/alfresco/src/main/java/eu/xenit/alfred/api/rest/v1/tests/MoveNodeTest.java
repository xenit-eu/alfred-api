package eu.xenit.alfred.api.rest.v1.tests;

import static org.junit.Assert.assertEquals;

import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.exceptions.FileExistsException;
import eu.xenit.alfred.api.node.ChildParentAssociation;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.rest.RestCall;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import org.alfresco.model.ContentModel;
import org.alfresco.repo.security.authentication.AuthenticationUtil;
import org.alfresco.repo.transaction.RetryingTransactionHelper;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPut;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Created by kenneth on 17.03.16.
 */
public class MoveNodeTest extends RestV1BaseTest {

    private final static Logger logger = LoggerFactory.getLogger(MoveNodeTest.class);

    private final INodeService nodeService;

    public MoveNodeTest() {
        // initialise the local beans
        nodeService = getBean(INodeService.class);
    }

    @Before
    public void setup() {
        AuthenticationUtil.setAdminUserAsFullyAuthenticatedUser();
    }

    @Test
    public void testMoveNode() throws IOException {
        final HashMap<String, NodeRef> initializedNodeRefs = init();

        List<ChildParentAssociation> parentAssociations = this.nodeService.getParentAssociations(
                initializedNodeRefs.get(
                        RestV1BaseTest.TESTFILE_NAME));
        final ChildParentAssociation primaryParentAssocTestNode = parentAssociations.get(0);
        final NodeRef testFolder = primaryParentAssocTestNode.getTarget();

        parentAssociations = this.nodeService.getParentAssociations(testFolder);
        final ChildParentAssociation primaryParentAssocTestFolder = parentAssociations.get(0);
        final NodeRef mainTestFolder = primaryParentAssocTestFolder.getTarget();

        transactionService.getRetryingTransactionHelper()
                .doInTransaction(new RetryingTransactionHelper.RetryingTransactionCallback<Object>() {
                    @Override
                    public Object execute() throws Throwable {

                        List<ChildParentAssociation> childAssociationsMainTestFolder = nodeService
                                .getChildAssociations(mainTestFolder);
                        List<ChildParentAssociation> childAssociationsTestFolder = nodeService
                                .getChildAssociations(testFolder);
                        assertEquals(3, childAssociationsMainTestFolder.size());
                        assertEquals(1, childAssociationsTestFolder.size());

                        return null;
                    }
                }, false, true);

        final String url = this.makeNodesUrl(initializedNodeRefs.get(RestV1BaseTest.TESTFILE_NAME), "/parent", "admin",
                "admin");
        logger.debug(" URL: " + url);

        doPut(url, null, "{\"parent\":\"%s\"}", mainTestFolder.toString());

        List<ChildParentAssociation> newChildAssocsMainTestFolder = nodeService.getChildAssociations(mainTestFolder);
        assertEquals(4, newChildAssocsMainTestFolder.size());
        List<ChildParentAssociation> newChildAssocsTestFolder = nodeService.getChildAssociations(testFolder);
        assertEquals(0, newChildAssocsTestFolder.size());
    }

    @Test
    public void testMoveNodeReturnsAccesDenied() throws IOException {
        final HashMap<String, NodeRef> initializedNodeRefs = init();

        List<ChildParentAssociation> parentAssociations = this.nodeService.getParentAssociations(
                initializedNodeRefs.get(
                        RestV1BaseTest.NOUSERRIGHTS_FILE_NAME));
        final ChildParentAssociation primaryParentAssocTestNode = parentAssociations.get(0);
        final NodeRef testFolder = primaryParentAssocTestNode.getTarget();

        parentAssociations = this.nodeService.getParentAssociations(testFolder);
        final ChildParentAssociation primaryParentAssocTestFolder = parentAssociations.get(0);
        final NodeRef mainTestFolder = primaryParentAssocTestFolder.getTarget();

        final String url = this.makeNodesUrl(initializedNodeRefs.get(RestV1BaseTest.NOUSERRIGHTS_FILE_NAME), "/parent",
                RestV1BaseTest.USERWITHOUTRIGHTS, RestV1BaseTest.USERWITHOUTRIGHTS);
        logger.debug(" URL: " + url);
        final CloseableHttpClient httpClient = HttpClients.createDefault();
        HttpPut httpPut = new HttpPut(url);
        httpPut.setEntity(new StringEntity(String.format("{\"parent\":\"%s\"}", mainTestFolder.toString()),
                ContentType.APPLICATION_JSON));

        try (CloseableHttpResponse httpResponse = httpClient.execute(httpPut)) {
            assertEquals(403, httpResponse.getStatusLine().getStatusCode());
        }
    }

    @Test
    public void testMoveToAFolderWithTheSameNameIsA400() throws IOException {
        HashMap<String, NodeRef> nodes = init();
        NodeRef file = nodes.get(RestV1BaseTest.TESTFILE_NAME);
        NodeRef originalFolder = nodeService.getParentAssociations(file).get(0).getTarget();
        NodeRef otherFolder = nodeService.getParentAssociations(nodes.get(RestV1BaseTest.TESTFILE2_NAME)).get(0)
                .getTarget();
        transactionHelper.doInTransaction(() -> createTestNode(c.alfresco(otherFolder), RestV1BaseTest.TESTFILE_NAME,
                ContentModel.TYPE_CONTENT), false, true);

        RestCall.assertUtf8Text(RestCall.put(makeNodesUrl(file, "/parent", "admin", "admin"),
                ContentType.APPLICATION_JSON, "{\"parent\":\"" + otherFolder + "\"}"), 400,
                "A file with name '" + RestV1BaseTest.TESTFILE_NAME + "' already exists at " + otherFolder
                        + "\nThe source node is " + file + "\n" + FileExistsException.class.getName());
        assertEquals(originalFolder, nodeService.getParentAssociations(file).get(0).getTarget());
    }

    @After
    public void cleanUp() {
        this.removeMainTestFolder();
    }
}
