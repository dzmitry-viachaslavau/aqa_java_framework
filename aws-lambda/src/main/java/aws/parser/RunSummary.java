package aws.parser;

/**
 * Totals of one test run, built from its Allure results.
 *
 * @param runId      run folder name under {@code runs/} in the results bucket
 * @param suite      suite from {@code run.json} (api, ui ...), used as the CloudWatch {@code Suite} dimension
 * @param passed     tests with status {@code passed}
 * @param failed     tests with status {@code failed} (assertion errors)
 * @param broken     tests with status {@code broken} (any other exception)
 * @param skipped    tests with status {@code skipped} (disabled, assumptions, {@code @KnownBug})
 * @param durationMs wall time from the first test start to the last test stop
 */
public record RunSummary(String runId, String suite, int passed, int failed, int broken, int skipped,
                         long durationMs) {

    public int total() {
        return passed + failed + broken + skipped;
    }

    /**
     * Share of passed tests among executed ones, in percent. Skipped tests are left out. A run where nothing
     * was executed gets 0, so the pass-rate alarm fires on an empty run instead of hiding it.
     */
    public double passRate() {
        int executed = passed + failed + broken;
        return executed == 0 ? 0 : passed * 100.0 / executed;
    }
}
