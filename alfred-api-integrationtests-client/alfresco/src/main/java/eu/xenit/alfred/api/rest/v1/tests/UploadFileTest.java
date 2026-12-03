package eu.xenit.alfred.api.rest.v1.tests;

import static org.junit.Assert.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.xenit.alfred.api.data.NodeRef;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.alfresco.model.ContentModel;
import org.alfresco.repo.security.authentication.AuthenticationUtil;
import org.apache.http.HttpEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.mime.HttpMultipartMode;
import org.apache.http.entity.mime.MultipartEntityBuilder;
import org.apache.http.entity.mime.content.FileBody;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.json.JSONException;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UploadFileTest extends RestV1BaseTest {

    private static final Logger logger = LoggerFactory.getLogger(UploadFileTest.class);
    private static final String LOCAL_TESTFILE_NAME = "test.txt";
    private NodeRef parentNodeRef;
    private Map<String, NodeRef> initNodeRefArray;


    @Before
    public void setup() {
        AuthenticationUtil.setAdminUserAsFullyAuthenticatedUser();
        initNodeRefArray = init();
        this.parentNodeRef = initNodeRefArray.get(RestV1BaseTest.TESTFOLDER_NAME);
    }

    /**
     * DOCKER-462
     * ALFREDAPI-568
     *
     * Ensure the standard Alfresco upload api keeps working.
     */
    @Test
    public void testUploadFileThroughAlfresco() throws IOException {
        String testFile = "alfresco.txt";
        String url = "http://admin:admin@localhost:8080/alfresco/s/api/upload";
        HttpEntity entity = MultipartEntityBuilder.create()
                .addTextBody("destination", parentNodeRef.toString())
                .addTextBody("filename", testFile)
                .addBinaryBody("filedata", createTestFile(testFile))
                .build();

        try (CloseableHttpResponse response = doPost(url, entity)) {
            String resultString = EntityUtils.toString(response.getEntity());
            logger.debug(" resultString: " + resultString);
            assertEquals(200, response.getStatusLine().getStatusCode());
        }
    }

    @Test
    public void testUploadFile() throws IOException {
        String url = createUrl(null, null);
        logger.debug(" URL: " + url);
        HttpEntity entity = createHttpEntity(parentNodeRef.toString(), LOCAL_TESTFILE_NAME);
        try (CloseableHttpResponse response = doPost(url, entity)) {
            String resultString = EntityUtils.toString(response.getEntity());
            logger.debug(" resultString: " + resultString);
            assertEquals(200, response.getStatusLine().getStatusCode());
        }
    }

    @Test
    public void testUploadFileWhereFileAlreadyExists() throws IOException {
        String url = createUrl("admin", "admin");
        HttpEntity entity = createHttpEntity(parentNodeRef.toString(), RestV1BaseTest.TESTFILE_NAME);
        try (CloseableHttpResponse response = doPost(url, entity)) {
            assertEquals(400, response.getStatusLine().getStatusCode());
            assertEquals("text/plain;charset=UTF-8", response.getFirstHeader("Content-Type").getValue());
            assertEquals("File already exists", EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8));
        }
    }

    @Test
    public void testUploadFileResultsInAccessDenied() throws IOException {
        String url = createUrl(RestV1BaseTest.USERWITHOUTRIGHTS, RestV1BaseTest.USERWITHOUTRIGHTS);
        logger.debug(">>>>> URL: {}", url);
        HttpEntity entity = createHttpEntity(initNodeRefArray.get(RestV1BaseTest.NOUSERRIGHTS_FILE_NAME).toString(),
                LOCAL_TESTFILE_NAME);
        try (CloseableHttpResponse response = doPost(url, entity)) {
            String resultString = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
            logger.debug(" resultString: {}", resultString);
            assertEquals(403, response.getStatusLine().getStatusCode());
            assertEquals("text/plain;charset=UTF-8", response.getFirstHeader("Content-Type").getValue());
            assertEquals("Not authorised to execute this operation", resultString);
        }
    }

    @Test
    public void testUploadReturnsANonLatinFileNameInUtf8() throws IOException {
        String name = "Україна.txt";
        HttpEntity entity = MultipartEntityBuilder.create()
                .setMode(HttpMultipartMode.RFC6532)
                .setCharset(StandardCharsets.UTF_8)
                .addTextBody("parent", parentNodeRef.toString())
                .addTextBody("type", ContentModel.TYPE_CONTENT.toString())
                .addBinaryBody("file", "content".getBytes(StandardCharsets.UTF_8), ContentType.TEXT_PLAIN, name)
                .build();
        try (CloseableHttpResponse response = doPost(createUrl("admin", "admin"), entity)) {
            byte[] body = EntityUtils.toByteArray(response.getEntity());
            assertEquals(200, response.getStatusLine().getStatusCode());
            assertEquals("application/json", response.getFirstHeader("Content-Type").getValue());
            assertEquals("no-cache", response.getFirstHeader("Cache-Control").getValue());
            // Decoded as UTF-8 regardless of the declared charset: the bytes themselves must be UTF-8.
            JsonNode nodeInfo = new ObjectMapper().readTree(new String(body, StandardCharsets.UTF_8));
            assertEquals(name, nodeInfo.get("metadata").get("properties")
                    .get(ContentModel.PROP_NAME.toString()).get(0).asText());
        }
    }

    private String createUrl(String username, String password) {
        StringBuilder urlBuilder = new StringBuilder().append("/apix/v1/nodes/upload");
        if (username == null || password == null) {
            urlBuilder.insert(0, makeAlfrescoBaseurlAdmin());
        } else {
            urlBuilder.insert(0, makeAlfrescoBaseurl(username, password));
        }
        return urlBuilder.toString();
    }

    @Test
    /* Upload a file and simultaneously set its metadata. */
    public void testUploadFileWithMetadata() throws IOException, JSONException {
        String propertyName = "{http://www.alfresco.org/model/content/1.0}title";
        String propertyValue = "Saifutsuhengoshiatsuken";
        String metadata = String.format("{ 'propertiesToSet': { '%s': ['%s'] }}", propertyName, propertyValue);

        HttpEntity entity = MultipartEntityBuilder.create()
                .addTextBody("parent", this.parentNodeRef.toString(), ContentType.TEXT_PLAIN)
                .addTextBody("type", ContentModel.TYPE_CONTENT.toString(), ContentType.TEXT_PLAIN)
                .addTextBody("guid", "test string", ContentType.TEXT_PLAIN)
                .addPart("file", new FileBody(createTestFile(LOCAL_TESTFILE_NAME)))
                .addTextBody("metadata", json(metadata), ContentType.APPLICATION_JSON)
                .build();

        CloseableHttpClient httpClient = HttpClients.createDefault();
        HttpPost httpPost = new HttpPost(makeAlfrescoBaseurlAdmin() + "/apix/v1/nodes/upload");
        httpPost.setEntity(entity);
        try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
            EntityUtils.toString(response.getEntity());
            assertEquals(200, response.getStatusLine().getStatusCode());
        }
    }

    private HttpEntity createHttpEntity(String parentRef, String filename) throws IOException {
        return MultipartEntityBuilder.create()
                .addTextBody("parent", parentRef)
                .addTextBody("type", ContentModel.TYPE_CONTENT.toString())
                .addBinaryBody("file", createTestFile(filename))
                .build();
    }

    private CloseableHttpResponse doPost(String url, HttpEntity entity) throws IOException {
        CloseableHttpClient httpClient = HttpClients.createDefault();
        HttpPost httpPost = new HttpPost(url);
        httpPost.setEntity(entity);
        return httpClient.execute(httpPost);
    }

    private File createTestFile(String pathName) throws IOException {
        File result = new File(pathName);

        boolean newFileCreated = result.createNewFile();
        if (newFileCreated) {
            logger.debug(" Created new file. ");
        } else {
            logger.debug(" Did not create new file. ");
        }
        PrintWriter writer = new PrintWriter(pathName, StandardCharsets.UTF_8);
        String contentString = "This is the content";
        writer.println(contentString);
        writer.close();
        return result;
    }

    @After
    public void cleanUp() {
        this.removeMainTestFolder();
    }
}
