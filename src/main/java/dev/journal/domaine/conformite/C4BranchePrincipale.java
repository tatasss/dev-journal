package dev.journal.domaine.conformite;

import java.util.List;

/** RG-0009 : C4, pas de commit sur la branche principale. */
public final class C4BranchePrincipale {

    /** Branches principales par défaut (liste modifiable). */
    public static final C4BranchePrincipale PAR_DEFAUT = new C4BranchePrincipale();

    /** Une occasion par commande de commit réussie. */
    public List<Occasion> occasions(List<Action> actions) {
        return actions.stream().map(action -> new Occasion(Controle.C4, action.date(), Verdict.ECART)).toList();
    }
}
