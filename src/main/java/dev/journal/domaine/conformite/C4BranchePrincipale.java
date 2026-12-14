package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Resultat;
import java.util.List;
import java.util.Optional;

/** RG-0009 : C4, pas de commit sur la branche principale. */
public final class C4BranchePrincipale {

    /** Branches principales par défaut (liste modifiable). */
    public static final C4BranchePrincipale PAR_DEFAUT = new C4BranchePrincipale(List.of("master", "main"));

    private final List<String> branchesPrincipales;

    public C4BranchePrincipale(List<String> branchesPrincipales) {
        this.branchesPrincipales = List.copyOf(branchesPrincipales);
    }

    /** RG-0014 : réglage en vigueur, pour le mode d'emploi. */
    public List<String> branchesPrincipales() {
        return branchesPrincipales;
    }

    /** Une occasion par commande de commit réussie, sans commit cité. */
    public List<Occasion> occasions(List<Action> actions) {
        return occasions(actions, List.of());
    }

    /** Une occasion par commande de commit réussie ; un écart cite le premier commit de session de sa commande. */
    public List<Occasion> occasions(List<Action> actions, List<CommitsDeSession.CommitDeSession> commits) {
        return actions.stream()
                .filter(action -> action.appel().cible().map(CommandeShell::de).filter(CommandeShell::estUnCommit)
                        .isPresent())
                .filter(action -> action.resultat().filter(Resultat.Reussi.class::isInstance).isPresent())
                .map(action -> occasion(action, commits)).toList();
    }

    /**
     * RG-0016 : branche non enregistrée, occasion indéterminée. RG-0013 : un écart cite la commande et le commit de
     * session, « sans identifiant » s'il n'en a pas.
     */
    private Occasion occasion(Action action, List<CommitsDeSession.CommitDeSession> commits) {
        Verdict verdict = action.detail().branche()
                .map(branche -> branchesPrincipales.contains(branche) ? Verdict.ECART : Verdict.RESPECT)
                .orElse(Verdict.INDETERMINEE);
        if (verdict != Verdict.ECART) {
            return new Occasion(Controle.C4, action.date(), verdict);
        }
        Ecart ecart = Ecart.surCommande(action.appel().position(), "", action.appel().cible().orElseThrow());
        Optional<Ecart.CommitCite> cite = commits.stream()
                .filter(commit -> commit.idAppel().equals(action.appel().id())).findFirst()
                .map(commit -> commit.commit()
                        .map(duDepot -> new Ecart.CommitCite(Optional.of(duDepot.hashCourt()),
                                duDepot.message().lines().findFirst().orElse("")))
                        .orElse(new Ecart.CommitCite(Optional.empty(), "")));
        return Occasion.ecart(Controle.C4, action.date(), new Ecart(ecart.projet(), ecart.session(),
                ecart.position(), ecart.forme(), ecart.commande(), cite, ecart.fichiers(), ecart.lancements()));
    }
}
