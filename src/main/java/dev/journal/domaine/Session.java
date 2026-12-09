package dev.journal.domaine;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Session principale Claude Code. Le répertoire de lancement peut manquer si le format change.
 * Les prompts humains sont dans l'ordre du fichier.
 */
public record Session(String id, Optional<Path> repertoireLancement, List<PromptHumain> prompts) {

    public Session {
        prompts = List.copyOf(prompts);
    }

    /** Session dont les prompts ne sont pas connus ou pas utiles. */
    public Session(String id, Optional<Path> repertoireLancement) {
        this(id, repertoireLancement, List.of());
    }

    /** RG-0003 : la session fait partie de la semaine si un de ses prompts humains y est horodaté. */
    public boolean faitPartieDe(Semaine semaine) {
        return prompts.stream().anyMatch(prompt -> semaine.contient(prompt.horodatage()));
    }
}
