package dev.journal.source.git;

import dev.journal.application.conformite.port.HistoriqueCommits;
import dev.journal.domaine.conformite.CommitDuDepot;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Commits détaillés d'un dépôt, lus par la CLI git (docs/tech/conformite.md, D-0028). Enregistrements séparés par
 * 0x1E, champs par 0x1F.
 */
public final class GitCliCommits implements HistoriqueCommits {

    private static final String FORMAT = "--format=%x1e%H%x1f%h%x1f%aI%x1f%cI%x1f%P%x1f%B%x1f";

    @Override
    public Optional<List<CommitDuDepot>> commits(Path depot) {
        // --name-only : fichiers après le dernier champ, un par ligne ; aucun pour un merge (sans -m).
        return lancer(depot, "-c", "i18n.logOutputEncoding=UTF-8", "-c", "core.quotePath=false",
                "log", "--all", "--name-only", FORMAT)
                .map(GitCliCommits::lireCommits);
    }

    /**
     * La copie de travail elle-même, worktree compris : le répertoire remonté de {@code git rev-parse --show-cdup}.
     * La racine garde la forme du répertoire donné, celle des chemins de la session (un nom court 8.3 n'est pas
     * développé comme le ferait {@code --show-toplevel}).
     */
    @Override
    public Optional<Path> racineCopieDeTravail(Path repertoire) {
        return lancer(repertoire, "rev-parse", "--show-cdup").map(String::strip)
                .map(remontee -> repertoire.resolve(remontee).normalize());
    }

    private static List<CommitDuDepot> lireCommits(String sortie) {
        List<CommitDuDepot> commits = new ArrayList<>();
        for (String enregistrement : sortie.split("\u001e")) {
            if (enregistrement.isBlank()) {
                continue;
            }
            String[] champs = enregistrement.split("\u001f", 7);
            commits.add(new CommitDuDepot(champs[0], champs[1], OffsetDateTime.parse(champs[2]).toInstant(),
                    OffsetDateTime.parse(champs[3]).toInstant(), champs[5].strip(),
                    champs[4].strip().split(" ").length > 1,
                    champs[6].lines().map(String::strip).filter(ligne -> !ligne.isEmpty()).toList()));
        }
        return commits;
    }

    /** Sortie de {@code git -C <repertoire> <arguments>}, si la commande réussit ; vide sinon, sans erreur. */
    private static Optional<String> lancer(Path repertoire, String... arguments) {
        List<String> commande = new ArrayList<>(List.of("git", "-C", repertoire.toString()));
        commande.addAll(List.of(arguments));
        try {
            Process processus = new ProcessBuilder(commande).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            String sortie = new String(processus.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            return processus.waitFor() == 0 ? Optional.of(sortie) : Optional.empty();
        } catch (IOException e) {
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }
}
