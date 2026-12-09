package dev.journal.adaptateur.sortie.git;

import dev.journal.application.port.HistoriqueGit;
import dev.journal.domaine.Commit;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Historique git obtenu en lançant la commande {@code git} (D-0003). */
public final class GitCliHistorique implements HistoriqueGit {

    private final String commandeGit;

    public GitCliHistorique() {
        this("git");
    }

    /** @param commandeGit exécutable git à lancer (paramétrable pour les tests). */
    public GitCliHistorique(String commandeGit) {
        this.commandeGit = commandeGit;
    }

    @Override
    public Optional<Path> racineDepot(Path repertoire) {
        ProcessBuilder commande = new ProcessBuilder(
                commandeGit, "-C", repertoire.toString(), "rev-parse", "--show-toplevel")
                .redirectError(ProcessBuilder.Redirect.DISCARD);
        try {
            Process processus = commande.start();
            String premiereLigne;
            try (BufferedReader sortie = new BufferedReader(
                    new InputStreamReader(processus.getInputStream(), StandardCharsets.UTF_8))) {
                premiereLigne = sortie.readLine();
            }
            if (processus.waitFor() != 0 || premiereLigne == null) {
                return Optional.empty();
            }
            return Optional.of(Path.of(premiereLigne.strip()));
        } catch (IOException e) {
            // git absent ou impossible à lancer : le projet est traité comme hors dépôt (RG-0008).
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    @Override
    public Optional<List<Commit>> commits(Path depot) {
        return Optional.empty();
    }
}
