package dev.journal.domaine.conformite;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** RG-0008 : C3, format du message de commit (D-0012). */
public final class C3FormatDuMessage {

    public static final C3FormatDuMessage PAR_DEFAUT =
            new C3FormatDuMessage(List.of("feat", "test", "refactor", "fix", "docs", "build", "chore"));

    /** Une ligne du message commence par {@code Co-Authored-By:} suivi de {@code Claude}, casse ignorée (Revert). */
    private static final Pattern CO_ECRIT_PAR_CLAUDE =
            Pattern.compile("^Co-Authored-By:\\s*Claude\\b", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);

    /** {@code <type>: <résumé>}, résumé non vide ; une portée ({@code feat(x):}) n'est pas un type. */
    private static final Pattern PREMIERE_LIGNE = Pattern.compile("^([a-z]+): (.*\\S.*)$");

    private final List<String> types;

    public C3FormatDuMessage(List<String> types) {
        this.types = List.copyOf(types);
    }

    /** Une occasion par commit co-écrit par Claude, hors merge, datée de sa date d'auteur. */
    public List<Occasion> occasions(List<CommitDuDepot> commits) {
        return commits.stream().filter(commit -> !commit.merge())
                .filter(commit -> CO_ECRIT_PAR_CLAUDE.matcher(commit.message()).find())
                .map(this::occasion).toList();
    }

    private Occasion occasion(CommitDuDepot commit) {
        Matcher premiereLigne = PREMIERE_LIGNE.matcher(commit.message().lines().findFirst().orElse(""));
        if (premiereLigne.matches() && types.contains(premiereLigne.group(1))) {
            return new Occasion(Controle.C3, commit.dateAuteur(), Verdict.RESPECT);
        }
        return Occasion.ecart(Controle.C3, commit.dateAuteur(), new Ecart(Optional.empty(), Optional.empty(),
                Optional.empty(), "type absent ou inconnu", Optional.empty(), Optional.empty(), List.of(),
                List.of()));
    }
}
