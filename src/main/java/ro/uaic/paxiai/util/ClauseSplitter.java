package ro.uaic.paxiai.util;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Imparte textul in bucati mici, cam cate una pe clauza. */
public final class ClauseSplitter {

    /** Un rand care incepe o clauza noua, de exemplu Article 3 sau 4. */
    public static final Pattern HEADING = Pattern.compile(
            "^(Article|ARTICLE|Section|SECTION|Clause|CLAUSE|Art\\.)\\s+[0-9IVXivx]+.*"
                    + "|^[0-9]+(\\.[0-9]+)*[.)]\\s+.*");

    private static final int MIN = 250;     // bucata prea scurta se lipeste de urmatoarea
    private static final int MAX = 1200;    // bucata prea lunga se taie la capat de propozitie

    private ClauseSplitter() { }

    public static List<String> split(String text) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String line : text.split("\n")) {
            String t = line.strip();
            boolean newClause = t.isEmpty() || HEADING.matcher(t).matches();
            if (newClause && current.length() >= MIN) {
                addCut(parts, current.toString());
                current.setLength(0);
            }
            if (!t.isEmpty()) {
                if (current.length() > 0) current.append(' ');
                current.append(t);
            }
        }
        if (current.length() > 0) addCut(parts, current.toString());
        return parts;
    }

    // taie o bucata lunga la capat de propozitie
    private static void addCut(List<String> parts, String part) {
        while (part.length() > MAX) {
            int cut = part.lastIndexOf(". ", MAX);
            if (cut < MIN) cut = part.lastIndexOf(' ', MAX);
            if (cut < MIN) cut = MAX;
            parts.add(part.substring(0, cut + 1).strip());
            part = part.substring(cut + 1).strip();
        }
        if (!part.isBlank()) parts.add(part);
    }

    /** Cautare simpla, bucatile cu cele mai multe cuvinte comune cu textul cautat. */
    public static List<String> topByKeywords(List<String> parts, String query, int n) {
        Set<String> words = words(query);
        List<String> sorted = new ArrayList<>(parts);
        // cele mai potrivite primele
        sorted.sort((a, b) -> overlap(b, words) - overlap(a, words));
        if (sorted.size() > n) return new ArrayList<>(sorted.subList(0, n));
        return sorted;
    }

    private static int overlap(String part, Set<String> words) {
        Set<String> partWords = words(part);
        partWords.retainAll(words);
        return partWords.size();
    }

    private static Set<String> words(String s) {
        Set<String> result = new HashSet<>();
        for (String w : s.toLowerCase().split("[^\\p{L}0-9]+")) {
            if (w.length() > 3) result.add(w);
        }
        return result;
    }
}
