package dev.journal.domaine;

import java.nio.file.Path;
import java.util.Optional;

/** Session principale Claude Code. Le répertoire de lancement peut manquer si le format change. */
public record Session(String id, Optional<Path> repertoireLancement) {
}
