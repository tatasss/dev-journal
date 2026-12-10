package dev.journal.presentation.cli;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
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

/** Sans session : le relevé est produit vide, ce qui suffit à vérifier l'affichage. */
class CommandeRecadragesTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    @TempDir
    Path racine;

    @Test
    @DisplayName("recadrages-RG-0011 : l'écran affiche les avertissements, puis les relevés supprimés, puis le chemin en dernière ligne")
    void avertissements_suppressions_puis_chemin() throws IOException {
        Path dossierCentral = Files.createDirectories(racine.resolve("central"));
        Files.write(dossierCentral.resolve("config.properties"), List.of("semaine.reset.heure=11h"),
                StandardCharsets.UTF_8);
        Path dossierReleves = Files.createDirectories(dossierCentral.resolve("rapports").resolve("_recadrages"));
        Files.writeString(dossierReleves.resolve("2026-08-30-4s.md"), "ancien");
        Files.writeString(dossierReleves.resolve("2026-08-23-8s.md"), "ancien");

        List<String> lignes = lancer(dossierCentral, "recadrages");

        assertThat(lignes).hasSize(3);
        assertThat(lignes.getFirst()).contains("semaine.reset.heure", "11h");
        assertThat(lignes.get(1)).isEqualTo("2 anciens relevés supprimés");
        assertThat(Path.of(lignes.getLast()))
                .isEqualTo(dossierReleves.resolve("2026-12-13-4s.md").toAbsolutePath()).exists();
    }

    @Test
    @DisplayName("recadrages-RG-0011 : sans relevé supprimé, rien n'est affiché à ce sujet")
    void sans_suppression() {
        List<String> lignes = lancer(racine.resolve("central"), "recadrages");

        assertThat(lignes).hasSize(1);
        assertThat(lignes.getFirst()).endsWith("2026-12-13-4s.md");
    }

    @Test
    @DisplayName("recadrages-RG-0001 : --semaines illisible ne fait pas échouer la commande : avertissement, relevé de 4 semaines")
    void semaines_illisible() {
        List<String> lignes = lancer(racine.resolve("central"), "recadrages", "--semaines", "quatre",
                "--semaine", "2026-12-10");

        assertThat(lignes.getFirst()).contains("quatre", "4 semaines");
        assertThat(lignes.getLast()).endsWith("2026-12-13-4s.md");
    }

    @Test
    @DisplayName("recadrages-RG-0013 : le lancement programmé ne produit aucun relevé")
    void programme_sans_releve() {
        Path dossierCentral = racine.resolve("central");

        lancer(dossierCentral, "programme");

        assertThat(dossierCentral.resolve("rapports").resolve("_recadrages")).doesNotExist();
    }

    @Test
    @DisplayName("recadrages-RG-0009 : le registre des noms de rapportHebdo n'est ni lu ni écrit")
    void registre_des_noms_intact() throws IOException {
        Path projet = Files.createDirectories(racine.resolve("depots").resolve("dev-journal"));
        Path dossierSessions = Files.createDirectories(racine.resolve("sessions").resolve("projet-synthetique"));
        Files.writeString(dossierSessions.resolve("S1.jsonl"), promptHumain(projet, "2026-12-10T09:00:00Z") + "\n");
        Path rapports = Files.createDirectories(racine.resolve("central").resolve("rapports"));
        Path registre = rapports.resolve("projets.properties");
        Files.writeString(registre, "# registre synthétique\nautre=dev-journal-2\n");

        lancer(racine.resolve("central"), "recadrages");

        assertThat(registre).hasContent("# registre synthétique\nautre=dev-journal-2\n");
        try (var dossiers = Files.list(rapports)) {
            assertThat(dossiers.map(chemin -> chemin.getFileName().toString()))
                    .containsExactlyInAnyOrder("projets.properties", "_recadrages");
        }
    }

    /** Prompt humain synthétique minimal, lancé depuis {@code repertoire}. */
    private static String promptHumain(Path repertoire, String horodatage) {
        ObjectNode entree = new ObjectMapper().createObjectNode()
                .put("type", "user").put("cwd", repertoire.toString()).put("timestamp", horodatage);
        entree.putObject("origin").put("kind", "human");
        entree.putObject("message").put("role", "user").put("content", "message synthétique");
        return entree.toString();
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
