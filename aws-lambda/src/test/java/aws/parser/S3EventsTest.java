package aws.parser;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class S3EventsTest {

    @Test
    void returnsDecodedMarkerKeys() {
        String body = """
                {"Records":[
                  {"s3":{"bucket":{"name":"b"},"object":{"key":"runs/feature%2Fx+42/run.json"}}},
                  {"s3":{"bucket":{"name":"b"},"object":{"key":"runs/42/allure-results/a-result.json"}}}
                ]}""";

        assertThat(S3Events.markerKeys(body)).containsExactly("runs/feature/x 42/run.json");
    }

    @Test
    void testEventHasNoKeys() {
        String body = "{\"Service\":\"Amazon S3\",\"Event\":\"s3:TestEvent\",\"Bucket\":\"b\"}";

        assertThat(S3Events.markerKeys(body)).isEmpty();
    }

    @Test
    void suiteFromMarkerObjectOrJsonString() throws Exception {
        ObjectMapper mapper = new ObjectMapper();

        assertThat(S3Events.suite(mapper.readTree("{\"suite\":\"api\"}"))).isEqualTo("api");
        assertThat(S3Events.suite(mapper.readTree("\"{\\\"suite\\\":\\\"api\\\"}\""))).isEqualTo("api");
        assertThat(S3Events.suite(mapper.readTree("{}"))).isEqualTo("all");
    }

    @Test
    void runIdAndPrefixComeFromMarkerKey() {
        assertThat(S3Events.runPrefix("runs/42/run.json")).isEqualTo("runs/42/");
        assertThat(S3Events.runId("runs/42/run.json")).isEqualTo("42");
    }
}
