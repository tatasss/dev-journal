package dev.journal.source.git;

import dev.journal.application.port.HistoriqueGit;
import dev.journal.domaine.Commit;
import dev.journal.domaine.CommitDetaille;
import java.io.IOException;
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

    /**
     * rapportHebdo-RG-0002 : la racine de la copie de travail ; pour un worktree supplémentaire (son dossier git
     * diffère du dossier git commun), celle du dépôt principal, première entrée de {@code git worktree list}.
     */
    @Override
    public Optional<Path> racineDepot(Path repertoire) {
        Optional<List<String>> lignes = lancer(repertoire, "rev-parse", "--show-toplevel", "--path-format=absolute",
                "--git-dir", "--git-common-dir").map(sortie -> sortie.lines().map(String::strip).toList());
        if (lignes.isEmpty() || lignes.get().size() < 3) {
            return Optional.empty();
        }
        List<String> rev = lignes.get();
        Path racine = Path.of(rev.get(0));
        if (Path.of(rev.get(1)).equals(Path.of(rev.get(2)))) {
            return Optional.of(racine);
        }
        return depotPrincipal(repertoire).or(() -> Optional.of(racine));
    }

    /** La première entrée {@code worktree} de {@code git worktree list --porcelain} : le dépôt principal. */
    private Optional<Path> depotPrincipal(Path repertoire) {
        return lancer(repertoire, "worktree", "list", "--porcelain")
                .flatMap(sortie -> sortie.lines().filter(ligne -> ligne.startsWith("worktree ")).findFirst())
                .map(ligne -> Path.of(ligne.substring("worktree ".length()).strip()));
    }

    /**
     * RG-0008 : {@code --all} lit toutes les références (branches locales et distantes) et liste
     * chaque commit une fois. Enregistrements séparés par NUL ({@code -z}), champs par 0x1F.
     */
    @Override
    public Optional<List<Commit>> commits(Path depot) {
        return lancer(depot, "-c", "i18n.logOutputEncoding=UTF-8",
                "log", "--all", "-z", "--format=%h%x1f%aI%x1f%P%x1f%B")
                .map(GitCliHistorique::lireCommits);
    }

    /** recadrages-RG-0008 (D-0025) : même lecture, avec le hash complet ({@code %H}) et le message complet. */
    @Override
    public Optional<List<CommitDetaille>> commitsDetailles(Path depot) {
        return lancer(depot, "-c", "i18n.logOutputEncoding=UTF-8",
                "log", "--all", "-z", "--format=%h%x1f%aI%x1f%P%x1f%H%x1f%B")
                .map(GitCliHistorique::lireCommitsDetailles);
    }

    private static List<CommitDetaille> lireCommitsDetailles(String sortie) {
        List<CommitDetaille> commits = new ArrayList<>();
        for (String enregistrement : sortie.split("\0")) {
            if (enregistrement.isBlank()) {
                continue;
            }
            String[] champs = enregistrement.split("\u001f", 5);
            String message = champs[4].strip();
            Commit commit = new Commit(champs[0].strip(), OffsetDateTime.parse(champs[1]).toInstant(),
                    message.lines().findFirst().orElse(""), champs[2].strip().split(" ").length > 1);
            commits.add(new CommitDetaille(commit, champs[3].strip(), message));
        }
        return commits;
    }

    private static List<Commit> lireCommits(String sortie) {
        List<Commit> commits = new ArrayList<>();
        for (String enregistrement : sortie.split("\0")) {
            if (enregistrement.isBlank()) {
                continue;
            }
            String[] champs = enregistrement.split("\u001f", 4);
            String hashCourt = champs[0].strip();
            boolean merge = champs[2].strip().split(" ").length > 1;
            String premiereLigne = champs[3].strip().lines().findFirst().orElse("");
            commits.add(new Commit(hashCourt, OffsetDateTime.parse(champs[1]).toInstant(), premiereLigne, merge));
        }
        return commits;
    }

    /**
     * Sortie de {@code git -C <repertoire> <arguments>}, si la commande réussit. git absent, répertoire
     * disparu ou hors dépôt : vide, sans erreur (RG-0002, RG-0008).
     */
    private Optional<String> lancer(Path repertoire, String... arguments) {
        List<String> commande = new ArrayList<>(List.of(commandeGit, "-C", repertoire.toString()));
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
