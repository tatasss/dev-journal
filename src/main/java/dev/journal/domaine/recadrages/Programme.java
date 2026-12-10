package dev.journal.domaine.recadrages;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** RG-0014 : le programme lancé par une commande shell, qui sert à regrouper les commandes en échec. */
public final class Programme {

    /** Programme d'une commande vide. */
    public static final String INCONNU = "inconnu";
    /** Extensions d'exécutables retirées ; une autre extension est gardée. */
    private static final List<String> EXTENSIONS = List.of(".cmd", ".exe", ".bat", ".ps1", ".sh");
    /** Commandes qui changent de répertoire, sautées (en minuscules). */
    private static final List<String> CHANGEMENTS_DE_REPERTOIRE = List.of("cd", "set-location", "pushd");
    private static final Pattern NOM_EGAL_VALEUR = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*=.*", Pattern.DOTALL);

    private Programme() {
    }

    public static String de(String commande) {
        for (String segment : segments(commande)) {
            if (segment.strip().startsWith("$") && segment.contains("=")) {
                // Affectation PowerShell : sautée si sa valeur est une constante (Q-T3).
                String valeur = segment.substring(segment.indexOf('=') + 1).strip();
                if (valeur.isEmpty() || !debutDeCommande(valeur.charAt(0))) {
                    continue;
                }
                return nomDeFichier(mots(valeur).getFirst());
            }
            List<String> mots = mots(segment).stream().dropWhile(Programme::estAffectation).toList();
            if (!mots.isEmpty() && !CHANGEMENTS_DE_REPERTOIRE.contains(mots.getFirst().toLowerCase(Locale.ROOT))) {
                return nomDeFichier(mots.getFirst());
            }
        }
        List<String> mots = mots(commande);
        return mots.isEmpty() ? INCONNU : nomDeFichier(mots.getFirst());
    }

    /** Une valeur qui commence par une lettre ou par un chemin est une commande, pas une constante. */
    private static boolean debutDeCommande(char c) {
        return Character.isLetter(c) || c == '.' || c == '\\' || c == '/';
    }

    /** Un mot {@code NOM=valeur} placé devant la commande. */
    private static boolean estAffectation(String mot) {
        return NOM_EGAL_VALEUR.matcher(mot).matches();
    }

    /** Les commandes enchaînées par {@code &&}, {@code ||} ou {@code ;}, hors guillemets. */
    private static List<String> segments(String commande) {
        List<String> segments = new ArrayList<>();
        StringBuilder segment = new StringBuilder();
        char guillemet = 0;
        for (int i = 0; i < commande.length(); i++) {
            char c = commande.charAt(i);
            if (guillemet != 0) {
                guillemet = c == guillemet ? 0 : guillemet;
            } else if (c == '"' || c == '\'') {
                guillemet = c;
            } else if (c == ';' || ((c == '&' || c == '|') && i + 1 < commande.length()
                    && commande.charAt(i + 1) == c)) {
                segments.add(segment.toString());
                segment.setLength(0);
                i += c == ';' ? 0 : 1;
                continue;
            }
            segment.append(c);
        }
        segments.add(segment.toString());
        return segments;
    }

    /** Les mots séparés par des blancs ; un passage entre guillemets fait partie du mot, sans ses guillemets. */
    private static List<String> mots(String texte) {
        List<String> mots = new ArrayList<>();
        StringBuilder mot = new StringBuilder();
        char guillemet = 0;
        boolean commence = false;
        for (char c : texte.toCharArray()) {
            if (guillemet != 0) {
                if (c == guillemet) {
                    guillemet = 0;
                } else {
                    mot.append(c);
                }
            } else if (c == '"' || c == '\'') {
                guillemet = c;
                commence = true;
            } else if (Character.isWhitespace(c)) {
                if (commence) {
                    mots.add(mot.toString());
                    mot.setLength(0);
                    commence = false;
                }
            } else {
                mot.append(c);
                commence = true;
            }
        }
        if (commence) {
            mots.add(mot.toString());
        }
        return mots;
    }

    /** Le nom du fichier, sans chemin ni extension d'exécutable, casse gardée. */
    private static String nomDeFichier(String mot) {
        String fichier = mot.substring(Math.max(mot.lastIndexOf('/'), mot.lastIndexOf('\\')) + 1);
        String minuscules = fichier.toLowerCase(Locale.ROOT);
        return EXTENSIONS.stream().filter(minuscules::endsWith).findFirst()
                .map(extension -> fichier.substring(0, fichier.length() - extension.length()))
                .orElse(fichier);
    }
}
