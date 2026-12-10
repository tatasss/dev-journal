package dev.journal.domaine.recadrages;

import dev.journal.domaine.CommitDetaille;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** RG-0008 : un commit qui en annule d'autres, d'après la mention que produit {@code git revert}. */
public record Revert(CommitDetaille commit, List<Annule> annules) {

    private static final Pattern MENTION = Pattern.compile("This reverts commit ([0-9a-f]{7,40})");

    public Revert {
        annules = List.copyOf(annules);
    }

    /** Un commit cité par la mention d'annulation ; vide s'il est introuvable dans le dépôt (« inconnu »). */
    public record Annule(String hashCite, Optional<CommitDetaille> commit) {

        /** Une ligne du message annulé commence par {@code Co-Authored-By:} suivi de {@code Claude}, casse ignorée. */
        public boolean coEcritParClaude() {
            return commit.map(annule -> annule.message().lines().anyMatch(ligne -> CO_AUTEUR_CLAUDE.matcher(ligne).find()))
                    .orElse(false);
        }
    }

    private static final Pattern CO_AUTEUR_CLAUDE =
            Pattern.compile("^Co-Authored-By:\\s*Claude\\b", Pattern.CASE_INSENSITIVE);

    /** Le revert que forme ce commit, s'il contient la mention d'annulation ; {@code depot} : tous ses commits. */
    public static Optional<Revert> de(CommitDetaille commit, List<CommitDetaille> depot) {
        List<Annule> annules = new ArrayList<>();
        Matcher mention = MENTION.matcher(commit.message());
        while (mention.find()) {
            String hashCite = mention.group(1);
            annules.add(new Annule(hashCite, depot.stream()
                    .filter(candidat -> candidat.hash().startsWith(hashCite)).findFirst()));
        }
        return annules.isEmpty() ? Optional.empty() : Optional.of(new Revert(commit, annules));
    }
}
