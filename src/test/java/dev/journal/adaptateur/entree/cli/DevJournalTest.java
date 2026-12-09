package dev.journal.adaptateur.entree.cli;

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
import java.time.LocalDate;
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

    @Test
    @DisplayName("RG-0012 : programme affiche, pour chaque rapport produit, les anciens supprimés puis le chemin ; rien sinon")
    void programme_affiche_les_rapports_produits() throws IOException {
        Path projet = Files.createDirectories(racine.resolve("dev-journal"));
        Path dossierCentral = Files.createDirectories(racine.resolve("central"));
        Path dossierRapports = Files.createDirectories(dossierCentral.resolve("rapports").resolve("dev-journal"));
        Files.writeString(dossierRapports.resolve("2026-07-26.md"), "ancien", StandardCharsets.UTF_8);
        Path dossierSessions = racine.resolve("sessions");
        Path fichierSession = Files.createDirectories(dossierSessions.resolve("projet"))
                .resolve("3f2b8c1e-0000-4000-8000-000000000001.jsonl");
        Files.writeString(fichierSession, promptHumain(projet, "2026-12-10T09:00:00.000Z") + "\n",
                StandardCharsets.UTF_8);

        List<String> premier = programme(dossierSessions, dossierCentral);
        List<String> second = programme(dossierSessions, dossierCentral);

        assertThat(premier).hasSize(2);
        assertThat(premier.getFirst()).isEqualTo("1 ancien rapport supprimé");
        assertThat(Path.of(premier.getLast())).isEqualTo(dossierRapports.resolve("2026-12-13.md").toAbsolutePath());
        assertThat(second).isEmpty();
    }

    @Test
    @DisplayName("RG-0012 (rapportHebdo-TECH-15) : programme affiche le rapport qui n'a pas pu être produit, et rend 0")
    void programme_affiche_l_echec() throws IOException {
        Path projet = Files.createDirectories(racine.resolve("dev-journal"));
        Path dossierCentral = Files.createDirectories(racine.resolve("central"));
        // Un fichier occupe la place du sous-dossier du projet : l'écriture du rapport échoue.
        Files.createDirectories(dossierCentral.resolve("rapports"));
        Files.writeString(dossierCentral.resolve("rapports").resolve("dev-journal"), "occupé", StandardCharsets.UTF_8);
        Path dossierSessions = racine.resolve("sessions");
        Path fichierSession = Files.createDirectories(dossierSessions.resolve("projet"))
                .resolve("3f2b8c1e-0000-4000-8000-000000000001.jsonl");
        Files.writeString(fichierSession, promptHumain(projet, "2026-12-10T09:00:00.000Z") + "\n",
                StandardCharsets.UTF_8);

        List<String> lignes = programme(dossierSessions, dossierCentral);

        assertThat(lignes).singleElement().asString()
                .startsWith("Échec du rapport de " + projet + ", semaine se terminant le 2026-12-13 : ");
    }

    @Test
    @DisplayName("RG-0002 (rapportHebdo-TECH-01) : un projet hors dépôt désigné par un chemin relatif retrouve ses sessions")
    void projet_designe_par_un_chemin_relatif() throws IOException {
        // Hypothèse : le parent du dossier du build n'est pas dans un dépôt git (sinon git rend déjà un chemin absolu).
        Path parent = Path.of("..").toAbsolutePath().normalize();
        Path dossierSessions = racine.resolve("sessions");
        Path fichierSession = Files.createDirectories(dossierSessions.resolve("projet"))
                .resolve("3f2b8c1e-0000-4000-8000-000000000001.jsonl");
        Files.writeString(fichierSession, promptHumain(parent, "2026-12-03T09:00:00.000Z") + "\n",
                StandardCharsets.UTF_8);
        ByteArrayOutputStream ecran = new ByteArrayOutputStream();
        Environnement environnement = new Environnement(
                Clock.fixed(LocalDateTime.of(2026, 12, 9, 15, 0).atZone(PARIS).toInstant(), PARIS),
                dossierSessions,
                Files.createDirectories(racine.resolve("central")),
                new PrintStream(ecran, true, StandardCharsets.UTF_8));

        assertThat(DevJournal.executer(new String[] {"rapport", "--projet", ".."}, environnement)).isZero();

        Path rapport = Path.of(ecran.toString(StandardCharsets.UTF_8).strip().lines().toList().getLast());
        assertThat(Files.readAllLines(rapport, StandardCharsets.UTF_8)).contains("## Sessions (1)");
    }

    @Test
    @DisplayName("rapportHebdo-TECH-11 : l'aide est écrite dans l'encodage de l'écran, comme les autres messages")
    void aide_dans_l_encodage_de_l_ecran() {
        ByteArrayOutputStream ecran = new ByteArrayOutputStream();
        Environnement environnement = new Environnement(
                Clock.fixed(LocalDateTime.of(2026, 12, 9, 15, 0).atZone(PARIS).toInstant(), PARIS),
                racine.resolve("sessions"),
                racine.resolve("central"),
                new PrintStream(ecran, true, StandardCharsets.ISO_8859_1));

        DevJournal.executer(new String[] {"rapport", "--help"}, environnement);

        assertThat(ecran.toString(StandardCharsets.ISO_8859_1)).contains("Répertoire du projet.");
    }

    /** Lignes affichées par {@code programme} le dimanche 13 décembre 2026 à 11:01. */
    private List<String> programme(Path dossierSessions, Path dossierCentral) {
        ByteArrayOutputStream ecran = new ByteArrayOutputStream();
        Environnement environnement = new Environnement(
                Clock.fixed(LocalDateTime.of(2026, 12, 13, 11, 1).atZone(PARIS).toInstant(), PARIS),
                dossierSessions,
                dossierCentral,
                new PrintStream(ecran, true, StandardCharsets.UTF_8));

        assertThat(DevJournal.executer(new String[] {"programme"}, environnement)).isZero();

        return ecran.toString(StandardCharsets.UTF_8).lines().toList();
    }

    /** Prompt humain synthétique minimal, lancé depuis {@code repertoire}. */
    private static String promptHumain(Path repertoire, String horodatage) {
        ObjectNode entree = new ObjectMapper().createObjectNode()
                .put("type", "user").put("cwd", repertoire.toString()).put("timestamp", horodatage);
        entree.putObject("origin").put("kind", "human");
        entree.putObject("message").put("role", "user").put("content", "message synthétique");
        return entree.toString();
    }

    @Test
    @DisplayName("RG-0011 : l'écran indique, avant le chemin, l'ancien rapport qui n'a pas pu être supprimé")
    void ancien_rapport_non_supprime_affiche() throws IOException {
        assertThat(lignesAvecRapportsOuverts(1))
                .containsSubsequence("1 ancien rapport n'a pas pu être supprimé", "2026-12-06.md");
    }

    @Test
    @DisplayName("RG-0011 : plusieurs anciens rapports non supprimés sont signalés au pluriel")
    void anciens_rapports_non_supprimes_affiches() throws IOException {
        assertThat(lignesAvecRapportsOuverts(2))
                .containsSubsequence("2 anciens rapports n'ont pas pu être supprimés", "2026-12-06.md");
    }

    @Test
    @DisplayName("RG-0011 : rien n'est signalé quand toutes les suppressions ont eu lieu")
    void aucune_suppression_empechee() throws IOException {
        assertThat(lignesAvecRapportsOuverts(0)).noneMatch(ligne -> ligne.contains("pas pu être supprimé"));
        assertThat(lignesAffichees("2026-07-26")).noneMatch(ligne -> ligne.contains("pas pu être supprimé"));
    }

    /**
     * Lignes affichées par la production du rapport du 6 décembre 2026, avec {@code ouverts} anciens rapports
     * tenus ouverts par un autre programme, qui en interdit la suppression.
     */
    private List<String> lignesAvecRapportsOuverts(int ouverts) throws IOException {
        Path dossierCentral = Files.createTempDirectory(racine, "central");
        Path dossierRapports = Files.createDirectories(dossierCentral.resolve("rapports").resolve("dev-journal"));
        List<java.io.FileInputStream> tenus = new java.util.ArrayList<>();
        try {
            for (int i = 0; i < ouverts; i++) {
                Path ancien = dossierRapports.resolve(LocalDate.of(2026, 7, 26).plusWeeks(i) + ".md");
                Files.writeString(ancien, "ancien", StandardCharsets.UTF_8);
                // FileInputStream ouvre sans partage de suppression sous Windows, comme un éditeur.
                tenus.add(new java.io.FileInputStream(ancien.toFile()));
            }
            return lignesProduites(dossierCentral);
        } finally {
            for (java.io.FileInputStream tenu : tenus) {
                tenu.close();
            }
        }
    }

    /** Lignes affichées par la production du rapport du 6 décembre 2026 dans ce dossier central. */
    private List<String> lignesProduites(Path dossierCentral) throws IOException {
        Path projet = Files.createDirectories(racine.resolve("dev-journal"));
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

    /** Lignes affichées par la production du rapport du 6 décembre 2026, avec ces rapports déjà présents. */
    private List<String> lignesAffichees(String... rapportsPresents) throws IOException {
        Path dossierCentral = Files.createTempDirectory(racine, "central");
        Path dossierRapports = Files.createDirectories(dossierCentral.resolve("rapports").resolve("dev-journal"));
        for (String date : rapportsPresents) {
            Files.writeString(dossierRapports.resolve(date + ".md"), "ancien", StandardCharsets.UTF_8);
        }
        return lignesProduites(dossierCentral);
    }
}
