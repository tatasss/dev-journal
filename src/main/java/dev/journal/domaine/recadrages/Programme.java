package dev.journal.domaine.recadrages;

import java.util.List;
import java.util.Locale;

/** RG-0014 : le programme lancé par une commande shell, qui sert à regrouper les commandes en échec. */
public final class Programme {

    /** Extensions d'exécutables retirées ; une autre extension est gardée. */
    private static final List<String> EXTENSIONS = List.of(".cmd", ".exe", ".bat", ".ps1", ".sh");

    private Programme() {
    }

    public static String de(String commande) {
        return nomDeFichier(commande.strip().split("\\s+")[0]);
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
