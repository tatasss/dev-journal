package dev.journal.adaptateur.entree.cli;

import java.io.PrintStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Map;
import java.util.Optional;

/**
 * Ce que le point d'entrée reçoit de l'extérieur (D-0011) : l'horloge, dont le fuseau est l'heure
 * locale, le dossier des sessions Claude Code, le dossier central et l'écran. Les scénarios bout à
 * bout en fournissent un sur mesure.
 */
public record Environnement(Clock horloge, Path dossierSessions, Path dossierCentral, PrintStream sortie,
                            Path lanceur) {

    /** D-0016 : variable d'environnement qui déplace le dossier central. */
    static final String DOSSIER_CENTRAL = "DEV_JOURNAL_DOSSIER";
    /** D-0007 : script de lancement livré à côté du jar. */
    static final String LANCEUR = "dev-journal.cmd";

    /** Environnement dont le lanceur n'importe pas : celui du dossier courant. */
    public Environnement(Clock horloge, Path dossierSessions, Path dossierCentral, PrintStream sortie) {
        this(horloge, dossierSessions, dossierCentral, sortie, Path.of(LANCEUR));
    }

    /** Environnement de la machine : horloge système, dossiers par défaut (D-0005). */
    public static Environnement reel() {
        Environnement machine = machine(System.getenv(), Path.of(System.getProperty("user.home")));
        return new Environnement(machine.horloge(), machine.dossierSessions(), machine.dossierCentral(),
                machine.sortie(), lanceurDuJar());
    }

    /** D-0017 : le lanceur livré à côté du jar en cours d'exécution ; hors jar, celui du dossier courant. */
    private static Path lanceurDuJar() {
        try {
            Path code = Path.of(DevJournal.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return Files.isRegularFile(code) ? code.getParent().resolve(LANCEUR) : Path.of(LANCEUR);
        } catch (URISyntaxException | SecurityException e) {
            return Path.of(LANCEUR);
        }
    }

    /** Environnement de la machine décrite par ses variables d'environnement et le répertoire de l'utilisateur. */
    static Environnement machine(Map<String, String> variables, Path accueil) {
        return new Environnement(
                Clock.systemDefaultZone(),
                accueil.resolve(".claude").resolve("projects"),
                Optional.ofNullable(variables.get(DOSSIER_CENTRAL))
                        .filter(valeur -> !valeur.isBlank())
                        .map(valeur -> Path.of(valeur.strip()))
                        .orElse(accueil.resolve(".dev-journal")),
                System.out);
    }
}
