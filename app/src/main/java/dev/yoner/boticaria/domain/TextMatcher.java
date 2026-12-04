package dev.yoner.boticaria.domain;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Normalización y coincidencia de texto sin tildes ni distinción de mayúsculas. */
public final class TextMatcher {

    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private TextMatcher() {
    }

    /**
     * Convierte a minúsculas, elimina tildes y diéresis mediante NFD, colapsa espacios y
     * recorta extremos. {@code null} produce {@code ""}.
     */
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        String withoutMarks = DIACRITICS.matcher(decomposed).replaceAll("");
        String lower = withoutMarks.toLowerCase(Locale.ROOT);
        return WHITESPACE.matcher(lower).replaceAll(" ").trim();
    }

    /**
     * Devuelve {@code true} si la consulta está vacía; si no, exige que cada palabra de
     * la consulta aparezca dentro del texto normalizado.
     */
    public static boolean matches(String text, String query) {
        String normalizedQuery = normalize(query);
        if (normalizedQuery.isEmpty()) {
            return true;
        }
        String normalizedText = normalize(text);
        String[] terms = normalizedQuery.split(" ");
        for (String term : terms) {
            if (!normalizedText.contains(term)) {
                return false;
            }
        }
        return true;
    }
}
