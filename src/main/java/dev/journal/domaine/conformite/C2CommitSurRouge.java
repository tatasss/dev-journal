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

    /** RG-0014 : réglage en vigueur, pour le mode d'emploi. */
    public LancementTests lancements() {
        return lancements;
    }

    /** Les occasions de C2 et les dates des commandes de commit réussies sans lancement de tests avant elles (Q6). */
    public record Analyse(List<Occasion> occasions, List<Instant> commitsSansLancement) {
    }

    public List<Occasion> occasions(List<Action> actions) {
        return analyser(actions).occasions();
    }

    /**
     * Une occasion par commande de commit précédée d'un lancement de tests ; le dernier donne le verdict. Une
     * commande qui lance les tests et commite ({@code mvnw test && git commit}) est un lancement puis un commit
     * (conformite-TECH-03, option (a) choisie par l'utilisateur).
     */
    public Analyse analyser(List<Action> actions) {
        List<Occasion> occasions = new ArrayList<>();
        List<Instant> sansLancement = new ArrayList<>();
        Optional<Ecart.LancementCite> dernier = Optional.empty();
        for (Action action : actions) {
            String commande = action.commande().orElse("");
            if (lancements.reconnait(commande)) {
                Optional<Ecart.LancementCite> lancement = lancement(action, commande);
                dernier = lancement.isPresent() ? lancement : dernier;
            }
            if (CommandeShell.de(commande).estUnCommit()
                    && action.resultat().filter(Resultat.Reussi.class::isInstance).isPresent()) {
                dernier.ifPresentOrElse(lancement -> occasions.add(occasion(action, commande, lancement)),
                        () -> sansLancement.add(action.date()));
                // La fenêtre du commit suivant commence après celui-ci.
                dernier = Optional.empty();
            }
        }
        return new Analyse(occasions, sansLancement);
    }

    /** RG-0004 : un appel refusé ou arrêté avant exécution n'est pas un lancement. */
    private static Optional<Ecart.LancementCite> lancement(Action action, String commande) {
        return Issue.de(action.resultat(), action.detail())
                .map(issue -> new Ecart.LancementCite(commande, issue, action.appel().position()));
    }

    /** RG-0013 : l'écart cite la commande de commit et le dernier lancement, avec son issue. */
    private static Occasion occasion(Action commit, String commande, Ecart.LancementCite lancement) {
        return switch (lancement.issue()) {
            case EN_ECHEC -> Occasion.ecart(Controle.C2, commit.date(),
                    new Ecart(Optional.empty(), Optional.empty(), Optional.of(commit.appel().position()), "",
                            Optional.of(commande), Optional.empty(), List.of(), List.of(lancement)));
            case REUSSIE -> new Occasion(Controle.C2, commit.date(), Verdict.RESPECT);
            case INCONNUE -> new Occasion(Controle.C2, commit.date(), Verdict.INDETERMINEE);
        };
    }
}
