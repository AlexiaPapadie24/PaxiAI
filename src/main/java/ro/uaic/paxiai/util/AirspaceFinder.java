package ro.uaic.paxiai.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Cauta clauzele despre avioane si spatiu aerian.
 * Cautarea e simpla, dupa cuvinte cheie, fara AI.
 * Verdictul se alege cu cateva reguli.
 */
public final class AirspaceFinder {

    // cuvinte despre aer
    private static final Pattern AIR = Pattern.compile(
            "\\b(aircraft|airspace|air space|airport|airports|aviation|flight|flights|overflight|overflights"
                    + "|no-fly|drone|drones|unmanned|uav|uavs|helicopter|helicopters|air force|air defen[cs]e"
                    + "|air traffic|air strike|air strikes|airstrike|airstrikes|aerial|air operations|airfield)\\b",
            Pattern.CASE_INSENSITIVE);

    // formulari vagi
    private static final Pattern VAGUE = Pattern.compile(
            "where possible|as soon as possible|as far as possible|appropriate|necessary|without delay"
                    + "|reasonable|as required|when feasible",
            Pattern.CASE_INSENSITIVE);

    // subiecte pe care ar trebui sa le acopere o regula buna
    private static final String[] TOPIC_NAMES = {
            "Drones and unmanned aircraft", "Humanitarian flights", "Air defence", "Reconnaissance flights"};
    private static final Pattern[] TOPIC_WORDS = {
            Pattern.compile("drone|unmanned|uav", Pattern.CASE_INSENSITIVE),
            Pattern.compile("humanitarian|medical|evacuat|relief", Pattern.CASE_INSENSITIVE),
            Pattern.compile("air defen[cs]e|anti-aircraft|missile", Pattern.CASE_INSENSITIVE),
            Pattern.compile("reconnaissance|surveillance", Pattern.CASE_INSENSITIVE)};

    /** O clauza despre aer. note spune ce formulare vaga are. */
    public record AirClause(String text, String note) {
        // taiem clauzele lungi
        public String getShortText() {
            if (text.length() <= 320) return text;
            return text.substring(0, 320).strip() + "...";
        }
    }

    public record TopicInfo(String name, boolean covered) { }

    /** verdict: NONE, VAGUE sau CLEAR. */
    public record Result(String verdict, String verdictText, List<AirClause> clauses, List<TopicInfo> topics) {

        public boolean isFound() { return !clauses.isEmpty(); }

        // clasa CSS pentru culoare
        public String getCss() {
            if (verdict.equals("CLEAR")) return "ok";
            if (verdict.equals("VAGUE")) return "part";
            return "yes";
        }

        public List<TopicInfo> getNotCovered() {
            List<TopicInfo> result = new ArrayList<>();
            for (TopicInfo t : topics) {
                if (!t.covered()) result.add(t);
            }
            return result;
        }

        // propozitia de sub verdict
        public String getSummary() {
            if (clauses.isEmpty()) return "No clause about aircraft, drones or airspace was found in the text.";
            String where = clauses.size() == 1 ? "1 clause" : clauses.size() + " clauses";
            int missing = getNotCovered().size();
            if (missing == 0) return "The text mentions aircraft in " + where + " and covers the usual topics.";
            String verb = missing == 1 ? " topic is" : " topics are";
            return "The text mentions aircraft in " + where + ", but " + missing + verb + " not covered.";
        }
    }

    private AirspaceFinder() { }

    public static Result find(String text) {
        List<AirClause> found = new ArrayList<>();
        StringBuilder all = new StringBuilder();
        boolean someVague = false;

        for (String part : ClauseSplitter.split(text == null ? "" : text)) {
            if (!AIR.matcher(part).find()) continue;
            String note = "";
            var vague = VAGUE.matcher(part);
            if (vague.find()) {
                note = "Vague wording: \"" + vague.group() + "\"";
                someVague = true;
            }
            found.add(new AirClause(part, note));
            all.append(part).append(' ');
        }

        // ce subiecte apar in clauze
        List<TopicInfo> topics = new ArrayList<>();
        int missing = 0;
        for (int i = 0; i < TOPIC_NAMES.length; i++) {
            boolean covered = TOPIC_WORDS[i].matcher(all).find();
            if (!covered) missing++;
            topics.add(new TopicInfo(TOPIC_NAMES[i], covered));
        }

        if (found.isEmpty()) return new Result("NONE", "No rules", found, topics);
        if (missing >= 2 || someVague) return new Result("VAGUE", "Partly covered", found, topics);
        return new Result("CLEAR", "Clear rules", found, topics);
    }
}
