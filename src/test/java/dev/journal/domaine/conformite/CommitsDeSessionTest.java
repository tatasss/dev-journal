package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.recadrages.Resultat;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CommitsDeSessionTest {

    private static final Instant DEBUT = Instant.parse("2026-12-08T09:12:00Z");
    private static final Instant FIN = Instant.parse("2026-12-08T09:12:03Z");

    private static CommitsDeSession.CommandeDeCommit commande(String id, Instant debut, Instant fin) {
        return new CommitsDeSession.CommandeDeCommit(id, debut, Optional.of(fin), Optional.of(new Resultat.Reussi()));
    }

    private static CommitDuDepot commit(String hash, Instant dateCommit) {
        return new CommitDuDepot(hash, hash.substring(0, 7), dateCommit.minusSeconds(3600), dateCommit, "feat: x",
                false, List.of());
    }

    @Test
    @DisplayName("conformite-RG-0005 : un commit daté entre le début de la commande et son résultat est son commit de session")
    void commit_dans_la_fenetre() {
        CommitDuDepot commit = commit("abc1234def", DEBUT.plusSeconds(2));

        assertThat(CommitsDeSession.apparier(List.of(commande("toolu_1", DEBUT, FIN)), List.of(commit)))
                .containsExactly(new CommitsDeSession.CommitDeSession("toolu_1", Optional.of(commit)));
    }
}
