package dev.journal.domaine.conformite;

import java.util.List;
import java.util.regex.Pattern;

/** RG-0008 : C3, format du message de commit (D-0012). */
public final class C3FormatDuMessage {

    public static final C3FormatDuMessage PAR_DEFAUT = new C3FormatDuMessage();

    /** Une ligne du message commence par {@code Co-Authored-By:} suivi de {@code Claude}, casse ignorée (Revert). */
    private static final Pattern CO_ECRIT_PAR_CLAUDE =
            Pattern.compile("^Co-Authored-By:\\s*Claude\\b", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);

    /** Une occasion par commit co-écrit par Claude, datée de sa date d'auteur. */
    public List<Occasion> occasions(List<CommitDuDepot> commits) {
        return commits.stream().filter(commit -> !commit.merge())
                .filter(commit -> CO_ECRIT_PAR_CLAUDE.matcher(commit.message()).find())
                .map(commit -> new Occasion(Controle.C3, commit.dateAuteur(), Verdict.RESPECT)).toList();
    }
}
