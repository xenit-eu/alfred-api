package eu.xenit.alfred.api.rest.v1.tests;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import eu.xenit.alfred.api.data.ContentInputStream;
import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.node.INodeService;
import eu.xenit.alfred.api.rest.RestCall;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import org.alfresco.repo.security.authentication.AuthenticationUtil;
import org.apache.commons.io.IOUtils;
import org.apache.http.HttpEntity;
import org.apache.http.client.fluent.Request;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpDelete;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPut;
import org.apache.http.entity.mime.MultipartEntityBuilder;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NodeContentTest extends RestV1BaseTest {

    private final static Logger logger = LoggerFactory.getLogger(NodeContentTest.class);
    private final INodeService nodeService;

    public NodeContentTest() {
        // initialise the local beans
        nodeService = getBean(INodeService.class);
    }

    @Before
    public void setup() {
        AuthenticationUtil.setAdminUserAsFullyAuthenticatedUser();
    }

    @Test
    public void testSetNodeContent() {
        final HashMap<String, NodeRef> initializedNodeRefs = init();

        final String url = makeNodesUrl(
                initializedNodeRefs.get(RestV1BaseTest.TESTFILE_NAME),
                "/content", "admin", "admin");
        final CloseableHttpClient httpclient = HttpClients.createDefault();

        int returnedStatusCode = transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    HttpPut httpput = new HttpPut(url);
                    HttpEntity httpBody = MultipartEntityBuilder.create()
                            .addBinaryBody(
                                    "file", createTestFile())
                            .build();
                    httpput.setEntity(httpBody);

                    try (CloseableHttpResponse response = httpclient.execute(httpput)) {
                        return response.getStatusLine().getStatusCode();
                    }
                }, false, true);
        assertEquals(200, returnedStatusCode);

        final INodeService ns = this.nodeService;
        final NodeRef nodeRef = initializedNodeRefs.get(RestV1BaseTest.TESTFILE_NAME);
        String content = transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    ContentInputStream c = ns.getContent(nodeRef);
                    try (InputStream inputStream = c.getInputStream()) {
                        return IOUtils.toString(inputStream, Charset.defaultCharset());
                    }
                }, false, true);
        assertEquals("This is the content", content);

        String contentHeader = transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    ContentInputStream c = ns.getContent(nodeRef);
                    return c.getMimetype();
                }, false, true);
        assertEquals("text/plain", contentHeader);

        // Test the Content-Header of the set file via GET method.
        transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    HttpGet httpGet = new HttpGet(url);

                    try (CloseableHttpResponse response = httpclient.execute(httpGet)) {
                        assertEquals(200, response.getStatusLine().getStatusCode());
                        InputStream inputStream = response.getEntity().getContent();
                        assertEquals("This is the content",
                                IOUtils.toString(inputStream, Charset.defaultCharset()));
                        ContentInputStream c = ns.getContent(nodeRef);
                        assertEquals("text/plain",
                                c.getMimetype());
                        inputStream.close();
                    }
                    return null;
                }, false, true);
    }

    @Test
    public void testSetNodeContentReturnsAccessDenied() {
        final HashMap<String, NodeRef> initializedNodeRefs = init();

        final String url = makeNodesUrl(
                initializedNodeRefs.get(RestV1BaseTest.NOUSERRIGHTS_FILE_NAME),
                "/content", RestV1BaseTest.USERWITHOUTRIGHTS,
                RestV1BaseTest.USERWITHOUTRIGHTS);
        final CloseableHttpClient httpclient = HttpClients.createDefault();

        int receivedStatusCode = transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    HttpPut httpput = new HttpPut(url);
                    HttpEntity httpBody = MultipartEntityBuilder.create()
                            .addBinaryBody(
                                    "file", createTestFile())
                            .build();
                    httpput.setEntity(httpBody);

                    try (CloseableHttpResponse response = httpclient.execute(httpput)) {
                        return response.getStatusLine().getStatusCode();
                    }
                }, false, true);
        assertEquals(403, receivedStatusCode);
    }

    @Test
    public void testDeleteNodeContent() {
        final HashMap<String, NodeRef> initializedNodeRefs = init();

        final String url = makeNodesUrl(initializedNodeRefs.get(RestV1BaseTest.TESTFILE_NAME),
                "/content", "admin", "admin");
        final CloseableHttpClient httpclient = HttpClients.createDefault();
        transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    nodeService.setContent(initializedNodeRefs.get(RestV1BaseTest.TESTFILE_NAME),
                            new ByteArrayInputStream("test contentabc".getBytes()),
                            "abc.txt");
                    return null;
                }, false, true);

        transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    HttpDelete httpDelete = new HttpDelete(url);

                    try (CloseableHttpResponse response = httpclient.execute(httpDelete)) {
                        assertEquals(200, response.getStatusLine().getStatusCode());
                    }
                    return null;
                }, false, true);

        transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    assertNull(nodeService.getContent(initializedNodeRefs.get(RestV1BaseTest.TESTFILE_NAME)));
                    return null;
                }, false, true);
    }

    @Test
    public void testDeleteNodeContentReturnsAccesDenied() {
        final HashMap<String, NodeRef> initializedNodeRefs = init();

        final String url = makeNodesUrl(
                initializedNodeRefs.get(RestV1BaseTest.NOUSERRIGHTS_FILE_NAME),
                "/content", RestV1BaseTest.USERWITHOUTRIGHTS,
                RestV1BaseTest.USERWITHOUTRIGHTS);
        final CloseableHttpClient httpclient = HttpClients.createDefault();

        transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    try (CloseableHttpResponse response = httpclient.execute(new HttpDelete(url))) {
                        assertEquals(403, response.getStatusLine().getStatusCode());
                    }
                    return null;
                }, false, true);
    }

    @Test
    public void testGetNodeContent() {
        final HashMap<String, NodeRef> initializedNodeRefs = init();

        final String url = makeNodesUrl(
                initializedNodeRefs.get(RestV1BaseTest.TESTFILE_NAME),
                "/content", "admin", "admin");
        final CloseableHttpClient httpclient = HttpClients.createDefault();
        final INodeService ns = this.nodeService;
        transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    ns.setContent(initializedNodeRefs.get(RestV1BaseTest.TESTFILE_NAME),
                            new ByteArrayInputStream("test contentdef".getBytes()),
                            "abc.txt");
                    return null;
                }, false, true);

        transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    HttpGet httpGet = new HttpGet(url);

                    try (CloseableHttpResponse response = httpclient.execute(httpGet)) {
                        assertEquals(200, response.getStatusLine().getStatusCode());
                        InputStream inputStream = response.getEntity().getContent();
                        assertEquals("test contentdef",
                                IOUtils.toString(inputStream, Charset.defaultCharset()));
                        inputStream.close();
                    }
                    return null;
                }, false, true);
    }

    @Test
    public void testGetNodeContentReturnsAccesDenied() {
        final HashMap<String, NodeRef> initializedNodeRefs = init();

        final String url = makeNodesUrl(initializedNodeRefs.get(RestV1BaseTest.NOUSERRIGHTS_FILE_NAME),
                "/content", RestV1BaseTest.USERWITHOUTRIGHTS,
                RestV1BaseTest.USERWITHOUTRIGHTS);
        final CloseableHttpClient httpclient = HttpClients.createDefault();

        transactionService.getRetryingTransactionHelper()
                .doInTransaction(() -> {
                    try (CloseableHttpResponse response = httpclient.execute(new HttpGet(url))) {
                        assertEquals(403, response.getStatusLine().getStatusCode());
                    }
                    return null;
                }, false, true);
    }

    private File createTestFile() throws IOException {
        String pathName = "test.txt";
        File result = new File(pathName);
        result.createNewFile();
        PrintWriter writer = new PrintWriter(pathName, StandardCharsets.UTF_8);
        String contentString = "This is the content";
        writer.print(contentString);
        writer.close();
        return result;
    }

    @Test
    public void testGetContentStreamsTheBytesWithTheMimetype() throws IOException {
        NodeRef file = init().get(RestV1BaseTest.TESTFILE_NAME);
        // Larger than a 4 KB response buffer.
        byte[] content = "Україна – Empfänger\n".repeat(400).getBytes(StandardCharsets.UTF_8);
        transactionService.getRetryingTransactionHelper().doInTransaction(() -> {
            nodeService.setContent(file, new ByteArrayInputStream(content), "content.txt");
            return null;
        }, false, true);
        String url = makeNodesUrl(file, "/content", "admin", "admin");

        RestCall.Result result = RestCall.get(url);
        assertEquals(200, result.status());
        assertEquals("text/plain", result.contentType()); // the mimetype only, without a charset
        assertEquals("no-cache", result.cacheControl());
        assertNull(result.header("Content-Disposition"));
        assertNull(result.header("Content-Length"));
        assertArrayEquals(content, result.body());

        // Range requests are not supported: the whole content is returned.
        RestCall.Result ranged = RestCall.execute(Request.Get(url).addHeader("Range", "bytes=0-9"));
        assertEquals(200, ranged.status());
        assertNull(ranged.header("Content-Range"));
        assertNull(ranged.header("Accept-Ranges"));
        assertArrayEquals(content, ranged.body());

        // Small content is not sent with a Content-Length either.
        transactionService.getRetryingTransactionHelper().doInTransaction(() -> {
            nodeService.setContent(file, new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)),
                    "content.txt");
            return null;
        }, false, true);
        RestCall.Result small = RestCall.get(url);
        assertEquals("hello", small.text());
        assertNull(small.header("Content-Length"));
    }

    @Test
    public void testGetContentOfANodeWithoutContent() throws IOException {
        HashMap<String, NodeRef> nodes = init();
        NodeRef emptyContent = nodes.get(RestV1BaseTest.TESTFILE2_NAME);
        transactionService.getRetryingTransactionHelper().doInTransaction(() -> {
            nodeService.setContent(emptyContent, new ByteArrayInputStream(new byte[0]), "empty");
            return null;
        }, false, true);

        // Empty content is an empty 200.
        RestCall.Result empty = RestCall.get(makeNodesUrl(emptyContent, "/content", "admin", "admin"));
        assertEquals(200, empty.status());
        assertEquals("application/octet-stream", empty.contentType());
        assertEquals(0, empty.body().length);

        // No content property at all, as for a folder or a node created without content, is a 404.
        for (NodeRef withoutContent : List.of(nodes.get(RestV1BaseTest.TESTFILE3_NAME),
                nodes.get(RestV1BaseTest.TESTFOLDER_NAME))) {
            RestCall.assertUtf8Text(RestCall.get(makeNodesUrl(withoutContent, "/content", "admin", "admin")), 404,
                    "Node Not Found: " + withoutContent);
        }
    }

    @Test
    public void testPdfPreviewIsNotImplemented() throws IOException {
        NodeRef file = init().get(RestV1BaseTest.TESTFILE_NAME);
        RestCall.assertEmpty(RestCall.get(makeNodesUrl(file, "/content/previews/pdf", "admin", "admin")), 501);
    }

    @After
    public void cleanUp() {
        this.removeMainTestFolder();
    }
}
