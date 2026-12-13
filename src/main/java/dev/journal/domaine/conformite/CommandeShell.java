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

    /** {@code <<MOT}, {@code <<'MOT'}, {@code <<"MOT"}, {@code <<-MOT} ; groupe 1 : le tiret, groupe 2 : le mot. */
    private static final Pattern HEREDOC = Pattern.compile("<<(-?)\\s*['\"]?([A-Za-z_][A-Za-z0-9_]*)['\"]?");

    /** Here-string PowerShell : {@code @'} en fin de ligne jusqu'à {@code '@} en début de ligne (ou {@code @"…"@}). */
    private static final Pattern HERE_STRING = Pattern.compile("@(['\"])\\n.*?\\n\\1@", Pattern.DOTALL);

    private final String texteActif;

    private CommandeShell(String texteActif) {
        this.texteActif = texteActif;
    }

    public static CommandeShell de(String commande) {
        return new CommandeShell(sansHeredocs(HERE_STRING.matcher(commande).replaceAll("")));
    }

    public String texteActif() {
        return texteActif;
    }

    /** Retire le corps de chaque heredoc, jusqu'à la ligne du délimiteur comprise ; la ligne d'ouverture reste. */
    private static String sansHeredocs(String commande) {
        List<String> gardees = new ArrayList<>();
        String[] lignes = commande.split("\n", -1);
        for (int i = 0; i < lignes.length; i++) {
            gardees.add(lignes[i]);
            Matcher heredoc = HEREDOC.matcher(lignes[i]);
            if (heredoc.find()) {
                boolean tiret = !heredoc.group(1).isEmpty();
                String mot = heredoc.group(2);
                i++;
                while (i < lignes.length && !(tiret ? lignes[i].stripLeading() : lignes[i]).equals(mot)) {
                    i++;
                }
            }
        }
        return String.join("\n", gardees);
    }
}
