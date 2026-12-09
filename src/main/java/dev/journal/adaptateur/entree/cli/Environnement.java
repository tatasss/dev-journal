package dev.journal.adaptateur.entree.cli;

import java.io.PrintStream;
import java.nio.file.Path;
import java.time.Clock;

/**
 * Ce que le point d'entrée reçoit de l'extérieur (D-0011) : l'horloge, dont le fuseau est l'heure
 * locale, le dossier des sessions Claude Code, le dossier central et l'écran. Les scénarios bout à
 * bout en fournissent un sur mesure.
 */
public record Environnement(Clock horloge, Path dossierSessions, Path dossierCentral, PrintStream sortie) {

    /** Environnement de la machine : horloge système, dossiers par défaut (D-0005). */
    public static Environnement reel() {
        Path accueil = Path.of(System.getProperty("user.home"));
        return new Environnement(
                Clock.systemDefaultZone(),
                accueil.resolve(".claude").resolve("projects"),
                accueil.resolve(".dev-journal"),
                System.out);
    }
}
