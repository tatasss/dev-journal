package dev.journal.adaptateur.sortie.git;

import dev.journal.application.port.HistoriqueGit;
import dev.journal.domaine.Commit;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.ArrayList;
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

    /**
     * RG-0008 : {@code --all} lit toutes les références (branches locales et distantes) et liste
     * chaque commit une fois. Enregistrements séparés par NUL ({@code -z}), champs par 0x1F.
     */
    @Override
    public Optional<List<Commit>> commits(Path depot) {
        ProcessBuilder commande = new ProcessBuilder(commandeGit, "-C", depot.toString(),
                "-c", "i18n.logOutputEncoding=UTF-8",
                "log", "--all", "-z", "--format=%h%x1f%aI%x1f%P%x1f%B")
                .redirectError(ProcessBuilder.Redirect.DISCARD);
        try {
            Process processus = commande.start();
            String sortie = new String(processus.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (processus.waitFor() != 0) {
                return Optional.empty();
            }
            List<Commit> commits = new ArrayList<>();
            for (String enregistrement : sortie.split("\0")) {
                if (enregistrement.isBlank()) {
                    continue;
                }
                String[] champs = enregistrement.split("\u001f", 4);
                commits.add(new Commit(champs[0].strip(), OffsetDateTime.parse(champs[1]).toInstant(),
                        champs[3].strip().lines().findFirst().orElse(""), champs[2].strip().split(" ").length > 1));
            }
            return Optional.of(commits);
        } catch (IOException e) {
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }
}
