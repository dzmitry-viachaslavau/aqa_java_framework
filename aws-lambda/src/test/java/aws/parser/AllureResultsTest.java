package aws.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class AllureResultsTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Path FIXTURES = Path.of("../infra/fixtures/allure-sample");

    @Test
    void countsLastAttemptOfEveryTest() throws IOException {
        RunSummary summary = AllureResults.summarize("42", "api", fixtures());

        assertThat(summary.passed()).isEqualTo(2);
        assertThat(summary.failed()).isEqualTo(1);
        assertThat(summary.broken()).isZero();
        assertThat(summary.skipped()).isEqualTo(1);
        assertThat(summary.total()).isEqualTo(4);
        assertThat(summary.passRate()).isCloseTo(66.67, within(0.01));
        assertThat(summary.durationMs()).isEqualTo(4100);
    }

    @Test
    void unknownStatusIsBroken() throws IOException {
        JsonNode result = MAPPER.readTree("{\"uuid\":\"u\",\"status\":\"unknown\",\"start\":1,\"stop\":2}");

        assertThat(AllureResults.summarize("1", "api", List.of(result)).broken()).isEqualTo(1);
    }

    @Test
    void emptyRunHasZeroPassRate() {
        RunSummary summary = AllureResults.summarize("1", "api", List.of());

        assertThat(summary.total()).isZero();
        assertThat(summary.passRate()).isZero();
        assertThat(summary.durationMs()).isZero();
    }

    private static List<JsonNode> fixtures() throws IOException {
        try (Stream<Path> files = Files.list(FIXTURES)) {
            return files.filter(p -> p.getFileName().toString().endsWith("-result.json"))
                    .map(p -> {
                        try {
                            return MAPPER.readTree(p.toFile());
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    })
                    .toList();
        }
    }
}
