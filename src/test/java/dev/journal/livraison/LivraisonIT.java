package dev.journal.livraison;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** D-0007, D-0011 : le jar livré et son script, lancés pour de vrai après le {@code package}. */
class LivraisonIT {

    private static final Path CIBLE = Path.of("target").toAbsolutePath();
    private static final Path LANCEUR = CIBLE.resolve("dev-journal.cmd");

    @Test
    @DisplayName("RG-0012 (D-0007, D-0017) : le script livré à côté du jar lance l'application, et planification le désigne")
    void script_livre_a_cote_du_jar() throws IOException, InterruptedException {
        assertThat(CIBLE.resolve("dev-journal.jar")).isRegularFile();
        assertThat(LANCEUR).isRegularFile();

        Resultat aide = lancer(List.of("cmd", "/c", LANCEUR.toString(), "--help"));
        Resultat planification = lancer(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-jar", CIBLE.resolve("dev-journal.jar").toString(), "planification"));

        assertThat(aide.code()).as(aide.sortie()).isZero();
        assertThat(aide.sortie()).contains("rapport", "programme", "planification");
        assertThat(planification.code()).as(planification.sortie()).isZero();
        assertThat(planification.sortie()).contains("-Execute '" + LANCEUR + "' -Argument 'programme'");
    }

    private static Resultat lancer(List<String> commande) throws IOException, InterruptedException {
        Process processus = new ProcessBuilder(commande).redirectErrorStream(true).start();
        String sortie = new String(processus.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new Resultat(processus.waitFor(), sortie);
    }

    private record Resultat(int code, String sortie) {
    }
}
