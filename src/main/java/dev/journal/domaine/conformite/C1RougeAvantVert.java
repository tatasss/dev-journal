package dev.journal.domaine.conformite;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** RG-0006 : C1, rouge avant vert. */
public final class C1RougeAvantVert {

    public static final C1RougeAvantVert PAR_DEFAUT = new C1RougeAvantVert(LancementTests.PAR_DEFAUT);

    private final LancementTests lancements;

    public C1RougeAvantVert(LancementTests lancements) {
        this.lancements = lancements;
    }

    /**
     * Les occasions des commits de session d'une session, d'après ses actions ; {@code racine} est la racine de sa
     * copie de travail, à laquelle les chemins modifiés sont rapportés.
     */
    public List<Occasion> occasions(List<Action> actions, List<CommitsDeSession.CommitDeSession> commits,
                                    Path racine) {
        boolean lancement = actions.stream()
                .anyMatch(action -> lancements.reconnait(action.appel().cible().orElse("")));
        return commits.stream().map(commit -> {
            CommitDuDepot duDepot = commit.commit().orElseThrow();
            return lancement ? new Occasion(Controle.C1, duDepot.dateCommit(), Verdict.RESPECT)
                    : Occasion.ecart(Controle.C1, duDepot.dateCommit(), new Ecart(Optional.empty(),
                            Optional.empty(), Optional.empty(), "aucun lancement entre test et code",
                            Optional.empty(), Optional.empty(), List.of(), List.of()));
        }).toList();
    }
}
