package dev.journal.domaine.recadrages;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RG-0015 : remplace par « [secret masqué] » tout ce qui ressemble à un secret, et compte les remplacements. Les faux
 * positifs sont acceptés. Les règles s'appliquent dans l'ordre : nom évocateur, jetons de forme connue, puis suites de
 * 32 caractères.
 */
public record Masquage(String texte, int masquages) {

    public static final String MASQUE = "[secret masqué]";

    /** Caractères d'un jeton : lettres, chiffres, {@code -} et {@code _}. */
    private static final String JETON = "[A-Za-z0-9_-]";

    /**
     * La valeur après un nom évocateur : entre guillemets, guillemets compris, jusqu'au guillemet fermant de la même
     * ligne (sans lui, jusqu'à la fin de la ligne) ; sinon jusqu'au premier blanc (recadrages-TECH-08).
     */
    private static final String VALEUR = "(?:\"[^\"\\r\\n]*\"?|'[^'\\r\\n]*'?|\\S+)";

    /** Caractères d'un bloc base64, standard ou adapté aux URL. */
    private static final String BASE64 = "[A-Za-z0-9+/=_-]";

    /**
     * Chaque règle garde son groupe 1 (ce qui précède le secret, vide s'il n'y en a pas) et masque le reste.
     * Nom évocateur, séparateur ({@code =}, {@code :} ou espace), {@code Bearer} éventuel, puis la valeur ; jetons
     * de forme connue, entiers.
     */
    private static final List<Pattern> REGLES = List.of(
            Pattern.compile("(\\b(?:password|mot de passe|token|secret|api_key|apikey|authorization)"
                            + "(?:\\s*[=:]\\s*|\\s+)(?:Bearer\\s+)?)" + VALEUR,
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE),
            Pattern.compile("()(?<!" + JETON + ")(?:sk-|ghp_|gho_|github_pat_|xox|AKIA)" + JETON + "+"),
            // JWT : trois blocs base64 séparés par des points, le premier commençant par eyJ (en-tête « {" »).
            Pattern.compile("()(?<!" + BASE64 + ")eyJ" + BASE64 + "*\\." + BASE64 + "+\\." + BASE64 + "+(?!"
                    + BASE64 + ")"),
            // Suite d'au moins 32 caractères de jeton, entière, mêlant lettres et chiffres.
            Pattern.compile("()(?<!" + JETON + ")(?=" + JETON + "*[A-Za-z])(?=" + JETON + "*[0-9])" + JETON
                    + "{32,}(?!" + JETON + ")"));

    public static Masquage masquer(String texte) {
        String resultat = texte;
        int masquages = 0;
        for (Pattern regle : REGLES) {
            Matcher secret = regle.matcher(resultat);
            StringBuilder masque = new StringBuilder();
            while (secret.find()) {
                secret.appendReplacement(masque, Matcher.quoteReplacement(secret.group(1) + MASQUE));
                masquages++;
            }
            secret.appendTail(masque);
            resultat = masque.toString();
        }
        return new Masquage(resultat, masquages);
    }
}
