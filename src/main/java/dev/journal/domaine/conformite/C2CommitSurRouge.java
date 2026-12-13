package dev.journal.domaine.conformite;

import java.util.ArrayList;
import java.util.List;

/** RG-0007 : C2, pas de commit sur un rouge. */
public final class C2CommitSurRouge {

    public static final C2CommitSurRouge PAR_DEFAUT = new C2CommitSurRouge(LancementTests.PAR_DEFAUT);

    private final LancementTests lancements;

    public C2CommitSurRouge(LancementTests lancements) {
        this.lancements = lancements;
    }

    /** Une occasion par commande de commit précédée d'un lancement de tests. */
    public List<Occasion> occasions(List<Action> actions) {
        List<Occasion> occasions = new ArrayList<>();
        boolean lancement = false;
        for (Action action : actions) {
            String commande = action.appel().cible().orElse("");
            if (lancements.reconnait(commande)) {
                lancement = true;
            } else if (lancement && CommandeShell.de(commande).estUnCommit()) {
                occasions.add(new Occasion(Controle.C2, action.date(), Verdict.ECART));
            }
        }
        return occasions;
    }
}
