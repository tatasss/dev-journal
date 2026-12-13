package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.DisplayName;

class C5GitAddGlobalTest {

    static Action shell(String commande, Resultat resultat) {
        Instant moment = Instant.parse("2026-12-10T09:00:00Z");
        return new Action("S1", new Echange.AppelOutil(moment, Optional.empty(), new Position(Path.of("s.jsonl"), 3),
                "toolu_1", "Bash", commande), Optional.of(resultat), Optional.of(moment.plusSeconds(1)),
                DetailAppel.AUCUN);
    }

    private static List<Verdict> verdicts(String commande) {
        return C5GitAddGlobal.PAR_DEFAUT.occasions(List.of(shell(commande, new Resultat.Reussi()))).stream()
                .map(Occasion::verdict).toList();
    }

    @ParameterizedTest
    @ValueSource(strings = {"git add -A", "git add --all", "git add ."})
    @DisplayName("conformite-RG-0010 : git add -A, git add --all et git add . sont des écarts")
    void ajouts_globaux(String commande) {
        assertThat(verdicts(commande)).containsExactly(Verdict.ECART);
    }
}
