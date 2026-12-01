package eu.xenit.alfred.api.rest.v1;

import eu.xenit.alfred.api.data.NodeRef;
import org.springframework.http.ResponseEntity;

public class AlfredApiV1Webscript {

    protected <T> ResponseEntity<T> writeJsonResponse(T object) {
        return ResponseEntity.ok(object);
    }

    protected NodeRef createNodeRef(String space, String store, String guid) {
        return new NodeRef(space, store, guid);
    }
}
