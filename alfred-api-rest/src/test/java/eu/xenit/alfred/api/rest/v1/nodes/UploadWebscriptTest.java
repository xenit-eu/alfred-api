package eu.xenit.alfred.api.rest.v1.nodes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.xenit.alfred.api.alfresco.metadata.NodeService;
import eu.xenit.alfred.api.data.NodeRef;
import eu.xenit.alfred.api.data.QName;
import eu.xenit.alfred.api.node.INodeService;
import java.io.InputStream;
import org.junit.jupiter.api.Test;

public class UploadWebscriptTest {

    @Test
    public void test_uploadNode_triggerMetadataExtract() {
        //Setup mocks
        NodeRef parent = new NodeRef("workspace://SpacesStore/87654321-4321-4321-4321-210987654321");
        NodeRef newNode = new NodeRef("workspace://SpacesStore/12345678-1234-1234-1234-123456789012");
        InputStream content = mock(InputStream.class);
        INodeService nodeServiceMock = mock(NodeService.class);
        when(nodeServiceMock.createNode(any(), any(), any())).thenReturn(newNode);
        doNothing().when(nodeServiceMock).setContent(any(), any(), any());
        doNothing().when(nodeServiceMock).extractMetadata(any());

        UploadWebscript uploadWebscript = new UploadWebscript(null, nodeServiceMock, null, null);

        //Do Test
        NodeRef created = uploadWebscript.createNodeForUpload(parent.toString(), "testFile", content, "cm:content",
                null, true);

        assertEquals(newNode, created);
        verify(nodeServiceMock).createNode(parent, "testFile", new QName("cm:content"));
        verify(nodeServiceMock).setContent(same(newNode), same(content), eq("testFile"));
        verify(nodeServiceMock, times(1)).extractMetadata(newNode);
    }
}
