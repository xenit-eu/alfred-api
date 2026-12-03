package eu.xenit.alfred.api.rest.webscript;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.xenit.alfred.api.rest.jackson.ObjectMapperFactory;
import java.io.IOException;
import org.springframework.extensions.webscripts.Status;
import org.springframework.extensions.webscripts.WebScriptResponse;

/**
 * Writes JSON responses from native web scripts: UTF-8 body, {@code Content-Type: application/json} (no charset
 * parameter) and {@code Cache-Control: no-cache}.
 */
public final class JsonResponses {

    // Fully configured by the factory and never modified afterwards, so it is safe to share between threads.
    private static final ObjectMapper OBJECT_MAPPER = ObjectMapperFactory.getNewObjectMapper();

    private JsonResponses() {
    }

    public static void writeJson(WebScriptResponse res, Object body) throws IOException {
        writeJson(res, Status.STATUS_OK, body);
    }

    public static void writeJson(WebScriptResponse res, int status, Object body) throws IOException {
        // Serialize first, so nothing is written to the response if serialization fails. Jackson produces UTF-8
        // bytes; writing bytes avoids the servlet writer, whose default charset is container-dependent.
        byte[] bytes = OBJECT_MAPPER.writeValueAsBytes(body);

        res.setStatus(status);
        res.setContentType("application/json");
        res.setHeader("Cache-Control", "no-cache");
        // The output stream is owned by the web script framework: do not flush or close it here.
        res.getOutputStream().write(bytes);
    }

    /** Writes the body as JSON, or a 200 without a body or Content-Type when it is {@code null}. */
    public static void writeJsonOrEmpty(WebScriptResponse res, Object body) throws IOException {
        if (body == null) {
            TextResponses.writeEmpty(res);
        } else {
            writeJson(res, body);
        }
    }
}
