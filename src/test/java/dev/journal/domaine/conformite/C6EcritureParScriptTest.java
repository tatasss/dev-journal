package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class C6EcritureParScriptTest {

    private static final Instant DIX_HEURES = Instant.parse("2026-12-10T09:00:00Z");

    private static Action appel(String outil, String cible, Resultat resultat) {
        return new Action("S1", new Echange.AppelOutil(DIX_HEURES, Optional.empty(),
                new Position(Path.of("s.jsonl"), 3), "toolu_1", outil, cible), Optional.of(resultat),
                Optional.of(DIX_HEURES.plusSeconds(1)), DetailAppel.AUCUN);
    }

    @Test
    @DisplayName("conformite-RG-0011 : chaque appel Edit ou Write est une occasion respectée, réussi ou non")
    void edit_et_write() {
        List<Action> actions = List.of(appel("Edit", "docs/a.md", new Resultat.Reussi()),
                appel("Write", "docs/b.md", new Resultat.Erreur("x")),
                appel("Edit", "docs/c.md", new Resultat.Refus(Resultat.Origine.HOOK, Optional.of("h"),
                        Optional.empty(), Optional.empty())));

        assertThat(C6EcritureParScript.PAR_DEFAUT.occasions(actions)).extracting(Occasion::verdict)
                .containsExactly(Verdict.RESPECT, Verdict.RESPECT, Verdict.RESPECT);
    }
}
