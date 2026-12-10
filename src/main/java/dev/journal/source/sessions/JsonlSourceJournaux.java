package dev.journal.source.sessions;

import com.fasterxml.jackson.databind.JsonNode;
import dev.journal.application.recadrages.port.LectureJournaux;
import dev.journal.application.recadrages.port.SourceJournaux;
import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sessions principales lues comme des suites d'échanges pour le relevé des recadrages (format :
 * docs/tech/recadrages.md, « Lecture »). Ce qui est commun avec rapportHebdo est dans {@link LectureJsonl}.
 */
public final class JsonlSourceJournaux implements SourceJournaux {

    /** RG-0003 : marqueur d'interruption, variante « for tool use » comprise (docs/session-format.md). */
    private static final String INTERRUPTION = "[Request interrupted by user";
    private static final String INTERRUPTION_OUTIL = "[Request interrupted by user for tool use]";
    /** RG-0003 : notification de tâche d'une commande arrêtée par l'utilisateur (docs/session-format.md). */
    private static final Pattern TACHE_ARRETEE =
            Pattern.compile("<tool-use-id>([^<]+)</tool-use-id>.*<status>killed</status>", Pattern.DOTALL);
    /** RG-0004 : message d'un hook, « …hook error: [commande du hook]: message ». */
    private static final Pattern MESSAGE_HOOK = Pattern.compile("\\[([^\\]]*)\\]: (.*)", Pattern.DOTALL);
    /** RG-0005 : paramètres qui donnent la cible d'un outil, dans l'ordre. */
    private static final List<String> CIBLES =
            List.of("command", "file_path", "notebook_path", "path", "pattern", "url", "query");
    /**
     * RG-0014 : première ligne du résultat d'une commande shell terminée en échec. Un code Windows peut dépasser un
     * int (3221225477) ou être négatif (-1073741819, recadrages-TECH-13) ; au-delà de 18 chiffres, ce n'est plus un
     * code de sortie (recadrages-TECH-02).
     */
    private static final Pattern EXIT_CODE = Pattern.compile("\\AExit code (-?\\d{1,18})(?!\\d)");
    /** RG-0004 : catégorie du classifieur, « Reason: [catégorie] … ». */
    private static final Pattern CATEGORIE_CLASSIFIEUR = Pattern.compile("Reason: \\[([^\\]]*)\\]");
    /** RG-0004 : dernier argument de la commande du hook, entre guillemets ou non. */
    private static final Pattern DERNIER_ARGUMENT = Pattern.compile("(?:\"([^\"]*)\"|(\\S+))\\s*$");

    private final Path dossierSessions;

    public JsonlSourceJournaux(Path dossierSessions) {
        this.dossierSessions = dossierSessions;
    }

    @Override
    public LectureJournaux journaux() {
        LectureJsonl.Lus<JournalSession> lus = LectureJsonl.lireDossier(dossierSessions, JsonlSourceJournaux::lire);
        return new LectureJournaux(lus.elements(), lus.illisibles());
    }

    /** Le journal du fichier ; vide si le fichier ne peut pas être lu du tout (RG-0012). */
    private static Optional<JournalSession> lire(Path fichier) {
        String id = LectureJsonl.idSession(fichier);
        var lecture = new Object() {
            Optional<Path> repertoireLancement = Optional.empty();
            Optional<String> titreDonne = Optional.empty();
            Optional<String> titreGenere = Optional.empty();
            final List<Echange> echanges = new ArrayList<>();
            final Set<String> issueDe = new LinkedHashSet<>();
            /** RG-0003 : commandes arrêtées par l'utilisateur, d'après les notifications de tâche. */
            final Set<String> arretees = new HashSet<>();
            /** RG-0003 : la dernière entrée user ou assistant est un refus de permission par l'utilisateur. */
            boolean refusJusteAvant;
        };
        try {
            int lignesIgnorees = LectureJsonl.parcourir(fichier, lue -> {
                JsonNode entree = lue.json();
                if (lecture.repertoireLancement.isEmpty()) {
                    lecture.repertoireLancement = lue.repertoire();
                }
                Position position = new Position(fichier, lue.ligne());
                if (LectureJsonl.estPromptHumain(entree) && lue.horodatage().isPresent()) {
                    lecture.echanges.add(new Echange.Prompt(lue.horodatage().get(), LectureJsonl.idEntree(entree),
                            position, entree.path("message").path("content").asText()));
                }
                if (lue.type().equals("user") && lue.horodatage().isPresent()) {
                    for (JsonNode bloc : entree.path("message").path("content")) {
                        if (bloc.path("type").asText().equals("text")
                                && bloc.path("text").asText().startsWith(INTERRUPTION) && !lecture.refusJusteAvant) {
                            if (bloc.path("text").asText().startsWith(INTERRUPTION_OUTIL)) {
                                appelSansResultat(lecture.echanges).ifPresent(appel -> lecture.echanges.add(
                                        new Echange.ResultatOutil(lue.horodatage().get(), LectureJsonl.idEntree(entree),
                                                position, appel.id(), new Resultat.Interrompu())));
                            }
                            lecture.echanges.add(new Echange.Interruption(lue.horodatage().get(),
                                    LectureJsonl.idEntree(entree), position));
                        }
                        if (bloc.path("type").asText().equals("tool_result")) {
                            lecture.echanges.add(new Echange.ResultatOutil(lue.horodatage().get(),
                                    LectureJsonl.idEntree(entree), position, bloc.path("tool_use_id").asText(),
                                    resultat(entree)));
                        }
                    }
                }
                if (lue.type().equals("assistant") && lue.horodatage().isPresent()) {
                    for (JsonNode bloc : entree.path("message").path("content")) {
                        switch (bloc.path("type").asText()) {
                            case "text" -> lecture.echanges.add(new Echange.Reponse(lue.horodatage().get(),
                                    LectureJsonl.idEntree(entree), position, bloc.path("text").asText()));
                            case "tool_use" -> lecture.echanges.add(new Echange.AppelOutil(lue.horodatage().get(),
                                    LectureJsonl.idEntree(entree), position, bloc.path("id").asText(),
                                    bloc.path("name").asText(), cible(bloc.path("input"))));
                            default -> {
                                // thinking et autres blocs : sans effet sur le relevé.
                            }
                        }
                    }
                }
                if (lue.type().equals("user") || lue.type().equals("assistant")) {
                    lecture.refusJusteAvant = entree.path("toolDenialKind").asText().equals("user-rejected");
                }
                if (lue.type().equals("queue-operation")) {
                    Matcher notification = TACHE_ARRETEE.matcher(entree.path("content").asText());
                    if (notification.find()) {
                        lecture.arretees.add(notification.group(1));
                    }
                }
                // rapportHebdo-RG-0007 : le dernier titre du fichier l'emporte ; un titre blanc est ignoré.
                LectureJsonl.titre(entree, "custom-title", "customTitle").ifPresent(titre -> lecture.titreDonne =
                        Optional.of(titre));
                LectureJsonl.titre(entree, "ai-title", "aiTitle").ifPresent(titre -> lecture.titreGenere =
                        Optional.of(titre));
                LectureJsonl.issueDe(entree, id, lecture.issueDe);
            });
            // RG-0003 (Q-T1) : la notification arrive après le résultat, qu'elle change en « interrompu ».
            List<Echange> echanges = lecture.echanges.stream()
                    .map(echange -> echange instanceof Echange.ResultatOutil resultat
                            && lecture.arretees.contains(resultat.idAppel())
                            ? new Echange.ResultatOutil(resultat.horodatage(), resultat.idEntree(), resultat.position(),
                                    resultat.idAppel(), new Resultat.Interrompu())
                            : echange)
                    .toList();
            return Optional.of(new JournalSession(id, lecture.repertoireLancement, echanges, lecture.issueDe,
                    lignesIgnorees, lecture.titreDonne, lecture.titreGenere));
        } catch (IOException e) {
            // RG-0012 : fichier verrouillé ou interdit, sauté sans faire échouer la lecture des autres.
            return Optional.empty();
        }
    }

    /** RG-0003 : le dernier appel d'outil qui n'a pas encore de résultat. */
    private static Optional<Echange.AppelOutil> appelSansResultat(List<Echange> echanges) {
        Set<String> avecResultat = new HashSet<>();
        for (Echange echange : echanges.reversed()) {
            if (echange instanceof Echange.ResultatOutil resultat) {
                avecResultat.add(resultat.idAppel());
            } else if (echange instanceof Echange.AppelOutil appel && !avecResultat.contains(appel.id())) {
                return Optional.of(appel);
            }
        }
        return Optional.empty();
    }

    /** Ce qu'a donné un appel d'outil, d'après l'entrée qui porte son résultat. */
    private static Resultat resultat(JsonNode entree) {
        JsonNode decision = entree.path("permissionDecision");
        if (decision.path("decision").asText().equals("reject")) {
            String message = texteDuResultat(entree);
            if (decision.path("reasonType").asText().equals("classifier")) {
                Matcher categorie = CATEGORIE_CLASSIFIEUR.matcher(message);
                return new Resultat.Refus(Resultat.Origine.CLASSIFIEUR, Optional.empty(), Optional.empty(),
                        categorie.find() ? Optional.of(categorie.group(1)) : Optional.empty());
            }
            if (decision.path("reasonType").asText().equals("safetyCheck")) {
                return refusSansRaison(Resultat.Origine.VERIFICATION_SECURITE);
            }
            // Sans commande entre crochets, le message entier (docs/tech/recadrages.md, « Lecture »).
            Matcher hook = MESSAGE_HOOK.matcher(message);
            String raison = hook.find() ? hook.group(2) : message;
            return new Resultat.Refus(Resultat.Origine.HOOK, nomDuHook(message),
                    raison.isBlank() ? Optional.empty() : Optional.of(raison), Optional.empty());
        }
        if (entree.path("toolDenialKind").asText().equals("user-rejected")) {
            return refusSansRaison(Resultat.Origine.UTILISATEUR);
        }
        if (enErreur(entree)) {
            String texte = texteDuResultat(entree);
            Matcher sortie = EXIT_CODE.matcher(texte);
            if (sortie.find() && Long.parseLong(sortie.group(1)) != 0) {
                Optional<String> premiereLigne = texte.substring(sortie.end()).lines().skip(1)
                        .filter(ligne -> !ligne.isBlank()).findFirst();
                return new Resultat.EchecCommande(Long.parseLong(sortie.group(1)), premiereLigne);
            }
            return new Resultat.Erreur(texteDuResultat(entree).replace("<tool_use_error>", "")
                    .replace("</tool_use_error>", ""));
        }
        return new Resultat.Reussi();
    }

    private static boolean enErreur(JsonNode entree) {
        for (JsonNode bloc : entree.path("message").path("content")) {
            if (bloc.path("type").asText().equals("tool_result") && bloc.path("is_error").asBoolean()) {
                return true;
            }
        }
        return false;
    }

    private static Resultat.Refus refusSansRaison(Resultat.Origine origine) {
        return new Resultat.Refus(origine, Optional.empty(), Optional.empty(), Optional.empty());
    }

    /** Le texte du bloc tool_result : une chaîne, ou les blocs de texte d'un tableau. */
    private static String texteDuResultat(JsonNode entree) {
        StringBuilder texte = new StringBuilder();
        for (JsonNode bloc : entree.path("message").path("content")) {
            if (bloc.path("type").asText().equals("tool_result")) {
                JsonNode contenu = bloc.path("content");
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
        }
        return texte.toString();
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
        String chemin = argument.group(1) != null ? argument.group(1) : argument.group(2);
        String fichier = chemin.substring(Math.max(chemin.lastIndexOf('/'), chemin.lastIndexOf('\\')) + 1);
        int point = fichier.lastIndexOf('.');
        return Optional.of(point > 0 ? fichier.substring(0, point) : fichier);
    }

    /** RG-0005 : la cible d'un appel d'outil ; vide si aucun paramètre connu ne la donne. */
    private static Optional<String> cible(JsonNode parametres) {
        return CIBLES.stream().map(parametres::path).filter(JsonNode::isTextual).map(JsonNode::asText).findFirst();
    }
}
