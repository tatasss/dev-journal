package dev.journal.adaptateur.sortie.fichiers;

import dev.journal.application.port.DepotRapports;
import dev.journal.domaine.Projet;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/** Rapports rangés dans le dossier central, un sous-dossier par projet (RG-0010). */
public final class FichiersDepotRapports implements DepotRapports {

    private final Path dossierCentral;
    /** Chemin du projet → nom de son sous-dossier. */
    private final Map<String, String> noms = new HashMap<>();

    public FichiersDepotRapports(Path dossierCentral) {
        this.dossierCentral = dossierCentral;
    }

    @Override
    public Path ecrire(Projet projet, LocalDate dateFin, String contenu) {
        Path dossierProjet = dossierCentral.resolve(nom(projet));
        Path fichier = dossierProjet.resolve(dateFin + ".md");
        try {
            Files.createDirectories(dossierProjet);
            Files.writeString(fichier, contenu, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Écriture du rapport impossible : " + fichier, e);
        }
        return fichier;
    }

    /** RG-0010 : le nom du répertoire, préfixé par son parent s'il est déjà attribué à un autre projet. */
    private String nom(Projet projet) {
        String cle = projet.chemin().toString();
        String existant = noms.get(cle);
        if (existant != null) {
            return existant;
        }
        Path chemin = projet.chemin();
        String nom = chemin.getFileName().toString();
        if (noms.containsValue(nom)) {
            nom = chemin.getParent().getFileName() + "-" + nom;
        }
        noms.put(cle, nom);
        return nom;
    }
}
