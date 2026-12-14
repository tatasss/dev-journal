package dev.journal.domaine.conformite;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Le texte actif d'une commande shell (docs/tech/conformite.md, « Texte actif », Q-T2) : ce qui est exécuté, sans
 * le texte qu'elle ne fait que transmettre (corps de heredoc, here-string, chaîne entre guillemets).
 */
public final class CommandeShell {

    /**
     * {@code <<MOT}, {@code <<'MOT'}, {@code <<"MOT"}, {@code <<-MOT} ; groupe 1 : le tiret, groupe 2 : le mot. Une
     * here-string bash ({@code <<<}) n'en est pas un (conformite-TECH-05).
     */
    private static final Pattern HEREDOC = Pattern.compile("(?<!<)<<(?!<)(-?)\\s*['\"]?([A-Za-z_][A-Za-z0-9_]*)['\"]?");

    /** Here-string PowerShell : {@code @'} en fin de ligne jusqu'à {@code '@} en début de ligne (ou {@code @"…"@}). */
    private static final Pattern HERE_STRING = Pattern.compile("@(['\"])\\n.*?\\n\\1@", Pattern.DOTALL);

    /**
     * Chaîne entre guillemets simples ou doubles ; groupe 2 : son contenu. Le délimiteur d'un heredoc
     * ({@code <<'EOF'}) n'en est pas une, ni par son guillemet ouvrant ni par son guillemet fermant
     * (conformite-FONC-01) : la ligne d'ouverture reste telle quelle.
     */
    private static final Pattern CHAINE = Pattern.compile(
            "(?<!<<|<<-|<< |<<- )(?<!<<-? ?['\"][A-Za-z_][A-Za-z0-9_]{0,63})([\"'])(.*?)\\1", Pattern.DOTALL);
    /** Séparateurs de segments, hors guillemets : {@code &&}, {@code ||}, {@code ;}, {@code |}, fin de ligne. */
    private static final Pattern SEPARATEUR = Pattern.compile("&&|\\|\\||;|\\||\\n");

    /** RG-0005 : le programme git (chemin éventuel, {@code .exe} permis) suivi de la sous-commande {@code commit}. */
    private static final Pattern COMMIT = Pattern.compile("(^|[\\s/\\\\])git(\\.exe)?\\s+commit(\\s|$)");

    private final String texteActif;
    private final List<String> segments;
    private final List<String> segmentsSansCitations;

    private CommandeShell(String texteActif, List<String> segments, List<String> segmentsSansCitations) {
        this.texteActif = texteActif;
        this.segments = List.copyOf(segments);
        this.segmentsSansCitations = List.copyOf(segmentsSansCitations);
    }

    public static CommandeShell de(String commande) {
        String sansCorps = sansHeredocs(HERE_STRING.matcher(commande).replaceAll(""));
        List<String> segments = new ArrayList<>();
        List<String> sansCitations = new ArrayList<>();
        for (String brut : decouper(sansCorps)) {
            String segment = sansChaines(brut).strip();
            if (!segment.isEmpty()) {
                segments.add(segment);
                sansCitations.add(CHAINE.matcher(brut).replaceAll("\"\"").strip());
            }
        }
        return new CommandeShell(sansChaines(sansCorps), segments, sansCitations);
    }

    /**
     * RG-0011 : les mêmes segments, dans le même ordre, où toute chaîne entre guillemets est vidée : un {@code >}
     * cité n'y est plus.
     */
    public List<String> segmentsSansCitations() {
        return segmentsSansCitations;
    }

    public String texteActif() {
        return texteActif;
    }

    /** Les segments du texte actif, dans l'ordre, sans blancs autour ; aucun segment vide. */
    public List<String> segments() {
        return segments;
    }

    /** RG-0005 : un segment {@code git commit …} ou {@code git.exe commit …}. */
    public boolean estUnCommit() {
        return segments.stream().anyMatch(segment -> COMMIT.matcher(segment).find());
    }

    /** Une chaîne qui contient un blanc devient {@code ""} ; sans blanc, elle garde son contenu, sans guillemets. */
    private static String sansChaines(String texte) {
        return CHAINE.matcher(texte).replaceAll(chaine -> Matcher.quoteReplacement(
                chaine.group(2).chars().anyMatch(Character::isWhitespace) ? "\"\"" : chaine.group(2)));
    }

    /** Coupe sur les séparateurs qui ne sont pas à l'intérieur d'une chaîne entre guillemets. */
    private static List<String> decouper(String texte) {
        List<String> morceaux = new ArrayList<>();
        Matcher chaine = CHAINE.matcher(texte);
        int debutMorceau = 0;
        int position = 0;
        while (position < texte.length()) {
            int finChaine = chaine.find(position) ? chaine.start() : texte.length();
            Matcher separateur = SEPARATEUR.matcher(texte).region(position, finChaine);
            while (separateur.find()) {
                morceaux.add(texte.substring(debutMorceau, separateur.start()));
                debutMorceau = separateur.end();
            }
            position = finChaine < texte.length() ? chaine.end() : texte.length();
        }
        morceaux.add(texte.substring(debutMorceau));
        return morceaux;
    }

    /** Retire le corps de chaque heredoc, jusqu'à la ligne du délimiteur comprise ; la ligne d'ouverture reste. */
    private static String sansHeredocs(String commande) {
        List<String> gardees = new ArrayList<>();
        String[] lignes = commande.split("\n", -1);
        for (int i = 0; i < lignes.length; i++) {
            gardees.add(lignes[i]);
            Matcher heredoc = HEREDOC.matcher(lignes[i]);
            if (heredoc.find()) {
                i = finDuCorps(lignes, i + 1, heredoc.group(2), !heredoc.group(1).isEmpty());
            }
        }
        return String.join("\n", gardees);
    }

    /** L'indice de la ligne du délimiteur à partir de {@code debut} (blancs de tête ignorés avec {@code <<-}). */
    private static int finDuCorps(String[] lignes, int debut, String mot, boolean tiret) {
        int i = debut;
        while (i < lignes.length && !(tiret ? lignes[i].stripLeading() : lignes[i]).equals(mot)) {
            i++;
        }
        return i;
    }
}
