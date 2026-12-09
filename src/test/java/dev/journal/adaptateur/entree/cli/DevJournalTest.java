package dev.journal.adaptateur.entree.cli;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DevJournalTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    @TempDir
    Path racine;

    @Test
    @DisplayName("RG-0001 (Q8) : la commande rapport affiche l'avertissement d'un paramètre illisible et produit quand même le rapport")
    void avertissement_affiche_et_rapport_produit() throws IOException {
        Path dossierCentral = Files.createDirectories(racine.resolve("central"));
        Files.write(dossierCentral.resolve("config.properties"), List.of("semaine.reset.heure=11h"), StandardCharsets.UTF_8);
        ByteArrayOutputStream ecran = new ByteArrayOutputStream();
        Environnement environnement = new Environnement(
                Clock.fixed(LocalDateTime.of(2026, 12, 9, 15, 0).atZone(PARIS).toInstant(), PARIS),
                racine.resolve("sessions"),
                dossierCentral,
                new PrintStream(ecran, true, StandardCharsets.UTF_8));

        int code = DevJournal.executer(
                new String[] {"rapport", "--projet", racine.resolve("dev-journal").toString()}, environnement);

        String affiche = ecran.toString(StandardCharsets.UTF_8);
        assertThat(code).isZero();
        assertThat(affiche).contains("semaine.reset.heure", "11h");
        assertThat(Path.of(affiche.strip().lines().toList().getLast())).exists();
    }

    @Test
    @DisplayName("RG-0011 : l'écran indique les anciens rapports supprimés, au singulier ou au pluriel, avant le chemin")
    void anciens_rapports_supprimes_affiches() throws IOException {
        assertThat(lignesAffichees("2026-07-26", "2026-08-02"))
                .containsSubsequence("2 anciens rapports supprimés", "2026-12-06.md");
        assertThat(lignesAffichees("2026-07-26")).containsSubsequence("1 ancien rapport supprimé", "2026-12-06.md");
        assertThat(lignesAffichees("2026-10-04")).noneMatch(ligne -> ligne.contains("supprimé"));
    }

    /** Lignes affichées par la production du rapport du 6 décembre 2026, avec ces rapports déjà présents. */
    private List<String> lignesAffichees(String... rapportsPresents) throws IOException {
        Path dossierCentral = Files.createTempDirectory(racine, "central");
        Path projet = Files.createDirectories(racine.resolve("dev-journal"));
        Path dossierRapports = Files.createDirectories(dossierCentral.resolve("rapports").resolve("dev-journal"));
        for (String date : rapportsPresents) {
            Files.writeString(dossierRapports.resolve(date + ".md"), "ancien", StandardCharsets.UTF_8);
        }
        ByteArrayOutputStream ecran = new ByteArrayOutputStream();
        Environnement environnement = new Environnement(
                Clock.fixed(LocalDateTime.of(2026, 12, 9, 15, 0).atZone(PARIS).toInstant(), PARIS),
                racine.resolve("sessions"),
                dossierCentral,
                new PrintStream(ecran, true, StandardCharsets.UTF_8));

        DevJournal.executer(new String[] {"rapport", "--projet", projet.toString(), "--semaine", "2026-12-06"},
                environnement);

        return ecran.toString(StandardCharsets.UTF_8).lines()
                .map(ligne -> ligne.endsWith("2026-12-06.md") ? "2026-12-06.md" : ligne)
                .toList();
    }
}
