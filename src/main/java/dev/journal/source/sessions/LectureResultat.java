package dev.journal.source.sessions;

import com.fasterxml.jackson.databind.JsonNode;
import dev.journal.domaine.recadrages.Resultat;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/** Ce qu'a donné un appel d'outil, d'après l'entrée qui porte son résultat (docs/tech/recadrages.md, « Lecture »). */
final class LectureResultat {

    /** RG-0004 : message d'un hook, « …hook error: [commande du hook]: message ». */
    private static final Pattern MESSAGE_HOOK = Pattern.compile("\\[([^\\]]*)\\]: (.*)", Pattern.DOTALL);
    /** RG-0004 : catégorie du classifieur, « Reason: [catégorie] … ». */
    private static final Pattern CATEGORIE_CLASSIFIEUR = Pattern.compile("Reason: \\[([^\\]]*)\\]");
    /** RG-0004 : dernier argument de la commande du hook, entre guillemets ou non. */
    private static final Pattern DERNIER_ARGUMENT = Pattern.compile("(?:\"([^\"]*)\"|(\\S+))\\s*$");
    /**
     * RG-0014 : première ligne du résultat d'une commande shell terminée en échec. Un code Windows peut dépasser un
     * int (3221225477) ou être négatif (-1073741819, recadrages-TECH-13) ; au-delà de 18 chiffres, ce n'est plus un
     * code de sortie (recadrages-TECH-02).
     */
    private static final Pattern EXIT_CODE = Pattern.compile("\\AExit code (-?\\d{1,18})(?!\\d)");
    private static final String ERREUR_OUVRANTE = "<tool_use_error>";
    private static final String ERREUR_FERMANTE = "</tool_use_error>";

    private LectureResultat() {
    }

    static Resultat de(JsonNode entree) {
        JsonNode decision = entree.path("permissionDecision");
        if (decision.path("decision").asText().equals("reject")) {
            return refus(decision.path("reasonType").asText(), texteDuResultat(entree));
        }
        if (entree.path("toolDenialKind").asText().equals("user-rejected")) {
            return refusSansRaison(Resultat.Origine.UTILISATEUR);
        }
        if (blocsDeResultat(entree).anyMatch(bloc -> bloc.path("is_error").asBoolean())) {
            return echecOuErreur(texteDuResultat(entree));
        }
        return new Resultat.Reussi();
    }

    /** RG-0004 : l'origine du refus d'après {@code reasonType}, et sa raison d'après le message. */
    private static Resultat.Refus refus(String origine, String message) {
        return switch (origine) {
            case "classifier" -> new Resultat.Refus(Resultat.Origine.CLASSIFIEUR, Optional.empty(), Optional.empty(),
                    premierGroupe(CATEGORIE_CLASSIFIEUR.matcher(message)));
            case "safetyCheck" -> refusSansRaison(Resultat.Origine.VERIFICATION_SECURITE);
            default -> refusParHook(message);
        };
    }

    /** Sans commande entre crochets, le message entier (docs/tech/recadrages.md, « Lecture ») ; vide s'il est blanc. */
    private static Resultat.Refus refusParHook(String message) {
        Matcher hook = MESSAGE_HOOK.matcher(message);
        String raison = hook.find() ? hook.group(2) : message;
        return new Resultat.Refus(Resultat.Origine.HOOK, nomDuHook(message),
                Optional.of(raison).filter(texte -> !texte.isBlank()), Optional.empty());
    }

    private static Resultat.Refus refusSansRaison(Resultat.Origine origine) {
        return new Resultat.Refus(origine, Optional.empty(), Optional.empty(), Optional.empty());
    }

    /** RG-0014 : un code de sortie non nul est un échec de commande ; RG-0005 : tout le reste est une erreur. */
    private static Resultat echecOuErreur(String texte) {
        Matcher sortie = EXIT_CODE.matcher(texte);
        if (sortie.find() && Long.parseLong(sortie.group(1)) != 0) {
            return new Resultat.EchecCommande(Long.parseLong(sortie.group(1)),
                    premiereLigneNonVide(texte.substring(sortie.end())));
        }
        return new Resultat.Erreur(texte.replace(ERREUR_OUVRANTE, "").replace(ERREUR_FERMANTE, ""));
    }

    /** La première ligne non vide de la sortie, après la ligne du code de sortie. */
    private static Optional<String> premiereLigneNonVide(String apresLeCode) {
        return apresLeCode.lines().skip(1).filter(ligne -> !ligne.isBlank()).findFirst();
    }

    /** RG-0004 : le nom du fichier du dernier argument entre crochets, sans chemin ni extension. */
    private static Optional<String> nomDuHook(String message) {
        Matcher hook = MESSAGE_HOOK.matcher(message);
        if (!hook.find()) {
            return Optional.empty();
        }
        Matcher argument = DERNIER_ARGUMENT.matcher(hook.group(1));
        if (!argument.find()) {
            return Optional.empty();
        }
        return Optional.of(sansCheminNiExtension(argument.group(1) != null ? argument.group(1) : argument.group(2)));
    }

    private static String sansCheminNiExtension(String chemin) {
        String fichier = chemin.substring(Math.max(chemin.lastIndexOf('/'), chemin.lastIndexOf('\\')) + 1);
        int point = fichier.lastIndexOf('.');
        return point > 0 ? fichier.substring(0, point) : fichier;
    }

    private static Optional<String> premierGroupe(Matcher matcher) {
        return matcher.find() ? Optional.of(matcher.group(1)) : Optional.empty();
    }

    /** Le texte des blocs tool_result : une chaîne, ou les blocs de texte d'un tableau. */
    private static String texteDuResultat(JsonNode entree) {
        StringBuilder texte = new StringBuilder();
        blocsDeResultat(entree).forEach(bloc -> ajouterContenu(texte, bloc.path("content")));
        return texte.toString();
    }

    private static void ajouterContenu(StringBuilder texte, JsonNode contenu) {
        if (contenu.isTextual()) {
            texte.append(contenu.asText());
        }
        for (JsonNode partie : contenu) {
            if (!texte.isEmpty()) {
                texte.append('\n');
            }
            texte.append(partie.path("text").asText());
        }
    }

    private static Stream<JsonNode> blocsDeResultat(JsonNode entree) {
        return StreamSupport.stream(entree.path("message").path("content").spliterator(), false)
                .filter(bloc -> bloc.path("type").asText().equals("tool_result"));
    }
}
