package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.recadrages.Resultat;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class IssueTest {

    @Test
    @DisplayName("conformite-RG-0004 : un code de sortie non nul donne « en échec »")
    void code_non_nul() {
        assertThat(Issue.de(Optional.of(new Resultat.EchecCommande(1, Optional.empty())), DetailAppel.AUCUN))
                .contains(Issue.EN_ECHEC);
    }

    @Test
    @DisplayName("conformite-RG-0004 : le code 0 avec un échec caché donne « en échec » ; sans échec caché, « réussie »")
    void code_zero() {
        Optional<Resultat> reussi = Optional.of(new Resultat.Reussi());

        assertThat(Issue.de(reussi, DetailAppel.AUCUN.avecEchecCache())).contains(Issue.EN_ECHEC);
        assertThat(Issue.de(reussi, DetailAppel.AUCUN)).contains(Issue.REUSSIE);
    }
}
