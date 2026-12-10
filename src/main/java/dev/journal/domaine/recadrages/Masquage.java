package dev.journal.domaine.recadrages;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RG-0015 : remplace par « [secret masqué] » tout ce qui ressemble à un secret, et compte les remplacements. Les faux
 * positifs sont acceptés.
 */
public record Masquage(String texte, int masquages) {

    public static final String MASQUE = "[secret masqué]";

    /** Nom évocateur, séparateur ({@code =}, {@code :} ou espace), {@code Bearer} éventuel, puis la valeur, masquée. */
    private static final Pattern APRES_NOM = Pattern.compile(
            "(\\b(?:password|mot de passe|token|secret|api_key|apikey|authorization)(?:\\s*[=:]\\s*|\\s+)"
                    + "(?:Bearer\\s+)?)(\\S+)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    public static Masquage masquer(String texte) {
        Matcher valeur = APRES_NOM.matcher(texte);
        StringBuilder resultat = new StringBuilder();
        int masquages = 0;
        while (valeur.find()) {
            valeur.appendReplacement(resultat, Matcher.quoteReplacement(valeur.group(1) + MASQUE));
            masquages++;
        }
        valeur.appendTail(resultat);
        return new Masquage(resultat.toString(), masquages);
    }
}
