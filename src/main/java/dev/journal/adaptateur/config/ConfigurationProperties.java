package dev.journal.adaptateur.config;

import dev.journal.domaine.ReglageReset;
import java.nio.file.Path;

/** Paramètres lus dans {@code config.properties} du dossier central (D-0005). */
public final class ConfigurationProperties {

    private final Path fichier;

    public ConfigurationProperties(Path fichier) {
        this.fichier = fichier;
    }

    public ReglageReset reglageReset() {
        return ReglageReset.PAR_DEFAUT;
    }
}
