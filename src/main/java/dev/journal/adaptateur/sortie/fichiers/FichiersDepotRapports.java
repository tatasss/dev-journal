package dev.journal.adaptateur.sortie.fichiers;

import dev.journal.application.port.DepotRapports;
import dev.journal.domaine.Projet;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/** Rapports rangés dans le dossier central, un sous-dossier par projet (RG-0010). */
public final class FichiersDepotRapports implements DepotRapports {

    private final Path dossierCentral;

    public FichiersDepotRapports(Path dossierCentral) {
        this.dossierCentral = dossierCentral;
    }

    @Override
    public Path ecrire(Projet projet, LocalDate dateFin, String contenu) {
        Path dossierProjet = dossierCentral.resolve(projet.chemin().getFileName().toString());
        Path fichier = dossierProjet.resolve(dateFin + ".md");
        try {
            Files.createDirectories(dossierProjet);
            Files.writeString(fichier, contenu, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Écriture du rapport impossible : " + fichier, e);
        }
        return fichier;
    }
}
