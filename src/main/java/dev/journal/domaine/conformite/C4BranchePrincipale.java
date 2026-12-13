package dev.journal.domaine.conformite;

import java.util.List;

/** RG-0009 : C4, pas de commit sur la branche principale. */
public final class C4BranchePrincipale {

    /** Branches principales par défaut (liste modifiable). */
    public static final C4BranchePrincipale PAR_DEFAUT = new C4BranchePrincipale();

    private static final List<String> BRANCHES_PRINCIPALES = List.of("master", "main");

    /** Une occasion par commande de commit réussie. */
    public List<Occasion> occasions(List<Action> actions) {
        return actions.stream().map(C4BranchePrincipale::occasion).toList();
    }

    private static Occasion occasion(Action action) {
        boolean principale = action.detail().branche().filter(BRANCHES_PRINCIPALES::contains).isPresent();
        return new Occasion(Controle.C4, action.date(), principale ? Verdict.ECART : Verdict.RESPECT);
    }
}
