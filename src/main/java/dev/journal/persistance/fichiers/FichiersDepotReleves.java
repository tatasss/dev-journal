package dev.journal.persistance.fichiers;

import dev.journal.application.recadrages.port.DepotReleves;
import dev.journal.application.recadrages.port.ReleveExistant;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * recadrages-RG-0011 : les relevés, dans le sous-dossier {@code _recadrages} du dossier des rapports, dont les noms
 * commençant par {@code _} sont réservés (rapportHebdo-RG-0010).
 */
public final class FichiersDepotReleves implements DepotReleves {

    private static final Pattern RELEVE = Pattern.compile("(\\d{4}-\\d{2}-\\d{2})-(\\d+)s\\.md");

    private final Path dossier;

    public FichiersDepotReleves(Path dossierRapports) {
        this(dossierRapports, "_recadrages");
    }

    /** D-0028 : le même rangement dans un autre sous-dossier réservé, {@code _conformite} pour les bilans. */
    public FichiersDepotReleves(Path dossierRapports, String sousDossier) {
        this.dossier = dossierRapports.resolve(sousDossier);
    }

    @Override
    public Path ecrire(LocalDate dateFin, int semaines, String contenu) {
        Path fichier = dossier.resolve(dateFin + "-" + semaines + "s.md");
        try {
            Files.createDirectories(dossier);
            EcritureAtomique.ecrire(fichier, contenu);
        } catch (IOException e) {
            throw new UncheckedIOException("Écriture du relevé impossible : " + fichier, e);
        }
        return fichier;
    }

    @Override
    public List<ReleveExistant> lister() {
        if (!Files.isDirectory(dossier)) {
            return List.of();
        }
        try (Stream<Path> fichiers = Files.list(dossier)) {
            return fichiers.map(fichier -> releve(fichier.getFileName().toString()))
                    .flatMap(Optional::stream)
                    .sorted(Comparator.comparing(ReleveExistant::dateFin).thenComparing(ReleveExistant::semaines))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture des relevés impossible : " + dossier, e);
        }
    }

    @Override
    public boolean supprimer(ReleveExistant releve) {
        Path fichier = dossier.resolve(releve.dateFin() + "-" + releve.semaines() + "s.md");
        try {
            Files.deleteIfExists(fichier);
            return true;
        } catch (FileSystemException e) {
            // Fichier ouvert ou verrouillé par un autre programme, laissé en place (comme rapportHebdo-TECH-06).
            return false;
        } catch (IOException e) {
            throw new UncheckedIOException("Suppression du relevé impossible : " + fichier, e);
        }
    }

    /** Seuls les fichiers AAAA-MM-JJ-<N>s.md formant une vraie date, avec N ≥ 1, sont des relevés. */
    private static Optional<ReleveExistant> releve(String nom) {
        Matcher nomDeReleve = RELEVE.matcher(nom);
        if (!nomDeReleve.matches()) {
            return Optional.empty();
        }
        try {
            int semaines = Integer.parseInt(nomDeReleve.group(2));
            return semaines >= 1
                    ? Optional.of(new ReleveExistant(LocalDate.parse(nomDeReleve.group(1)), semaines))
                    : Optional.empty();
        } catch (DateTimeParseException | NumberFormatException e) {
            return Optional.empty();
        }
    }
}
