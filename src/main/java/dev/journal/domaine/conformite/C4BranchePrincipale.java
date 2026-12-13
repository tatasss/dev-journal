package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Resultat;
import java.util.List;

/** RG-0009 : C4, pas de commit sur la branche principale. */
public final class C4BranchePrincipale {

    /** Branches principales par défaut (liste modifiable). */
    public static final C4BranchePrincipale PAR_DEFAUT = new C4BranchePrincipale(List.of("master", "main"));

    private final List<String> branchesPrincipales;

    public C4BranchePrincipale(List<String> branchesPrincipales) {
        this.branchesPrincipales = List.copyOf(branchesPrincipales);
    }

    /** Une occasion par commande de commit réussie. */
    public List<Occasion> occasions(List<Action> actions) {
        return actions.stream()
                .filter(action -> action.appel().cible().map(CommandeShell::de).filter(CommandeShell::estUnCommit)
                        .isPresent())
                .filter(action -> action.resultat().filter(Resultat.Reussi.class::isInstance).isPresent())
                .map(this::occasion).toList();
    }

    /** RG-0016 : branche non enregistrée, occasion indéterminée. RG-0013 : un écart cite la commande. */
    private Occasion occasion(Action action) {
        Verdict verdict = action.detail().branche()
                .map(branche -> branchesPrincipales.contains(branche) ? Verdict.ECART : Verdict.RESPECT)
                .orElse(Verdict.INDETERMINEE);
        return verdict == Verdict.ECART
                ? Occasion.ecart(Controle.C4, action.date(), Ecart.surCommande(action.appel().position(), "",
                        action.appel().cible().orElseThrow()))
                : new Occasion(Controle.C4, action.date(), verdict);
    }
}
