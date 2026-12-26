package ro.uaic.paxiai.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** Raspunsul la o acuzatie. verdict: SUPPORTED, PARTIALLY_SUPPORTED sau NOT_SUPPORTED. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AccusationResult(
        String verdict,
        String reasoning,
        List<String> clauses,
        List<String> missingEvidence) {

    public AccusationResult {
        if (clauses == null) clauses = List.of();
        if (missingEvidence == null) missingEvidence = List.of();
    }

    public String label() {
        if ("SUPPORTED".equals(verdict)) return "Supported by the agreement";
        if ("PARTIALLY_SUPPORTED".equals(verdict)) return "Partly supported";
        return "Not supported by the agreement";
    }

    public String css() {
        if ("SUPPORTED".equals(verdict)) return "yes";
        if ("PARTIALLY_SUPPORTED".equals(verdict)) return "part";
        return "no";
    }
}
