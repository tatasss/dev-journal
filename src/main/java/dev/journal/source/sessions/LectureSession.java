package dev.journal.source.sessions;

import com.fasterxml.jackson.databind.JsonNode;
import dev.journal.domaine.AppelModele;
import dev.journal.domaine.PromptHumain;
import dev.journal.domaine.Session;
import dev.journal.domaine.Tokens;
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

/** La lecture d'un fichier de session, entrée par entrée, jusqu'à la {@link Session} (format : docs/session-format.md). */
final class LectureSession {

    private final String id;
    private Optional<Path> repertoireLancement = Optional.empty();
    private final List<PromptHumain> prompts = new ArrayList<>();
    /** RG-0005 : un appel par requestId, à son premier morceau. */
    private final Map<Object, AppelModele> appels = new LinkedHashMap<>();
    private Optional<BigDecimal> dernierCout = Optional.empty();
    private Optional<String> titreDonne = Optional.empty();
    private Optional<String> titreGenere = Optional.empty();
    private final Set<String> issueDe = new LinkedHashSet<>();

    LectureSession(String id) {
        this.id = id;
    }

    void lire(LectureJsonl.Entree lue) {
        JsonNode entree = lue.json();
        if (repertoireLancement.isEmpty()) {
            repertoireLancement = lue.repertoire();
        }
        lue.horodatage().ifPresent(horodatage -> lireHorodatee(entree, horodatage));
        lireSansHorodatage(entree);
    }

    Session session(int lignesIgnorees) {
        return new Session(id, repertoireLancement, prompts, List.copyOf(appels.values()), dernierCout, titreDonne,
                titreGenere, lignesIgnorees, issueDe);
    }

    /** Les prompts humains et les appels au modèle, qui n'existent qu'horodatés. */
    private void lireHorodatee(JsonNode entree, Instant horodatage) {
        if (LectureJsonl.estPromptHumain(entree)) {
            prompts.add(new PromptHumain(horodatage, LectureJsonl.idEntree(entree)));
        }
        JsonNode usage = entree.path("message").path("usage");
        if (estAppelModele(entree) && usage.isObject()) {
            lireAppel(entree, horodatage, usage);
        }
    }

    private void lireAppel(JsonNode entree, Instant horodatage, JsonNode usage) {
        JsonNode requestId = entree.path("requestId");
        // Sans requestId, rien ne relie l'entrée à d'autres morceaux : c'est un appel à elle seule.
        Object cle = requestId.isTextual() ? requestId.asText() : new Object();
        // RG-0013 : la copie d'un appel garde son requestId et l'uuid de chaque morceau.
        Optional<String> idAppel = LectureJsonl.identifiant(requestId).or(() -> LectureJsonl.idEntree(entree));
        appels.putIfAbsent(cle, new AppelModele(horodatage, tokens(usage), idAppel));
    }

    /** Coût, origines et titres : sans horodatage ; pour le coût et les titres, le dernier du fichier l'emporte. */
    private void lireSansHorodatage(JsonNode entree) {
        // RG-0006 : coût cumulé.
        JsonNode totalCostUSD = entree.path("totalCostUSD");
        if (entree.path("type").asText().equals("cost-state") && totalCostUSD.isNumber()) {
            dernierCout = Optional.of(totalCostUSD.decimalValue());
        }
        // RG-0013 : sessions dont celle-ci est issue.
        LectureJsonl.issueDe(entree, id, issueDe);
        // RG-0007 : titres répétés.
        titreDonne = LectureJsonl.titre(entree, "custom-title", "customTitle").or(() -> titreDonne);
        titreGenere = LectureJsonl.titre(entree, "ai-title", "aiTitle").or(() -> titreGenere);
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
}
