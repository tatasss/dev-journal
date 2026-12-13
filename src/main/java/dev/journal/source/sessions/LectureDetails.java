package dev.journal.source.sessions;

import com.fasterxml.jackson.databind.JsonNode;
import dev.journal.domaine.conformite.DetailAppel;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Le détail de chaque appel d'outil d'un fichier de session, lu à côté de {@link LectureJournal}
 * (docs/tech/conformite.md, « Lecture »).
 */
final class LectureDetails {

    private final Map<String, DetailAppel> details = new HashMap<>();

    void lire(LectureJsonl.Entree lue) {
        if (lue.type().equals("assistant")) {
            Optional<String> branche = Optional.ofNullable(lue.json().get("gitBranch")).map(JsonNode::asText);
            lue.json().path("message").path("content").forEach(bloc -> {
                if (bloc.path("type").asText().equals("tool_use")) {
                    details.put(bloc.path("id").asText(), new DetailAppel(branche));
                }
            });
        }
    }

    Map<String, DetailAppel> details() {
        return details;
    }
}
