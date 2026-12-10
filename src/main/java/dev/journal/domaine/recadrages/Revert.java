package dev.journal.domaine.recadrages;

import dev.journal.domaine.CommitDetaille;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** RG-0008 : un commit qui en annule d'autres, d'après la mention que produit {@code git revert}. */
public record Revert(CommitDetaille commit) {

    private static final Pattern MENTION = Pattern.compile("This reverts commit ([0-9a-f]{7,40})");

    /** Le revert que forme ce commit, s'il contient la mention d'annulation ; {@code depot} : tous ses commits. */
    public static Optional<Revert> de(CommitDetaille commit, List<CommitDetaille> depot) {
        return MENTION.matcher(commit.message()).find() ? Optional.of(new Revert(commit)) : Optional.empty();
    }
}
