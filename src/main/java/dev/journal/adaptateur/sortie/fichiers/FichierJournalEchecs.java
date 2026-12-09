package dev.journal.adaptateur.sortie.fichiers;

import dev.journal.application.EchecProduction;
import dev.journal.application.port.JournalEchecs;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Journal des échecs du lancement programmé, dans {@code <dossier central>/journal.txt} (RG-0012, D-0018). */
public final class FichierJournalEchecs implements JournalEchecs {

    private static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Path fichier;
    private final ZoneId zone;

    public FichierJournalEchecs(Path fichier, ZoneId zone) {
        this.fichier = fichier;
        this.zone = zone;
    }

    @Override
    public void consigner(Instant instant, EchecProduction echec) {
        // Format validé (docs/tech/rapportHebdo.md) : « <date et heure> · <projet> · semaine se terminant le <date> · <cause> ».
        String ligne = HORODATAGE.format(instant.atZone(zone)) + " · " + echec.projet().chemin()
                + " · semaine se terminant le " + echec.dateFin() + " · " + echec.cause().replaceAll("\\R", " ")
                + System.lineSeparator();
        try {
            Files.createDirectories(fichier.getParent());
            Files.writeString(fichier, ligne, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException("Écriture du journal impossible : " + fichier, e);
        }
    }
}
