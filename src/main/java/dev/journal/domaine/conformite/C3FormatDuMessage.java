package dev.journal.domaine.conformite;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** RG-0008 : C3, format du message de commit (D-0012). */
public final class C3FormatDuMessage {

    /** Types reconnus par défaut (liste modifiable). */
    public static final List<String> TYPES = List.of("feat", "test", "refactor", "fix", "docs", "build", "chore");

    /** Types qui demandent une ligne {@code Refs:}, par défaut (liste modifiable). */
    public static final List<String> TYPES_REFS = List.of("feat", "test", "refactor", "fix");

    public static final C3FormatDuMessage PAR_DEFAUT = new C3FormatDuMessage(TYPES, TYPES_REFS);

    /** Une ligne du message commence par {@code Co-Authored-By:} suivi de {@code Claude}, casse ignorée (Revert). */
    private static final Pattern CO_ECRIT_PAR_CLAUDE =
            Pattern.compile("^Co-Authored-By:\\s*Claude\\b", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);

    /** {@code <type>: <résumé>}, résumé non vide ; une portée ({@code feat(x):}) n'est pas un type. */
    private static final Pattern PREMIERE_LIGNE = Pattern.compile("^([a-z]+): (.*\\S.*)$");

    /** Une ligne {@code Refs: } suivie d'au moins un identifiant. */
    private static final Pattern REFS = Pattern.compile("^Refs: \\S+", Pattern.MULTILINE);

    private final List<String> types;
    private final List<String> typesRefs;

    public C3FormatDuMessage(List<String> types, List<String> typesRefs) {
        this.types = List.copyOf(types);
        this.typesRefs = List.copyOf(typesRefs);
    }

    /** RG-0014 : réglages en vigueur, pour le mode d'emploi. */
    public List<String> types() {
        return types;
    }

    public List<String> typesRefs() {
        return typesRefs;
    }

    /** Une occasion par commit co-écrit par Claude, hors merge, datée de sa date d'auteur. */
    public List<Occasion> occasions(List<CommitDuDepot> commits) {
        return commits.stream().filter(commit -> !commit.merge())
                .filter(commit -> CO_ECRIT_PAR_CLAUDE.matcher(commit.message()).find())
                .map(this::occasion).toList();
    }

    private Occasion occasion(CommitDuDepot commit) {
        Matcher premiereLigne = PREMIERE_LIGNE.matcher(commit.message().lines().findFirst().orElse(""));
        if (!premiereLigne.matches() || !types.contains(premiereLigne.group(1))) {
            return ecart(commit, "type absent ou inconnu");
        }
        if (typesRefs.contains(premiereLigne.group(1)) && !REFS.matcher(commit.message()).find()) {
            return ecart(commit, "Refs absent");
        }
        return new Occasion(Controle.C3, commit.dateAuteur(), Verdict.RESPECT);
    }

    /** RG-0013 : un écart de C3 n'a pas de session ; il cite le commit. */
    private static Occasion ecart(CommitDuDepot commit, String forme) {
        Ecart.CommitCite cite = new Ecart.CommitCite(Optional.of(commit.hashCourt()),
                commit.message().lines().findFirst().orElse(""));
        return Occasion.ecart(Controle.C3, commit.dateAuteur(), new Ecart(Optional.empty(), Optional.empty(),
                Optional.empty(), forme, Optional.empty(), Optional.of(cite), List.of(), List.of()));
    }
}
