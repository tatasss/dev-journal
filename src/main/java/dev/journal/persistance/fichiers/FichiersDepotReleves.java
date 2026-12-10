package dev.journal.persistance.fichiers;

import dev.journal.application.recadrages.port.DepotReleves;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * recadrages-RG-0011 : les relevés, dans le sous-dossier {@code _recadrages} du dossier des rapports, dont les noms
 * commençant par {@code _} sont réservés (rapportHebdo-RG-0010).
 */
public final class FichiersDepotReleves implements DepotReleves {

    private final Path dossier;

    public FichiersDepotReleves(Path dossierRapports) {
        this.dossier = dossierRapports.resolve("_recadrages");
    }

    @Override
    public Path ecrire(LocalDate dateFin, int semaines, String contenu) {
        Path fichier = dossier.resolve(dateFin + "-" + semaines + "s.md");
        try {
            Files.createDirectories(dossier);
            Files.writeString(fichier, contenu, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Écriture du relevé impossible : " + fichier, e);
        }
        return fichier;
    }
}
