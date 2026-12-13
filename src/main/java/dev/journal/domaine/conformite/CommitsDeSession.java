package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Resultat;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * RG-0005 : apparie les commandes de commit de Claude aux commits du dépôt, par la date de commit
 * (docs/tech/conformite.md, « Commits de session »).
 */
public final class CommitsDeSession {

    /** Une commande de commit : son appel, le moment de l'appel, celui de son résultat et ce résultat. */
    public record CommandeDeCommit(String idAppel, Instant debut, Optional<Instant> fin, Optional<Resultat> resultat) {
    }

    /** Le commit de session d'une commande ; sans identifiant si aucun commit n'est dans sa fenêtre. */
    public record CommitDeSession(String idAppel, Optional<CommitDuDepot> commit) {
    }

    /** Les horodatages des sessions et les dates git n'ont pas la même précision : une seconde de marge. */
    private static final Duration TOLERANCE = Duration.ofSeconds(1);

    private CommitsDeSession() {
    }

    public static List<CommitDeSession> apparier(List<CommandeDeCommit> commandes, List<CommitDuDepot> commits) {
        List<CommitDeSession> apparies = new ArrayList<>();
        for (CommandeDeCommit commande : commandes) {
            if (!(commande.resultat().orElse(null) instanceof Resultat.Reussi)) {
                continue;
            }
            List<CommitDuDepot> dansLaFenetre = commits.stream()
                    .filter(commit -> !commit.dateCommit().isBefore(commande.debut().minus(TOLERANCE))
                            && !commit.dateCommit().isAfter(commande.fin().orElseThrow().plus(TOLERANCE)))
                    .toList();
            if (dansLaFenetre.isEmpty()) {
                apparies.add(new CommitDeSession(commande.idAppel(), Optional.empty()));
            }
            dansLaFenetre.forEach(commit -> apparies.add(new CommitDeSession(commande.idAppel(), Optional.of(commit))));
        }
        return apparies;
    }
}
