package dev.journal.adaptateur.sortie.sessions;

import dev.journal.application.port.SourceSessions;
import dev.journal.domaine.Session;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Sessions principales lues dans {@code ~/.claude/projects/<dossier>/<id>.jsonl}.
 * Toute la traduction du format (docs/session-format.md) reste ici.
 */
public final class JsonlSourceSessions implements SourceSessions {

    private static final String EXTENSION = ".jsonl";

    private final Path dossierSessions;

    public JsonlSourceSessions(Path dossierSessions) {
        this.dossierSessions = dossierSessions;
    }

    @Override
    public List<Session> sessions() {
        try (Stream<Path> fichiers = Files.find(dossierSessions, 2,
                (chemin, attributs) -> attributs.isRegularFile() && chemin.getFileName().toString().endsWith(EXTENSION))) {
            return fichiers.map(JsonlSourceSessions::lire).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture des sessions impossible : " + dossierSessions, e);
        }
    }

    private static Session lire(Path fichier) {
        String nom = fichier.getFileName().toString();
        return new Session(nom.substring(0, nom.length() - EXTENSION.length()), Optional.empty());
    }
}
