package dev.journal.adaptateur.sortie.fichiers;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.application.EchecProduction;
import dev.journal.domaine.Projet;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FichierJournalEchecsTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final Instant DIMANCHE_13_A_11_01 = LocalDateTime.of(2026, 12, 13, 11, 1).atZone(PARIS).toInstant();
    private static final Projet DEV_JOURNAL = new Projet(Path.of("D:\\dev\\claude\\dev-journal"));

    @TempDir
    Path dossierCentral;

    @Test
    @DisplayName("RG-0012 (rapportHebdo-TECH-15) : une ligne par échec, au format validé")
    void ligne_au_format_valide() throws IOException {
        Path fichier = dossierCentral.resolve("journal.txt");

        new FichierJournalEchecs(fichier, PARIS).consigner(DIMANCHE_13_A_11_01,
                new EchecProduction(DEV_JOURNAL, LocalDate.of(2026, 12, 13), "disque plein"));

        assertThat(Files.readAllLines(fichier, StandardCharsets.UTF_8)).containsExactly(
                "2026-12-13 11:01 · D:\\dev\\claude\\dev-journal · semaine se terminant le 2026-12-13 · disque plein");
    }

    @Test
    @DisplayName("RG-0012 : un saut de ligne dans la cause devient une espace, pour garder une ligne par échec")
    void cause_sur_une_ligne() throws IOException {
        Path fichier = dossierCentral.resolve("journal.txt");

        new FichierJournalEchecs(fichier, PARIS).consigner(DIMANCHE_13_A_11_01,
                new EchecProduction(DEV_JOURNAL, LocalDate.of(2026, 12, 13), "disque\r\nplein"));

        assertThat(Files.readAllLines(fichier, StandardCharsets.UTF_8)).containsExactly(
                "2026-12-13 11:01 · D:\\dev\\claude\\dev-journal · semaine se terminant le 2026-12-13 · disque plein");
    }

    @Test
    @DisplayName("RG-0012 : le journal est créé, avec le dossier central, s'il n'existe pas encore")
    void journal_cree_avec_son_dossier() {
        Path fichier = dossierCentral.resolve("pas-encore-cree").resolve("journal.txt");

        new FichierJournalEchecs(fichier, PARIS).consigner(DIMANCHE_13_A_11_01,
                new EchecProduction(DEV_JOURNAL, LocalDate.of(2026, 12, 13), "disque plein"));

        assertThat(fichier).isRegularFile();
    }

    @Test
    @DisplayName("RG-0012 : un nouvel échec s'ajoute à la fin, les lignes précédentes sont gardées")
    void ajout_en_fin_de_journal() throws IOException {
        Path fichier = dossierCentral.resolve("journal.txt");
        Files.writeString(fichier, "ligne d'un lancement précédent" + System.lineSeparator(), StandardCharsets.UTF_8);

        new FichierJournalEchecs(fichier, PARIS).consigner(DIMANCHE_13_A_11_01,
                new EchecProduction(DEV_JOURNAL, LocalDate.of(2026, 12, 13), "disque plein"));

        assertThat(Files.readAllLines(fichier, StandardCharsets.UTF_8)).containsExactly(
                "ligne d'un lancement précédent",
                "2026-12-13 11:01 · D:\\dev\\claude\\dev-journal · semaine se terminant le 2026-12-13 · disque plein");
    }
}
