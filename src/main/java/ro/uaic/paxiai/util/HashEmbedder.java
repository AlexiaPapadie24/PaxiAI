package ro.uaic.paxiai.util;

/**
 * Embedding foarte simplu, doar pentru modul DEMO.
 * Fiecare cuvant intra intr-una din 256 de casute. Texte asemanatoare dau vectori asemanatori.
 */
public final class HashEmbedder {

    private static final int SIZE = 256;

    private HashEmbedder() { }

    public static double[] embed(String text) {
        double[] v = new double[SIZE];
        for (String w : text.toLowerCase().split("[^\\p{L}0-9]+")) {
            if (w.length() > 3) v[Math.floorMod(w.hashCode(), SIZE)] += 1;
        }
        double norm = 0;
        for (double x : v) norm += x * x;
        norm = Math.sqrt(norm);
        if (norm > 0) {
            for (int i = 0; i < SIZE; i++) v[i] /= norm;
        }
        return v;
    }
}
