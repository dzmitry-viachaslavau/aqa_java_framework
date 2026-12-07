package aws.parser;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BinaryOperator;

/**
 * Counts Allure {@code *-result.json} files into a {@link RunSummary}.
 */
public final class AllureResults {

    private AllureResults() {
    }

    /**
     * Builds the summary of one run.
     * <p>
     * CI reruns a failed test once ({@code -Drerun.count=1}), and Allure writes a result file for every attempt.
     * Attempts of one test share a {@code historyId}, so only the last attempt (latest {@code stop}) is counted:
     * a test that passed on rerun is counted as passed, as in the Allure report.
     *
     * @param runId   run folder name
     * @param suite   suite name from {@code run.json}
     * @param results parsed {@code *-result.json} files
     */
    public static RunSummary summarize(String runId, String suite, Collection<JsonNode> results) {
        BinaryOperator<JsonNode> latest = (a, b) -> b.path("stop").asLong() >= a.path("stop").asLong() ? b : a;
        Map<String, JsonNode> lastAttempts = new LinkedHashMap<>();
        for (JsonNode result : results) {
            String key = result.hasNonNull("historyId") ? result.get("historyId").asText() : result.path("uuid").asText();
            lastAttempts.merge(key, result, latest);
        }

        int passed = 0, failed = 0, broken = 0, skipped = 0;
        for (JsonNode result : lastAttempts.values()) {
            switch (result.path("status").asText()) {
                case "passed" -> passed++;
                case "failed" -> failed++;
                case "skipped" -> skipped++;
                default -> broken++; // "broken" and "unknown"
            }
        }

        long start = results.stream().map(r -> r.path("start").asLong()).filter(t -> t > 0)
                .min(Comparator.naturalOrder()).orElse(0L);
        long stop = results.stream().map(r -> r.path("stop").asLong()).max(Comparator.naturalOrder()).orElse(0L);
        return new RunSummary(runId, suite, passed, failed, broken, skipped, Math.max(0, stop - start));
    }
}
