package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Resultat;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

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

    /**
     * RG-0005 : les commandes de commit d'une session, appariées aux commits du dépôt de son projet ; RG-0016 : sans
     * dépôt, aucun commit de session (D-0029).
     */
    public static List<CommitDeSession> de(List<Action> actions, Optional<List<CommitDuDepot>> commitsDuDepot) {
        if (commitsDuDepot.isEmpty()) {
            return List.of();
        }
        List<CommandeDeCommit> commandes = actions.stream()
                .filter(action -> CommandeShell.de(action.commande().orElse("")).estUnCommit())
                .map(action -> new CommandeDeCommit(action.appel().id(), action.date(), action.fin(),
                        action.resultat()))
                .toList();
        return apparier(commandes, commitsDuDepot.orElseThrow());
    }

    /**
     * Q-T3 : les commandes réussies sont traitées dans l'ordre de leur résultat ; chacune prend les commits de sa
     * fenêtre qui ne sont pas déjà pris.
     */
    public static List<CommitDeSession> apparier(List<CommandeDeCommit> commandes, List<CommitDuDepot> commits) {
        List<CommitDeSession> apparies = new ArrayList<>();
        Set<CommitDuDepot> pris = new HashSet<>();
        List<CommandeDeCommit> reussies = commandes.stream()
                .filter(commande -> commande.resultat().orElse(null) instanceof Resultat.Reussi)
                .sorted(Comparator.comparing(commande -> commande.fin().orElseThrow()))
                .toList();
        for (CommandeDeCommit commande : reussies) {
            List<CommitDuDepot> dansLaFenetre = commits.stream()
                    .filter(commit -> !pris.contains(commit))
                    .filter(commit -> !commit.dateCommit().isBefore(commande.debut().minus(TOLERANCE))
                            && !commit.dateCommit().isAfter(commande.fin().orElseThrow().plus(TOLERANCE)))
                    .toList();
            pris.addAll(dansLaFenetre);
            if (dansLaFenetre.isEmpty()) {
                apparies.add(new CommitDeSession(commande.idAppel(), Optional.empty()));
            }
            dansLaFenetre.forEach(commit -> apparies.add(new CommitDeSession(commande.idAppel(), Optional.of(commit))));
        }
        return apparies;
    }
}
