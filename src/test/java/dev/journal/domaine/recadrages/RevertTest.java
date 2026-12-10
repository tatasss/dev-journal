package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.Commit;
import dev.journal.domaine.CommitDetaille;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RevertTest {

    private static final String HASH_ANNULE = "3f2a9c41d07b8e65a1c2d3e4f5a6b7c8d9e0f1a2";

    @Test
    @DisplayName("recadrages-RG-0008 : un message contenant This reverts commit <hash> est un revert")
    void mention_d_annulation() {
        CommitDetaille revert = commit("9b8c7d6e5f4a3b2c1d0e9f8a7b6c5d4e3f2a1b0c",
                "Revert \"feat: cache des sessions\"\n\nThis reverts commit " + HASH_ANNULE + ".");

        assertThat(Revert.de(revert, List.of(revert))).isPresent();
    }

    @Test
    @DisplayName("recadrages-RG-0008 : un hash abrégé (7 caractères) dans la mention est reconnu")
    void hash_abrege() {
        CommitDetaille revert = commit("9b8c7d6e5f4a3b2c1d0e9f8a7b6c5d4e3f2a1b0c",
                "Annule le cache\n\nThis reverts commit 3f2a9c4.");

        assertThat(Revert.de(revert, List.of(revert))).isPresent();
    }

    @Test
    @DisplayName("recadrages-RG-0008 : un message sans cette mention n'est pas un revert, même s'il commence par « Revert »")
    void sans_mention() {
        CommitDetaille revert = commit("9b8c7d6e5f4a3b2c1d0e9f8a7b6c5d4e3f2a1b0c",
                "Revert \"feat: cache des sessions\"\n\nAnnulé à la main.");

        assertThat(Revert.de(revert, List.of(revert))).isEmpty();
    }

    @Test
    @DisplayName("recadrages-RG-0008 : le commit annulé est trouvé par préfixe de hash parmi les commits du dépôt, toutes branches")
    void commit_annule_par_prefixe() {
        CommitDetaille annule = commit(HASH_ANNULE, "feat: cache des sessions");
        CommitDetaille autre = commit("1111111111111111111111111111111111111111", "docs: README");
        CommitDetaille revert = commit("9b8c7d6e5f4a3b2c1d0e9f8a7b6c5d4e3f2a1b0c",
                "Annule le cache\n\nThis reverts commit 3f2a9c4.");

        assertThat(Revert.de(revert, List.of(autre, annule, revert))).hasValueSatisfying(trouve ->
                assertThat(trouve.annules()).extracting(Revert.Annule::commit).containsExactly(Optional.of(annule)));
    }

    @Test
    @DisplayName("recadrages-RG-0008 : un revert qui cite plusieurs commits les liste tous, en une seule occurrence")
    void plusieurs_commits_cites() {
        CommitDetaille premier = commit(HASH_ANNULE, "feat: cache des sessions");
        CommitDetaille second = commit("2222222222222222222222222222222222222222", "feat: cache des rapports");
        CommitDetaille revert = commit("9b8c7d6e5f4a3b2c1d0e9f8a7b6c5d4e3f2a1b0c",
                "Annule les caches\n\nThis reverts commit 3f2a9c4.\nThis reverts commit 2222222.");

        assertThat(Revert.de(revert, List.of(premier, second, revert))).hasValueSatisfying(trouve ->
                assertThat(trouve.annules()).extracting(Revert.Annule::commit)
                        .containsExactly(Optional.of(premier), Optional.of(second)));
    }

    @Test
    @DisplayName("recadrages-RG-0008 : le commit annulé est co-écrit par Claude quand une de ses lignes commence par Co-Authored-By: suivi de Claude, sans tenir compte de la casse")
    void co_ecrit_par_claude() {
        CommitDetaille annule = commit(HASH_ANNULE,
                "feat: cache des sessions\n\nCorps.\n\nco-authored-by: claude Opus 5.5 <noreply@anthropic.com>");

        assertThat(new Revert.Annule("3f2a9c4", Optional.of(annule)).coEcritParClaude()).isTrue();
    }

    @Test
    @DisplayName("recadrages-RG-0008 : une mention Co-Authored-By d'une autre personne n'en fait pas un travail co-écrit par Claude")
    void autre_co_auteur() {
        CommitDetaille annule = commit(HASH_ANNULE,
                "feat: cache des sessions\n\nCo-Authored-By: Claudette Martin <c.martin@example.invalid>\n"
                        + "Revu avec Co-Authored-By: Claude en tête de ligne ? non.");

        assertThat(new Revert.Annule("3f2a9c4", Optional.of(annule)).coEcritParClaude()).isFalse();
    }

    private static CommitDetaille commit(String hash, String message) {
        return new CommitDetaille(new Commit(hash.substring(0, 7), Instant.parse("2026-12-08T09:00:00Z"),
                message.lines().findFirst().orElse(""), false), hash, message);
    }
}
