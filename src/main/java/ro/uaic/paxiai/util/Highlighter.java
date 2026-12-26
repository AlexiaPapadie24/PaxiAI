package ro.uaic.paxiai.util;

import java.util.List;

/**
 * Transforma textul in HTML si coloreaza cu galben frazele ambigue.
 * Cautarea compara doar litere si cifre, ca spatiile ciudate din PDF sa nu strice nimic.
 */
public final class Highlighter {

    private Highlighter() { }

    public static String toHtml(String text, List<String> phrases) {
        StringBuilder html = new StringBuilder();
        for (String paragraph : text.split("\n")) {
            if (paragraph.isBlank()) continue;
            html.append("<p>").append(markParagraph(paragraph, phrases)).append("</p>\n");
        }
        return html.toString();
    }

    private static String markParagraph(String paragraph, List<String> phrases) {
        // pastram doar literele si cifrele, iar position retine locul lor in text
        StringBuilder letters = new StringBuilder();
        int[] position = new int[paragraph.length()];
        for (int i = 0; i < paragraph.length(); i++) {
            char c = paragraph.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                position[letters.length()] = i;
                letters.append(Character.toLowerCase(c));
            }
        }
        String haystack = letters.toString();

        // marked retine ce caractere se coloreaza
        boolean[] marked = new boolean[paragraph.length()];
        for (String phrase : phrases) {
            if (phrase == null) continue;
            // daca fraza are "...", cautam fiecare bucata
            for (String part : phrase.split("\\.{3}|\u2026")) {
                String needle = lettersOnly(part);
                if (needle.length() < 6) continue;
                int at = haystack.indexOf(needle);
                while (at >= 0) {
                    int end = at + needle.length() - 1;
                    for (int i = position[at]; i <= position[end]; i++) marked[i] = true;
                    at = haystack.indexOf(needle, at + needle.length());
                }
            }
        }

        // scriem paragraful si punem mark unde trebuie
        StringBuilder out = new StringBuilder();
        boolean open = false;
        for (int i = 0; i < paragraph.length(); i++) {
            if (marked[i] && !open) { out.append("<mark>"); open = true; }
            if (!marked[i] && open) { out.append("</mark>"); open = false; }
            out.append(escape(paragraph.charAt(i)));
        }
        if (open) out.append("</mark>");
        return out.toString();
    }

    private static String lettersOnly(String text) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (Character.isLetterOrDigit(c)) sb.append(Character.toLowerCase(c));
        }
        return sb.toString();
    }

    // caractere speciale HTML
    private static String escape(char c) {
        if (c == '&') return "&amp;";
        if (c == '<') return "&lt;";
        if (c == '>') return "&gt;";
        if (c == '"') return "&quot;";
        return String.valueOf(c);
    }
}
