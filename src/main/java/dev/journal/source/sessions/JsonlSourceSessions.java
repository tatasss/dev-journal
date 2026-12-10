package dev.journal.source.sessions;

import com.fasterxml.jackson.databind.JsonNode;
import dev.journal.application.port.LectureSessions;
import dev.journal.application.port.SourceSessions;
import dev.journal.domaine.AppelModele;
import dev.journal.domaine.PromptHumain;
import dev.journal.domaine.Session;
import dev.journal.domaine.Tokens;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Sessions principales lues dans {@code ~/.claude/projects/<dossier>/<id>.jsonl}.
 * Toute la traduction du format (docs/session-format.md) reste ici et dans {@link LectureJsonl}.
 */
public final class JsonlSourceSessions implements SourceSessions {

    private final Path dossierSessions;

    public JsonlSourceSessions(Path dossierSessions) {
        this.dossierSessions = dossierSessions;
    }

    @Override
    public LectureSessions sessions() {
        LectureJsonl.Lus<Session> lues = LectureJsonl.lireDossier(dossierSessions, JsonlSourceSessions::lire);
        return new LectureSessions(lues.elements(), lues.illisibles());
    }

    /** RG-0005 : le modèle {@code <synthetic>} désigne un message d'erreur généré localement, pas un appel. */
    private static boolean estAppelModele(JsonNode entree) {
        return entree.path("type").asText().equals("assistant")
                && !entree.path("message").path("model").asText().equals("<synthetic>");
    }

    /** RG-0005 : les quatre totaux d'un {@code message.usage}. */
    private static Tokens tokens(JsonNode usage) {
        return new Tokens(usage.path("input_tokens").asLong(), usage.path("output_tokens").asLong(),
                usage.path("cache_read_input_tokens").asLong(), usage.path("cache_creation_input_tokens").asLong());
    }

    /** La session du fichier ; vide si le fichier ne peut pas être lu du tout (RG-0009). */
    private static Optional<Session> lire(Path fichier) {
        String id = LectureJsonl.idSession(fichier);
        var lecture = new Object() {
            Optional<Path> repertoireLancement = Optional.empty();
            final List<PromptHumain> prompts = new ArrayList<>();
            // RG-0005 : un appel par requestId, à son premier morceau.
            final Map<Object, AppelModele> appels = new LinkedHashMap<>();
            Optional<BigDecimal> dernierCout = Optional.empty();
            Optional<String> titreDonne = Optional.empty();
            Optional<String> titreGenere = Optional.empty();
            final Set<String> issueDe = new LinkedHashSet<>();
        };
        try {
            int lignesIgnorees = LectureJsonl.parcourir(fichier, lue -> {
                JsonNode entree = lue.json();
                Optional<Instant> horodatage = lue.horodatage();
                if (lecture.repertoireLancement.isEmpty()) {
                    lecture.repertoireLancement = lue.repertoire();
                }
                if (LectureJsonl.estPromptHumain(entree) && horodatage.isPresent()) {
                    lecture.prompts.add(new PromptHumain(horodatage.get(), LectureJsonl.idEntree(entree)));
                }
                JsonNode usage = entree.path("message").path("usage");
                if (estAppelModele(entree) && usage.isObject() && horodatage.isPresent()) {
                    JsonNode requestId = entree.path("requestId");
                    // Sans requestId, rien ne relie l'entrée à d'autres morceaux : c'est un appel à elle seule.
                    Object cle = requestId.isTextual() ? requestId.asText() : new Object();
                    // RG-0013 : la copie d'un appel garde son requestId et l'uuid de chaque morceau.
                    Optional<String> idAppel = LectureJsonl.identifiant(requestId).or(() -> LectureJsonl.idEntree(entree));
                    lecture.appels.putIfAbsent(cle, new AppelModele(horodatage.get(), tokens(usage), idAppel));
                }
                // RG-0006 : coût cumulé, sans horodatage ; le dernier du fichier l'emporte.
                JsonNode totalCostUSD = entree.path("totalCostUSD");
                if (entree.path("type").asText().equals("cost-state") && totalCostUSD.isNumber()) {
                    lecture.dernierCout = Optional.of(totalCostUSD.decimalValue());
                }
                // RG-0013 : sessions dont celle-ci est issue, sans horodatage.
                LectureJsonl.issueDe(entree, id, lecture.issueDe);
                // RG-0007 : titres répétés, sans horodatage ; le dernier du fichier l'emporte.
                Optional<String> donne = LectureJsonl.titre(entree, "custom-title", "customTitle");
                if (donne.isPresent()) {
                    lecture.titreDonne = donne;
                }
                Optional<String> genere = LectureJsonl.titre(entree, "ai-title", "aiTitle");
                if (genere.isPresent()) {
                    lecture.titreGenere = genere;
                }
            });
            return Optional.of(new Session(id, lecture.repertoireLancement, lecture.prompts,
                    List.copyOf(lecture.appels.values()), lecture.dernierCout, lecture.titreDonne, lecture.titreGenere,
                    lignesIgnorees, lecture.issueDe));
        } catch (IOException e) {
            // RG-0009 : fichier verrouillé ou interdit, sauté sans faire échouer la lecture des autres.
            return Optional.empty();
        }
    }
}
