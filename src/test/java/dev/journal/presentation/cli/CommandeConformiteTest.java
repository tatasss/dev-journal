package dev.journal.presentation.cli;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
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

    @Test
    @DisplayName("conformite-RG-0014 : l'écran affiche les bilans supprimés, puis le chemin du bilan en dernière ligne")
    void bilans_supprimes_puis_chemin() throws IOException {
        Path central = racine.resolve("central");
        Path dossier = Files.createDirectories(central.resolve("rapports").resolve("_conformite"));
        Files.writeString(dossier.resolve("2026-08-30-4s.md"), "ancien");
        Files.writeString(dossier.resolve("2026-08-23-4s.md"), "ancien");

        List<String> lignes = lancer(central, "conformite", "--semaine", "2026-12-13");

        assertThat(lignes).hasSize(2);
        assertThat(lignes.getFirst()).isEqualTo("2 bilans supprimés");
        assertThat(lignes.getLast()).endsWith("2026-12-13-4s.md");
    }

    @Test
    @DisplayName("conformite-RG-0014 : sans bilan supprimé, rien n'est affiché à ce sujet ; « 1 bilan supprimé » au singulier")
    void un_ou_aucun_bilan_supprime() throws IOException {
        Path central = racine.resolve("central");
        assertThat(lancer(central, "conformite", "--semaine", "2026-12-13")).hasSize(1);

        Files.writeString(central.resolve("rapports").resolve("_conformite").resolve("2026-08-30-4s.md"), "ancien");
        assertThat(lancer(central, "conformite", "--semaine", "2026-12-13").getFirst())
                .isEqualTo("1 bilan supprimé");
    }

    @Test
    @DisplayName("conformite-RG-0015 : le lancement programmé n'écrit rien dans _conformite")
    void programme_sans_bilan() {
        Path central = racine.resolve("central");

        lancer(central, "programme");

        assertThat(central.resolve("rapports").resolve("_conformite")).doesNotExist();
    }

    @Test
    @DisplayName("conformite-TECH-02 : un motif illisible en configuration ne fait échouer aucune commande : avertissement, bilan produit")
    void motif_illisible() throws IOException {
        Path central = Files.createDirectories(racine.resolve("central"));
        Files.writeString(central.resolve("config.properties"), "conformite.tests.motifs=mvnw(\n");

        List<String> lignes = lancer(central, "conformite", "--semaine", "2026-12-13");

        assertThat(lignes.getFirst()).contains("conformite.tests.motifs");
        assertThat(lignes.getLast()).endsWith("2026-12-13-4s.md");
    }

    @Test
    @DisplayName("conformite-RG-0014 : chaque réglage de la configuration atteint son contrôle : le mode d'emploi du bilan le donne (ajouté en revue technique, conformite-TECH-09)")
    void reglages_branches() throws IOException {
        Path central = Files.createDirectories(racine.resolve("central"));
        Files.write(central.resolve("config.properties"), List.of(
                "conformite.tests.motifs=\\\\bmake\\\\s+check\\\\b",
                "conformite.c1.types-exemptes=chore",
                "conformite.c1.extensions=.kt",
                "conformite.c1.motifs-test=Spec\\\\.kt$",
                "conformite.c3.types=feat, fix",
                "conformite.c3.types-refs=fix",
                "conformite.c4.branches=trunk",
                "conformite.c5.arguments=-u",
                "conformite.c6.formes=rm",
                "conformite.c6.programmes-exemptes=make"), StandardCharsets.UTF_8);

        List<String> bilan = Files.readAllLines(Path.of(lancer(central, "conformite", "--semaine", "2026-12-13")
                .getLast()), StandardCharsets.UTF_8);

        assertThat(bilan).anySatisfy(ligne -> assertThat(ligne).startsWith("- C1 ").contains("(hors `chore`)",
                "Tests : `Spec\\.kt$`.", "Code : `.kt`.", "Lancements de tests : `\\bmake\\s+check\\b`."));
        assertThat(bilan).anySatisfy(ligne -> assertThat(ligne).startsWith("- C2 ")
                .contains("Lancements de tests : `\\bmake\\s+check\\b`."));
        assertThat(bilan).anySatisfy(ligne -> assertThat(ligne).startsWith("- C3 ")
                .contains("type parmi `feat`, `fix` ; ligne `Refs:` exigée pour `fix`."));
        assertThat(bilan).anySatisfy(ligne -> assertThat(ligne).startsWith("- C4 ").contains("pas sur `trunk`."));
        assertThat(bilan).anySatisfy(ligne -> assertThat(ligne).startsWith("- C5 ").contains("sans `-u`."));
        assertThat(bilan).anySatisfy(ligne -> assertThat(ligne).startsWith("- C6 ")
                .contains("Formes : `rm`. Exemptés : `make`."));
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
