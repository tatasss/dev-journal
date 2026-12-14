package dev.journal.source.sessions;

import com.fasterxml.jackson.databind.JsonNode;
import dev.journal.domaine.conformite.DetailAppel;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Le détail de chaque appel d'outil d'un fichier de session, lu à côté de {@link LectureJournal}
 * (docs/tech/conformite.md, « Lecture »).
 */
final class LectureDetails {

    private static final Pattern NOTIFICATION =
            Pattern.compile("<tool-use-id>([^<]+)</tool-use-id>.*<status>([^<]+)</status>", Pattern.DOTALL);

    /** RG-0004 : marqueur d'un appel que l'outil a refusé avant de l'exécuter (docs/session-format.md). */
    private static final String ERREUR_OUTIL = "<tool_use_error>";

    private final Map<String, DetailAppel> details = new HashMap<>();

    void lire(LectureJsonl.Entree lue) {
        JsonNode entree = lue.json();
        switch (lue.type()) {
            case "assistant" -> lireAppels(entree);
            case "user" -> lireResultats(entree);
            case "queue-operation" -> lireNotification(entree.path("content").asText());
            default -> {
                // Les autres types ne portent pas de détail d'appel.
            }
        }
    }

    Map<String, DetailAppel> details() {
        return details;
    }

    /** Sur l'entrée du tool_use : la branche et le lancement en arrière-plan demandé. */
    private void lireAppels(JsonNode entree) {
        Optional<String> branche = Optional.ofNullable(entree.get("gitBranch")).map(JsonNode::asText);
        entree.path("message").path("content").forEach(bloc -> {
            if (bloc.path("type").asText().equals("tool_use")) {
                boolean enFond = bloc.path("input").path("run_in_background").asBoolean(false);
                modifier(bloc.path("id").asText(), detail -> {
                    DetailAppel avecBranche = detail.avecBranche(branche);
                    return enFond ? avecBranche.enArrierePlan() : avecBranche;
                });
            }
        });
    }

    /** Sur l'entrée du tool_result : l'arrêt avant exécution, puis le toolUseResult, s'il est un objet (RG-0016). */
    private void lireResultats(JsonNode entree) {
        JsonNode resultat = entree.path("toolUseResult");
        Optional<Path> cwd = Optional.of(entree.path("cwd")).filter(JsonNode::isTextual).map(JsonNode::asText)
                .map(Path::of);
        entree.path("message").path("content").forEach(bloc -> {
            if (bloc.path("type").asText().equals("tool_result")) {
                lireResultat(bloc, resultat, cwd);
            }
        });
    }

    private void lireResultat(JsonNode bloc, JsonNode resultat, Optional<Path> cwd) {
        String idAppel = bloc.path("tool_use_id").asText();
        if (bloc.path("content").toString().contains(ERREUR_OUTIL)) {
            modifier(idAppel, DetailAppel::arreteAvantExecution);
        }
        if (resultat.isObject()) {
            modifier(idAppel, detail -> {
                DetailAppel lu = resultat.has("hiddenRunFailure") ? detail.avecEchecCache() : detail;
                lu = resultat.has("backgroundTaskId") ? lu.enArrierePlan() : lu;
                return lu.avecFichiersModifies(fichiersModifies(resultat.path("bashEditDiff").path("files"), cwd));
            });
        }
    }

    /**
     * RG-0011 : les chemins de bashEditDiff.files[].filePath, un chemin relatif résolu sur le cwd de l'entrée
     * (docs/tech/conformite.md, « Lecture ») ; sans liste lisible, aucun (RG-0016).
     */
    private static List<Path> fichiersModifies(JsonNode fichiers, Optional<Path> cwd) {
        List<Path> chemins = new ArrayList<>();
        if (!fichiers.isArray()) {
            return chemins;
        }
        fichiers.forEach(fichier -> {
            if (fichier.path("filePath").isTextual()) {
                Path chemin = Path.of(fichier.path("filePath").asText());
                chemins.add(chemin.isAbsolute() ? chemin : cwd.map(dossier -> dossier.resolve(chemin)).orElse(chemin));
            }
        });
        return chemins;
    }

    /** Une notification de fin de tâche : son statut, pour l'appel de son tool-use-id (docs/session-format.md). */
    private void lireNotification(String contenu) {
        Matcher notification = NOTIFICATION.matcher(contenu);
        if (notification.find()) {
            modifier(notification.group(1), detail -> detail.avecFinDeTache(notification.group(2)));
        }
    }

    private void modifier(String idAppel, UnaryOperator<DetailAppel> modification) {
        details.put(idAppel, modification.apply(details.getOrDefault(idAppel, DetailAppel.AUCUN)));
    }
}
