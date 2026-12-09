package dev.journal.bout_a_bout;

import static org.assertj.core.api.Assertions.assertThat;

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
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Étapes des scénarios rapportHebdo. Prépare, lance la vraie CLI, vérifie (D-0011).
 * Les chemins Windows des scénarios sont transposés sous un dossier temporaire.
 */
public class EtapesRapportHebdo {

    private static final DateTimeFormatter MOMENT =
            DateTimeFormatter.ofPattern("EEEE d MMMM uuuu 'à' HH:mm[:ss]", Locale.FRENCH);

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
                Files.delete(chemin);
            }
        }
    }

    @ParameterType("(?:lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche) \\d{1,2} \\S+ \\d{4} à \\d{2}:\\d{2}(?::\\d{2})?")
    public LocalDateTime moment(String texte) {
        return LocalDateTime.parse(texte, MOMENT);
    }

    @Étantdonné("l'heure locale de la machine est celle de Paris")
    public void heure_locale_de_paris() {
        zone = ZoneId.of("Europe/Paris");
    }

    @Étantdonné("la semaine se termine chaque dimanche à 11:00")
    public void semaine_terminee_le_dimanche_a_11h() {
        // Réglage par défaut de l'application : rien à préparer tant que la configuration n'est pas lue.
    }

    @Étantdonné("nous sommes le {moment}")
    public void nous_sommes_le(LocalDateTime maintenant) {
        horloge = Clock.fixed(maintenant.atZone(zone).toInstant(), zone);
    }

    @Quand("je lance le rapport du projet {string} sans préciser de semaine")
    public void je_lance_le_rapport_sans_semaine(String projet) {
        lancer("rapport", "--projet", transposer(projet).toString());
    }

    @Alors("^le rapport couvre du (.+) au (.+)$")
    public void le_rapport_couvre(String debut, String fin) throws IOException {
        assertThat(Files.readString(fichierAffiche(), StandardCharsets.UTF_8))
                .contains("du " + debut + " au " + fin);
    }

    private void lancer(String... arguments) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        Environnement environnement = new Environnement(
                horloge, racine.resolve("central"), new PrintStream(sortie, true, StandardCharsets.UTF_8));
        int code = DevJournal.executer(arguments, environnement);
        ecran = sortie.toString(StandardCharsets.UTF_8);
        assertThat(code).as("code de sortie, écran :%n%s", ecran).isZero();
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
