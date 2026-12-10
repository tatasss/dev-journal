package dev.journal.domaine.recadrages;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** RG-0014 : le programme lancé par une commande shell, qui sert à regrouper les commandes en échec. */
public final class Programme {

    /** Extensions d'exécutables retirées ; une autre extension est gardée. */
    private static final List<String> EXTENSIONS = List.of(".cmd", ".exe", ".bat", ".ps1", ".sh");

    private Programme() {
    }

    public static String de(String commande) {
        return nomDeFichier(mots(commande).getFirst());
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
