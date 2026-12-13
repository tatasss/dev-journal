package dev.journal.domaine.conformite;

import java.util.List;

/** RG-0008 : C3, format du message de commit (D-0012). */
public final class C3FormatDuMessage {

    public static final C3FormatDuMessage PAR_DEFAUT = new C3FormatDuMessage();

    /** Une occasion par commit, datée de sa date d'auteur. */
    public List<Occasion> occasions(List<CommitDuDepot> commits) {
        return commits.stream().map(commit -> new Occasion(Controle.C3, commit.dateAuteur(), Verdict.RESPECT))
                .toList();
    }
}
