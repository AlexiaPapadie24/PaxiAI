package ro.uaic.paxiai.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**rezultatul analizei unui acord care se salveaza ca JSON in baza de date */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Analysis(
        List<Obligation> obligations,
        List<ExceptionItem> exceptions,
        List<VerificationItem> verification,
        List<Issue> issues,
        List<Criterion> criteria,
        String summary,
        int clarityScore) {

    // listele care lipsesc devin goale
    public Analysis {
        if (obligations == null) obligations = List.of();
        if (exceptions == null) exceptions = List.of();
        if (verification == null) verification = List.of();
        if (issues == null) issues = List.of();
        if (criteria == null) criteria = List.of();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Obligation(String party, String text, String clause, String deadline, Integer deadlineHours) {

        /**textul pentru timeline, de ex 3 days */
        public String when() {
            if (deadlineHours == null) return "";
            if (deadlineHours == 0) return "At the start";
            if (deadlineHours < 48 || deadlineHours % 24 != 0) return deadlineHours + " hours";
            return (deadlineHours / 24) + " days";
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ExceptionItem(String text, String clause, String appliesTo) { }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record VerificationItem(String mechanism, String clause, String responsible) { }

    /**type e AMBIGUOUS sau MISSING */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Issue(String type, String quote, String problem, String suggestion, String rewrite) { }

    /**cate obligatii are o parte. percent e pentru bara */
    public record PartyCount(String party, int count, int percent) { }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Criterion(String name, int score, String comment) { }

    public List<Issue> ambiguousIssues() {
        return issuesOfType("AMBIGUOUS");
    }

    public List<Issue> missingIssues() {
        return issuesOfType("MISSING");
    }

    private List<Issue> issuesOfType(String type) {
        List<Issue> result = new ArrayList<>();
        for (Issue i : issues) {
            if (type.equals(i.type())) result.add(i);
        }
        return result;
    }

    /**obligatiile cu termen, in ordine */
    public List<Obligation> timeline() {
        List<Obligation> result = new ArrayList<>();
        for (Obligation o : obligations) {
            if (o.deadlineHours() != null && o.deadlineHours() >= 0) result.add(o);
        }
        result.sort(Comparator.comparing(Obligation::deadlineHours));
        return result;
    }

    /**cate obligatii are fiecare parte */
    public List<PartyCount> balance() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Obligation o : obligations) {
            String party = o.party() == null ? "" : o.party().strip();
            String lower = party.toLowerCase();
            if (party.isEmpty() || lower.startsWith("all") || lower.startsWith("both")) {
                party = "Shared by all parties";
            }
            counts.merge(party, 1, Integer::sum);
        }
        int max = 1;
        for (int c : counts.values()) {
            if (c > max) max = c;
        }
        List<PartyCount> result = new ArrayList<>();
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            result.add(new PartyCount(e.getKey(), e.getValue(), e.getValue() * 100 / max));
        }
        result.sort(Comparator.comparingInt(PartyCount::count).reversed());
        return result;
    }

    /**O propozitie despre echilibrul dintre parti */
    public String balanceNote() {
        List<PartyCount> parties = new ArrayList<>();
        for (PartyCount b : balance()) {
            if (!b.party().startsWith("Shared")) parties.add(b);
        }
        if (parties.size() < 2) return "";
        PartyCount most = parties.get(0);
        PartyCount least = parties.get(parties.size() - 1);
        if (most.count() >= least.count() * 2) {
            return most.party() + " has " + most.count() + " obligations, " + least.party() + " only "
                    + least.count() + ". The obligations are not balanced, which can make the agreement harder to respect.";
        }
        return "The obligations are fairly balanced between the parties.";
    }

    /**cuvantul de langa scor */
    public String level() {
        if (clarityScore >= 75) return "Clear";
        if (clarityScore >= 50) return "Partly clear";
        return "Unclear";
    }

    public String levelClass() {
        if (clarityScore >= 75) return "good";
        if (clarityScore >= 50) return "mid";
        return "low";
    }
}
