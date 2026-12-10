package dev.journal.persistance.fichiers;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * rapportHebdo-TECH-07 : écrit dans un fichier temporaire du même dossier, puis le met en place d'un coup. Une
 * écriture interrompue ne laisse jamais de fichier tronqué.
 */
final class EcritureAtomique {

    private EcritureAtomique() {
    }

    static void ecrire(Path fichier, String contenu) throws IOException {
        Path temporaire = Files.createTempFile(fichier.getParent(), fichier.getFileName().toString(), ".tmp");
        try {
            Files.writeString(temporaire, contenu, StandardCharsets.UTF_8);
            Files.move(temporaire, fichier, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporaire);
        }
    }
}
