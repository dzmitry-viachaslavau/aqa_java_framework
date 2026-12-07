package aws.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads S3 event notifications that S3 puts into the SQS queue as message bodies.
 */
public final class S3Events {

    static final String MARKER = "run.json";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private S3Events() {
    }

    /**
     * Returns the keys of the {@code run.json} markers in one SQS message body.
     * <p>
     * When the notification is created, S3 sends an {@code s3:TestEvent} without {@code Records}; it gives an
     * empty list. Keys in the event are URL-encoded (a space comes as {@code +}), so they are decoded here.
     */
    public static List<String> markerKeys(String sqsBody) {
        JsonNode root;
        try {
            root = MAPPER.readTree(sqsBody);
        } catch (IOException e) {
            throw new UncheckedIOException("SQS body is not an S3 event: " + sqsBody, e);
        }
        List<String> keys = new ArrayList<>();
        for (JsonNode record : root.path("Records")) {
            String key = URLDecoder.decode(record.path("s3").path("object").path("key").asText(), StandardCharsets.UTF_8);
            if (key.endsWith("/" + MARKER)) {
                keys.add(key);
            }
        }
        return keys;
    }

    /**
     * Suite of a run from its {@code run.json}, {@code all} when the marker has none.
     * <p>
     * The state machine writes the marker with the {@code s3:putObject} SDK integration, which stores the body
     * {@code $string(...)} as a JSON string ({@code "{\"suite\":\"api\"}"}), not as an object. Such a marker is
     * parsed once more, so both forms give the same suite.
     */
    public static String suite(JsonNode marker) {
        JsonNode json = marker;
        if (marker.isTextual()) {
            try {
                json = MAPPER.readTree(marker.asText());
            } catch (IOException e) {
                return "all";
            }
        }
        return json.path("suite").asText("all");
    }

    /**
     * Run folder of a marker key: {@code runs/42/run.json} gives {@code runs/42/}.
     */
    public static String runPrefix(String markerKey) {
        return markerKey.substring(0, markerKey.length() - MARKER.length());
    }

    /**
     * Run id of a marker key: {@code runs/42/run.json} gives {@code 42}.
     */
    public static String runId(String markerKey) {
        String prefix = runPrefix(markerKey);
        String withoutSlash = prefix.substring(0, prefix.length() - 1);
        return withoutSlash.substring(withoutSlash.lastIndexOf('/') + 1);
    }
}
