package dev.journal.bout_a_bout;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.journal.adaptateur.entree.cli.DevJournal;
import dev.journal.adaptateur.entree.cli.Environnement;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.ParameterType;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Étapes des scénarios rapportHebdo. Prépare, lance la vraie CLI, vérifie (D-0011).
 * Les chemins Windows des scénarios sont transposés sous un dossier temporaire.
 */
public class EtapesRapportHebdo {

    private static final DateTimeFormatter MOMENT =
            DateTimeFormatter.ofPattern("EEEE d MMMM uuuu 'à' HH:mm[:ss]", Locale.FRENCH);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.FRENCH);
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("EEEE d MMMM uuuu", Locale.FRENCH);
    /** Heure de la machine quand un scénario ne la précise pas : sans effet sur ces scénarios-là. */
    private static final LocalDateTime MAINTENANT_PAR_DEFAUT = LocalDateTime.of(2026, 12, 31, 12, 0);

    private static final ObjectMapper JSON = new ObjectMapper();

    private final Map<String, Path> fichiersSessions = new HashMap<>();
    private Path racine;
    private ZoneId zone;
    private Clock horloge;
    private String ecran = "";

    @Before
    public void preparer() throws IOException {
        racine = Files.createTempDirectory("dev-journal-scenario");
    }

    @After
    public void nettoyer() throws IOException {
        try (Stream<Path> chemins = Files.walk(racine)) {
            for (Path chemin : chemins.sorted(Comparator.reverseOrder()).toList()) {
                chemin.toFile().setWritable(true); // les objets git sont en lecture seule sous Windows
                Files.delete(chemin);
            }
        }
    }

    @ParameterType("(?:lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche) \\d{1,2} \\S+ \\d{4} à \\d{2}:\\d{2}(?::\\d{2})?")
    public LocalDateTime moment(String texte) {
        return LocalDateTime.parse(texte, MOMENT);
    }

    @ParameterType("\\d{1,2} \\S+ \\d{4}")
    public LocalDate date(String texte) {
        return LocalDate.parse(texte, DATE);
    }

    @Étantdonné("l'heure locale de la machine est celle de Paris")
    public void heure_locale_de_paris() {
        zone = ZoneId.of("Europe/Paris");
    }

    @Étantdonné("la semaine se termine chaque dimanche à 11:00")
    public void semaine_terminee_le_dimanche_a_11h() throws IOException {
        Files.createDirectories(dossierCentral());
        Files.write(dossierCentral().resolve("config.properties"),
                List.of("semaine.reset.jour=dimanche", "semaine.reset.heure=11:00"), StandardCharsets.UTF_8);
    }

    @Étantdonné("nous sommes le {moment}")
    public void nous_sommes_le(LocalDateTime maintenant) {
        horloge = Clock.fixed(maintenant.atZone(zone).toInstant(), zone);
    }

    @Étantdonné("une session {string} lancée depuis {string}")
    public void une_session_lancee_depuis(String nom, String repertoire) throws IOException {
        Path cwd = transposer(repertoire);
        Path dossier = Files.createDirectories(dossierSessions().resolve(encoder(cwd)));
        Path fichier = dossier.resolve(UUID.nameUUIDFromBytes(nom.getBytes(StandardCharsets.UTF_8)) + ".jsonl");
        fichiersSessions.put(nom, fichier);
        // Forme observée (docs/tech/rapportHebdo.md) : entrées techniques sans cwd, puis un attachment qui le porte.
        ajouter(nom, JSON.createObjectNode().put("type", "queue-operation"));
        ajouter(nom, entreeAvecCwd(nom, "attachment", cwd));
    }

    @Étantdonné("la session {string} travaille ensuite dans {string}")
    public void la_session_travaille_ensuite_dans(String nom, String repertoire) throws IOException {
        ajouter(nom, entreeAvecCwd(nom, "attachment", transposer(repertoire)));
    }

    @Étantdonné("la session {string} contient un prompt humain le {moment}")
    public void contient_un_prompt_humain(String nom, LocalDateTime quand) throws IOException {
        ajouter(nom, promptHumain(nom, quand));
    }

    @Étantdonné("^la session \"([^\"]*)\" contient (\\d+) prompts? humains? le (\\S+ \\d{1,2} \\S+ \\d{4}) "
            + "entre (\\d{2}:\\d{2}) et (\\d{2}:\\d{2})$")
    public void contient_des_prompts_humains_entre(String nom, int nombre, String jour, String debut, String fin)
            throws IOException {
        for (LocalDateTime quand : repartis(nombre, jour, debut, fin)) {
            ajouter(nom, promptHumain(nom, quand));
        }
    }

    @Étantdonné("^la session \"([^\"]*)\" contient (\\d+) résultats d'outils le (\\S+ \\d{1,2} \\S+ \\d{4}) "
            + "entre (\\d{2}:\\d{2}) et (\\d{2}:\\d{2})$")
    public void contient_des_resultats_d_outils_entre(String nom, int nombre, String jour, String debut, String fin)
            throws IOException {
        for (LocalDateTime quand : repartis(nombre, jour, debut, fin)) {
            ObjectNode resultat = entreeUser(nom, quand);
            resultat.putObject("message").put("role", "user").putArray("content")
                    .addObject().put("type", "tool_result").put("tool_use_id", "toolu_synthetique").put("content", "ok");
            ajouter(nom, resultat);
        }
    }

    @Étantdonné("la session {string} contient les prompts humains suivants :")
    public void contient_les_prompts_humains_suivants(String nom, List<Map<String, String>> lignes) throws IOException {
        for (Map<String, String> ligne : lignes) {
            LocalDateTime quand = LocalDateTime.parse(ligne.get("quand").strip(), MOMENT);
            int nombre = Integer.parseInt(ligne.get("nombre").strip());
            for (int i = 0; i < nombre; i++) {
                ajouter(nom, promptHumain(nom, quand.plusSeconds(i)));
            }
        }
    }

    @Étantdonné("la session {string} ne contient aucun prompt humain")
    public void ne_contient_aucun_prompt_humain(String nom) {
        assertThat(fichiersSessions).as("session " + nom + " déclarée").containsKey(nom);
    }

    @Étantdonné("{string} est la racine d'un dépôt git")
    public void racine_d_un_depot_git(String repertoire) throws IOException, InterruptedException {
        Path depot = Files.createDirectories(transposer(repertoire));
        assertThat(git(depot, "init", "--quiet")).as("git init").isZero();
    }

    @Étantdonné("{string} n'est dans aucun dépôt git")
    public void dans_aucun_depot_git(String repertoire) throws IOException, InterruptedException {
        Path dossier = Files.createDirectories(transposer(repertoire));
        assertThat(git(dossier, "rev-parse", "--show-toplevel")).as("git rev-parse dans " + dossier).isNotZero();
    }

    @Quand("je lance le rapport du projet {string} sans préciser de semaine")
    public void je_lance_le_rapport_sans_semaine(String projet) {
        lancer("rapport", "--projet", transposer(projet).toString());
    }

    @Quand("je lance le rapport du projet {string} pour la semaine se terminant le {date}")
    public void je_lance_le_rapport_pour_la_semaine(String projet, LocalDate dateFin) {
        lancer("rapport", "--projet", transposer(projet).toString(), "--semaine", dateFin.toString());
    }

    @Alors("^le rapport couvre du (.+) au (.+)$")
    public void le_rapport_couvre(String debut, String fin) throws IOException {
        assertThat(Files.readString(fichierAffiche(), StandardCharsets.UTF_8))
                .contains("du " + debut + " au " + fin);
    }

    private void lancer(String... arguments) {
        if (horloge == null) {
            horloge = Clock.fixed(MAINTENANT_PAR_DEFAUT.atZone(zone).toInstant(), zone);
        }
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        Environnement environnement = new Environnement(
                horloge, dossierSessions(), dossierCentral(), new PrintStream(sortie, true, StandardCharsets.UTF_8));
        int code = DevJournal.executer(arguments, environnement);
        ecran = sortie.toString(StandardCharsets.UTF_8);
        assertThat(code).as("code de sortie, écran :%n%s", ecran).isZero();
    }

    /** Équivalent de {@code ~/.claude/projects}, avec des sessions synthétiques uniquement. */
    private Path dossierSessions() {
        return racine.resolve("sessions");
    }

    /** Nom du dossier de stockage d'une session : {@code :}, {@code \} et {@code /} deviennent {@code -}. */
    private static String encoder(Path cwd) {
        return cwd.toString().replaceAll("[:\\\\/]", "-");
    }

    private ObjectNode entreeAvecCwd(String nom, String type, Path cwd) {
        String id = fichiersSessions.get(nom).getFileName().toString().replace(".jsonl", "");
        return JSON.createObjectNode().put("type", type).put("cwd", cwd.toString()).put("sessionId", id);
    }

    /** Entrée {@code user} horodatée, au format observé : timestamp UTC avec millisecondes. */
    private ObjectNode entreeUser(String nom, LocalDateTime quand) {
        String id = fichiersSessions.get(nom).getFileName().toString().replace(".jsonl", "");
        return JSON.createObjectNode().put("type", "user").put("sessionId", id)
                .put("timestamp", DateTimeFormatter.ISO_INSTANT.format(quand.atZone(zone).toInstant()));
    }

    /** Prompt tapé dans l'application de bureau, forme la plus courante observée. */
    private ObjectNode promptHumain(String nom, LocalDateTime quand) {
        ObjectNode prompt = entreeUser(nom, quand).put("turnOrigin", "human").put("promptSource", "sdk");
        prompt.putObject("origin").put("kind", "human");
        prompt.putObject("message").put("role", "user").put("content", "prompt synthétique");
        return prompt;
    }

    /** {@code nombre} moments répartis strictement à l'intérieur de l'intervalle. */
    private static List<LocalDateTime> repartis(int nombre, String jour, String debut, String fin) {
        LocalDate date = LocalDate.parse(jour, JOUR);
        LocalDateTime depuis = date.atTime(LocalTime.parse(debut));
        long secondes = Duration.between(depuis, date.atTime(LocalTime.parse(fin))).toSeconds();
        List<LocalDateTime> moments = new ArrayList<>();
        for (int i = 1; i <= nombre; i++) {
            moments.add(depuis.plusSeconds(secondes * i / (nombre + 1)));
        }
        return moments;
    }

    private void ajouter(String nom, ObjectNode entree) throws IOException {
        Files.writeString(fichiersSessions.get(nom), entree + "\n", StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private static int git(Path dossier, String... arguments) throws IOException, InterruptedException {
        List<String> commande = new ArrayList<>(List.of("git", "-C", dossier.toString()));
        commande.addAll(List.of(arguments));
        return new ProcessBuilder(commande)
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .start()
                .waitFor();
    }

    /**
     * Dossier central de l'application. Les scénarios y désignent les rapports par
     * {@code <projet>/<date>.md} ; ils sont rangés sous {@code rapports/} (D-0005).
     */
    private Path dossierCentral() {
        return racine.resolve("central");
    }

    /** Dernière ligne affichée : le chemin du rapport produit. */
    private Path fichierAffiche() {
        List<String> lignes = ecran.lines().filter(ligne -> !ligne.isBlank()).toList();
        assertThat(lignes).as("écran").isNotEmpty();
        return Path.of(lignes.getLast());
    }

    /** {@code D:\dev\claude\dev-journal} devient {@code <racine>/D/dev/claude/dev-journal}. */
    private Path transposer(String cheminWindows) {
        return Arrays.stream(cheminWindows.split("[:\\\\]+"))
                .filter(segment -> !segment.isEmpty())
                .reduce(racine.resolve("disques"), Path::resolve, (a, b) -> b);
    }
}
