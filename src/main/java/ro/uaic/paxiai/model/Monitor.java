package ro.uaic.paxiai.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * ce arata sectiunea Monitoring. Fiecare obligatie are data reala, statusul si o bara de progres
 * Se calculeaza din datele existente
 */
public record Monitor(List<Row> rows, int done, int total, int percent) {

    /**un rand din lista. css e done, late sau gol. */
    public record Row(int index, String party, String text, String clause,
                      String dueDate, String dueNote, String css, String status) { }

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    /**
     * @param start    data de start, null daca nu e aleasa
     * @param statuses statusul fiecarei obligatii, lipsa inseamna PENDING
     * @param today    data de azi
     */
    public static Monitor build(Analysis analysis, LocalDate start, Map<Integer, String> statuses, LocalDate today) {
        List<Analysis.Obligation> all = analysis.obligations();

        // intai cele cu termen, la sfarsit cele fara
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) order.add(i);
        order.sort((a, b) -> Integer.compare(sortKey(all.get(a)), sortKey(all.get(b))));

        List<Row> rows = new ArrayList<>();
        int done = 0;
        for (int i : order) {
            String status = statuses.getOrDefault(i, "PENDING");
            if (status.equals("DONE")) done++;
            rows.add(makeRow(i, all.get(i), status, start, today));
        }
        int percent = rows.isEmpty() ? 0 : done * 100 / rows.size();
        return new Monitor(rows, done, rows.size(), percent);
    }

    // cheia de sortare, fara termen inseamna foarte mare
    private static int sortKey(Analysis.Obligation o) {
        return o.deadlineHours() == null ? Integer.MAX_VALUE : o.deadlineHours();
    }

    private static Row makeRow(int index, Analysis.Obligation o, String status, LocalDate start, LocalDate today) {
        String clause = o.clause() == null ? "" : o.clause();
        Integer hours = o.deadlineHours();

        // fara termen exact
        if (hours == null) {
            return new Row(index, o.party(), o.text(), clause, "No exact date", "", cssFor(status, false), status);
        }
        // fara data de start aratam doar termenul din text
        if (start == null) {
            String note = hours == 0 ? "" : "after the start";
            return new Row(index, o.party(), o.text(), clause, o.when(), note, cssFor(status, false), status);
        }

        LocalDate due = start.plusDays(hours / 24);
        long daysLeft = ChronoUnit.DAYS.between(today, due);
        boolean late = !status.equals("DONE") && daysLeft < 0;

        String note;
        if (status.equals("DONE")) {
            note = hours == 0 ? "at the start" : o.when() + " after the start";
        } else if (status.equals("VIOLATED")) {
            note = "marked as violated";
        } else if (daysLeft > 1) {
            note = "in " + daysLeft + " days";
        } else if (daysLeft == 1) {
            note = "tomorrow";
        } else if (daysLeft == 0) {
            note = "today";
        } else if (daysLeft == -1) {
            note = "1 day overdue";
        } else {
            note = -daysLeft + " days overdue";
        }
        return new Row(index, o.party(), o.text(), clause, DATE.format(due), note, cssFor(status, late), status);
    }

    private static String cssFor(String status, boolean late) {
        if (status.equals("DONE")) return "done";
        if (status.equals("VIOLATED") || late) return "late";
        return "";
    }
}
