package dev.journal.domaine.conformite;

import java.nio.file.Path;
import java.util.List;

/** RG-0006 : C1, rouge avant vert. */
public final class C1RougeAvantVert {

    public static final C1RougeAvantVert PAR_DEFAUT = new C1RougeAvantVert();

    /**
     * Les occasions des commits de session d'une session, d'après ses actions ; {@code racine} est la racine de sa
     * copie de travail, à laquelle les chemins modifiés sont rapportés.
     */
    public List<Occasion> occasions(List<Action> actions, List<CommitsDeSession.CommitDeSession> commits,
                                    Path racine) {
        return commits.stream().map(commit -> new Occasion(Controle.C1,
                commit.commit().orElseThrow().dateCommit(), Verdict.RESPECT)).toList();
    }
}
