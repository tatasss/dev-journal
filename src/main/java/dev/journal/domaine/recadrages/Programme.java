package dev.journal.domaine.recadrages;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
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

    /** Le programme du premier segment qui en lance un ; à défaut, le premier mot de la commande. */
    public static String de(String commande) {
        return segments(commande).stream().map(Programme::programmeDuSegment).flatMap(Optional::stream).findFirst()
                .orElseGet(() -> Mots.de(commande).stream().findFirst().map(Programme::nomDeFichier).orElse(INCONNU));
    }

    /** Le programme d'un segment ; vide si le segment ne fait que changer de répertoire ou affecter une constante. */
    private static Optional<String> programmeDuSegment(String segment) {
        if (segment.strip().startsWith("$") && segment.contains("=")) {
            return programmeAffecte(segment.substring(segment.indexOf('=') + 1).strip());
        }
        return Mots.de(segment).stream().dropWhile(Programme::estAffectation).findFirst()
                .filter(mot -> !CHANGEMENTS_DE_REPERTOIRE.contains(mot.toLowerCase(Locale.ROOT)))
                .map(Programme::nomDeFichier);
    }

    /** Affectation PowerShell : sautée si sa valeur est une constante (Q-T3), sinon le premier mot de la valeur. */
    private static Optional<String> programmeAffecte(String valeur) {
        if (valeur.isEmpty() || !debutDeCommande(valeur.charAt(0))) {
            return Optional.empty();
        }
        return Optional.of(nomDeFichier(Mots.de(valeur).getFirst()));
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
        int debut = 0;
        char guillemet = 0;
        for (int i = 0; i < commande.length(); i++) {
            guillemet = guillemetApres(guillemet, commande.charAt(i));
            int separateur = guillemet == 0 ? longueurDuSeparateur(commande, i) : 0;
            if (separateur > 0) {
                segments.add(commande.substring(debut, i));
                i += separateur - 1;
                debut = i + 1;
            }
        }
        segments.add(commande.substring(debut));
        return segments;
    }

    /** Le guillemet ouvert après le caractère {@code c} ; 0 hors guillemets. */
    private static char guillemetApres(char ouvert, char c) {
        if (ouvert != 0) {
            return c == ouvert ? 0 : ouvert;
        }
        return c == '"' || c == '\'' ? c : 0;
    }

    /** {@code ;} compte 1 caractère, {@code &&} et {@code ||} 2 ; 0 si la commande n'est pas coupée ici. */
    private static int longueurDuSeparateur(String commande, int i) {
        char c = commande.charAt(i);
        if (c == ';') {
            return 1;
        }
        boolean double_ = (c == '&' || c == '|') && i + 1 < commande.length() && commande.charAt(i + 1) == c;
        return double_ ? 2 : 0;
    }

    /** Le nom du fichier, sans chemin ni extension d'exécutable, casse gardée. */
    private static String nomDeFichier(String mot) {
        String fichier = mot.substring(Math.max(mot.lastIndexOf('/'), mot.lastIndexOf('\\')) + 1);
        String minuscules = fichier.toLowerCase(Locale.ROOT);
        return EXTENSIONS.stream().filter(minuscules::endsWith).findFirst()
                .map(extension -> fichier.substring(0, fichier.length() - extension.length()))
                .orElse(fichier);
    }

    /** Les mots séparés par des blancs ; un passage entre guillemets fait partie du mot, sans ses guillemets. */
    private static final class Mots {

        private final List<String> mots = new ArrayList<>();
        private final StringBuilder mot = new StringBuilder();
        private char guillemet;
        private boolean commence;

        static List<String> de(String texte) {
            Mots decoupage = new Mots();
            texte.chars().forEach(c -> decoupage.lire((char) c));
            decoupage.terminerLeMot();
            return decoupage.mots;
        }

        private void lire(char c) {
            if (guillemet != 0) {
                dansLesGuillemets(c);
            } else if (c == '"' || c == '\'') {
                guillemet = c;
                commence = true;
            } else if (Character.isWhitespace(c)) {
                terminerLeMot();
            } else {
                mot.append(c);
                commence = true;
            }
        }

        private void dansLesGuillemets(char c) {
            if (c == guillemet) {
                guillemet = 0;
            } else {
                mot.append(c);
            }
        }

        private void terminerLeMot() {
            if (commence) {
                mots.add(mot.toString());
                mot.setLength(0);
                commence = false;
            }
        }
    }
}
