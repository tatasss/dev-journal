package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.Commit;
import dev.journal.domaine.CommitDetaille;
import java.time.Instant;
import java.util.List;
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

    private static CommitDetaille commit(String hash, String message) {
        return new CommitDetaille(new Commit(hash.substring(0, 7), Instant.parse("2026-12-08T09:00:00Z"),
                message.lines().findFirst().orElse(""), false), hash, message);
    }
}
