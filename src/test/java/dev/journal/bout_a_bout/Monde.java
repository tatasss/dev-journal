package dev.journal.bout_a_bout;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.journal.presentation.cli.DevJournal;
import dev.journal.presentation.cli.Environnement;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * État d'un scénario, partagé par toutes les classes d'étapes (D-0024) : dossier temporaire, heure de la machine,
 * sessions synthétiques et écran de la dernière commande. Une instance par scénario, injectée par picocontainer.
 * Les chemins Windows des scénarios sont transposés sous le dossier temporaire.
 */
public class Monde {

    /** Heure de la machine quand un scénario ne la précise pas : sans effet sur ces scénarios-là. */
    private static final LocalDateTime MAINTENANT_PAR_DEFAUT = LocalDateTime.of(2026, 12, 31, 12, 0);
    private static final ObjectMapper JSON = new ObjectMapper();

    final Map<String, Path> fichiersSessions = new HashMap<>();
    final Map<String, String> repertoiresLancement = new HashMap<>();
    /** Nombre d'entrées horodatées écrites par session, pour leur donner un uuid propre et reproductible. */
    final Map<String, Integer> entreesHorodatees = new HashMap<>();
    /** Fichiers tenus ouverts ou verrouillés comme par un autre programme, relâchés en fin de scénario. */
    final List<AutoCloseable> ouvertsAilleurs = new ArrayList<>();
    Path racine;
    ZoneId zone;
    Clock horloge;
    String ecran = "";
    /** Fichier que vérifient les étapes suivantes (« ce fichier », « il », « son chemin »). */
    Path fichierAttendu;

    @Before
    public void preparer() throws IOException {
        racine = Files.createTempDirectory("dev-journal-scenario");
    }

    @After
    public void nettoyer() throws Exception {
        for (AutoCloseable ouvert : ouvertsAilleurs) {
            ouvert.close();
        }
        try (Stream<Path> chemins = Files.walk(racine)) {
            for (Path chemin : chemins.sorted(Comparator.reverseOrder()).toList()) {
                chemin.toFile().setWritable(true); // les objets git sont en lecture seule sous Windows
                Files.delete(chemin);
            }
        }
    }

    void lancer(String... arguments) {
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
    Path dossierSessions() {
        return racine.resolve("sessions");
    }

    /** Nom du dossier de stockage d'une session : {@code :}, {@code \} et {@code /} deviennent {@code -}. */
    static String encoder(Path cwd) {
        return cwd.toString().replaceAll("[:\\\\/]", "-");
    }

    ObjectNode entreeAvecCwd(String nom, String type, Path cwd) {
        String id = fichiersSessions.get(nom).getFileName().toString().replace(".jsonl", "");
        return JSON.createObjectNode().put("type", type).put("cwd", cwd.toString()).put("sessionId", id);
    }

    /** Entrée {@code user} horodatée, au format observé : timestamp UTC avec millisecondes. */
    ObjectNode entreeUser(String nom, LocalDateTime quand) {
        String id = fichiersSessions.get(nom).getFileName().toString().replace(".jsonl", "");
        return JSON.createObjectNode().put("type", "user").put("sessionId", id)
                .put("timestamp", DateTimeFormatter.ISO_INSTANT.format(quand.atZone(zone).toInstant()));
    }

    /** Prompt tapé dans l'application de bureau, forme la plus courante observée. */
    ObjectNode promptHumain(String nom, LocalDateTime quand) {
        return promptHumain(nom, quand, "prompt synthétique");
    }

    /** Prompt tapé dans l'application de bureau, avec son texte. */
    ObjectNode promptHumain(String nom, LocalDateTime quand, String texte) {
        ObjectNode prompt = entreeUser(nom, quand).put("turnOrigin", "human").put("promptSource", "sdk");
        prompt.putObject("origin").put("kind", "human");
        prompt.putObject("message").put("role", "user").put("content", texte);
        return prompt;
    }

    void ajouter(String nom, ObjectNode entree) throws IOException {
        if (entree.has("timestamp") && !entree.has("uuid")) {
            // Forme observée (docs/session-format.md) : chaque entrée horodatée porte son propre uuid.
            int rang = entreesHorodatees.merge(nom, 1, Integer::sum);
            entree.put("uuid", UUID.nameUUIDFromBytes((nom + "#" + rang).getBytes(StandardCharsets.UTF_8)).toString());
        }
        ajouterLigne(nom, entree.toString());
    }

    String idDe(String nom) {
        return fichiersSessions.get(nom).getFileName().toString().replace(".jsonl", "");
    }

    void ajouterLigne(String nom, String ligne) throws IOException {
        Files.writeString(fichiersSessions.get(nom), ligne + "\n", StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /**
     * Dossier central de l'application. Les scénarios y désignent les rapports par
     * {@code <projet>/<date>.md} ; ils sont rangés sous {@code rapports/} (D-0005).
     */
    Path dossierCentral() {
        return racine.resolve("central");
    }

    /** Rapport désigné par les scénarios sous la forme {@code <projet>/<date>.md}. */
    Path rapportCentral(String relatif) {
        return dossierCentral().resolve("rapports").resolve(relatif);
    }

    /** Dernière ligne affichée : le chemin du rapport produit. */
    Path fichierAffiche() {
        List<String> lignes = ecran.lines().filter(ligne -> !ligne.isBlank()).toList();
        assertThat(lignes).as("écran").isNotEmpty();
        return Path.of(lignes.getLast());
    }

    /** {@code D:\dev\claude\dev-journal} devient {@code <racine>/D/dev/claude/dev-journal}. */
    Path transposer(String cheminWindows) {
        return Arrays.stream(cheminWindows.split("[:\\\\]+"))
                .filter(segment -> !segment.isEmpty())
                .reduce(racine.resolve("disques"), Path::resolve, (a, b) -> b);
    }
}
