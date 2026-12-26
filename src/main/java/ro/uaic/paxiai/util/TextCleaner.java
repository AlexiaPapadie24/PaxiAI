package ro.uaic.paxiai.util;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Curata textul din PDF. */
public final class TextCleaner {

    // numere de pagina, de exemplu 12 sau Page 3
    private static final Pattern PAGE_NUMBER = Pattern.compile(
            "^(Page\\s+)?[0-9]+(\\s*(/|of)\\s*[0-9]+)?$", Pattern.CASE_INSENSITIVE);

    private TextCleaner() { }

    public static String clean(String raw) {
        // 1. spatiile speciale devin normale, cuvintele rupte cu cratima se lipesc
        // doar daca litera urmatoare e mica, ca Nagorno-Karabakh sa ramana cu cratima
        String text = raw.replace("\r\n", "\n");
        text = text.replaceAll("[\\u00A0\\u2007\\u202F]", " ");
        text = text.replaceAll("(\\p{Ll})-\\n(\\p{Ll})", "$1$2");
        String[] lines = text.split("\n");

        // 2. numaram randurile scurte, cele repetate de multe ori sunt antete
        Map<String, Integer> count = new HashMap<>();
        for (String line : lines) {
            String t = line.strip();
            if (!t.isEmpty() && t.length() <= 80) count.merge(t, 1, Integer::sum);
        }

        // 3. refacem textul fara numere de pagina si antete
        StringBuilder out = new StringBuilder();
        for (String line : lines) {
            String t = line.strip();
            boolean heading = ClauseSplitter.HEADING.matcher(t).matches();
            if (PAGE_NUMBER.matcher(t).matches()) continue;
            if (!heading && count.getOrDefault(t, 0) >= 3) continue;

            if (t.isEmpty()) {
                if (out.length() > 0 && !endsWithBlankLine(out)) out.append("\n\n");
            } else if (out.length() == 0 || endsWithBlankLine(out)) {
                out.append(t);
            } else if (heading) {
                out.append('\n').append(t);
            } else if (endsWithLetterAndHyphen(out)) {
                out.append(t);   // lipim cele doua parti
            } else {
                out.append(' ').append(t);
            }
        }
        return out.toString().replaceAll("[ \\t]+", " ").strip();
    }

    private static boolean endsWithLetterAndHyphen(StringBuilder sb) {
        int n = sb.length();
        return n >= 2 && sb.charAt(n - 1) == '-' && Character.isLetter(sb.charAt(n - 2));
    }

    private static boolean endsWithBlankLine(StringBuilder sb) {
        int n = sb.length();
        return n >= 2 && sb.charAt(n - 1) == '\n' && sb.charAt(n - 2) == '\n';
    }
}
