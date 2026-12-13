package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Resultat;
import java.time.Instant;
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

    /** Les occasions de C2 et les dates des commandes de commit réussies sans lancement de tests avant elles (Q6). */
    public record Analyse(List<Occasion> occasions, List<Instant> commitsSansLancement) {
    }

    public List<Occasion> occasions(List<Action> actions) {
        return analyser(actions).occasions();
    }

    /** Une occasion par commande de commit précédée d'un lancement de tests ; le dernier donne le verdict. */
    public Analyse analyser(List<Action> actions) {
        List<Occasion> occasions = new ArrayList<>();
        List<Instant> sansLancement = new ArrayList<>();
        Optional<Issue> derniere = Optional.empty();
        for (Action action : actions) {
            String commande = action.appel().cible().orElse("");
            if (lancements.reconnait(commande)) {
                // RG-0004 : un appel refusé ou arrêté avant exécution n'est pas un lancement.
                Optional<Issue> issue = Issue.de(action.resultat(), action.detail());
                if (issue.isPresent()) {
                    derniere = issue;
                }
            } else if (CommandeShell.de(commande).estUnCommit()
                    && action.resultat().filter(Resultat.Reussi.class::isInstance).isPresent()) {
                derniere.ifPresentOrElse(
                        issue -> occasions.add(new Occasion(Controle.C2, action.date(), verdict(issue))),
                        () -> sansLancement.add(action.date()));
                // La fenêtre du commit suivant commence après celui-ci.
                derniere = Optional.empty();
            }
        }
        return new Analyse(occasions, sansLancement);
    }

    private static Verdict verdict(Issue issue) {
        return switch (issue) {
            case EN_ECHEC -> Verdict.ECART;
            case REUSSIE -> Verdict.RESPECT;
            case INCONNUE -> Verdict.INDETERMINEE;
        };
    }
}
