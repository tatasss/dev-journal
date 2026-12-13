package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Resultat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** RG-0007 : C2, pas de commit sur un rouge. */
public final class C2CommitSurRouge {

    public static final C2CommitSurRouge PAR_DEFAUT = new C2CommitSurRouge(LancementTests.PAR_DEFAUT);

    private final LancementTests lancements;

    public C2CommitSurRouge(LancementTests lancements) {
        this.lancements = lancements;
    }

    /** Une occasion par commande de commit précédée d'un lancement de tests ; le dernier donne le verdict. */
    public List<Occasion> occasions(List<Action> actions) {
        List<Occasion> occasions = new ArrayList<>();
        Optional<Issue> derniere = Optional.empty();
        for (Action action : actions) {
            String commande = action.appel().cible().orElse("");
            if (lancements.reconnait(commande)) {
                derniere = Issue.de(action.resultat(), action.detail());
            } else if (CommandeShell.de(commande).estUnCommit()
                    && action.resultat().filter(Resultat.Reussi.class::isInstance).isPresent()) {
                derniere.ifPresent(issue -> occasions.add(new Occasion(Controle.C2, action.date(), verdict(issue))));
                // La fenêtre du commit suivant commence après celui-ci.
                derniere = Optional.empty();
            }
        }
        return occasions;
    }

    private static Verdict verdict(Issue issue) {
        return switch (issue) {
            case EN_ECHEC -> Verdict.ECART;
            case REUSSIE -> Verdict.RESPECT;
            case INCONNUE -> Verdict.INDETERMINEE;
        };
    }
}
