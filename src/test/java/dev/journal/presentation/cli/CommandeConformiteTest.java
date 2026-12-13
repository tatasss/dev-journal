package dev.journal.presentation.cli;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Sans session : le bilan est produit vide, ce qui suffit à vérifier l'affichage. */
class CommandeConformiteTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    @TempDir
    Path racine;

    @Test
    @DisplayName("conformite-RG-0001 : --semaines illisible ne fait pas échouer la commande : avertissement, bilan de 4 semaines")
    void semaines_illisible() {
        List<String> lignes = lancer(racine.resolve("central"), "conformite", "--semaines", "quatre",
                "--semaine", "2026-12-10");

        assertThat(lignes.getFirst()).contains("quatre", "4 semaines");
        assertThat(lignes.getLast()).endsWith("2026-12-13-4s.md");
    }

    private List<String> lancer(Path dossierCentral, String... args) {
        ByteArrayOutputStream ecran = new ByteArrayOutputStream();
        Environnement environnement = new Environnement(
                Clock.fixed(LocalDateTime.of(2026, 12, 16, 15, 0).atZone(PARIS).toInstant(), PARIS),
                racine.resolve("sessions"), dossierCentral, new PrintStream(ecran, true, StandardCharsets.UTF_8));
        int code = DevJournal.executer(args, environnement);
        assertThat(code).isZero();
        return ecran.toString(StandardCharsets.UTF_8).lines().toList();
    }
}
