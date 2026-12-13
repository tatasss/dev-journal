package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ActionsTest {

    private static final Instant DIX_HEURES = Instant.parse("2026-12-10T09:00:00Z");

    private static Echange.AppelOutil appel(String fichier, int ligne, String idEntree, String idAppel) {
        return new Echange.AppelOutil(DIX_HEURES, Optional.of(idEntree), new Position(Path.of(fichier), ligne), idAppel,
                "Bash", "git add -A");
    }

    private static Echange.ResultatOutil resultat(String fichier, int ligne, String idEntree, String idAppel) {
        return new Echange.ResultatOutil(DIX_HEURES.plusSeconds(1), Optional.of(idEntree),
                new Position(Path.of(fichier), ligne), idAppel, new Resultat.Reussi());
    }

    @Test
    @DisplayName("conformite-RG-0012 : un appel recopié d'une autre session n'est pas une action de celle qui recopie ; il reste une action de sa session d'origine, avec sa position")
    void appel_recopie() {
        JournalConformite a = new JournalConformite(new JournalSession("A", Optional.empty(),
                List.of(appel("a.jsonl", 3, "u-1", "toolu_1"), resultat("a.jsonl", 4, "u-2", "toolu_1")), Set.of(), 0));
        JournalConformite b = new JournalConformite(new JournalSession("B", Optional.empty(),
                List.of(appel("b.jsonl", 7, "u-1", "toolu_1"), resultat("b.jsonl", 8, "u-2", "toolu_1")),
                Set.of("A"), 0));

        Actions actions = Actions.de(List.of(a, b));

        assertThat(actions.de(b)).isEmpty();
        assertThat(actions.de(a)).singleElement().satisfies(action -> {
            assertThat(action.appel().id()).isEqualTo("toolu_1");
            assertThat(action.appel().position()).isEqualTo(new Position(Path.of("a.jsonl"), 3));
            assertThat(action.resultat()).contains(new Resultat.Reussi());
        });
    }

    @Test
    @DisplayName("conformite-RG-0012 : un même id d'appel sous deux ids d'entrée différents ne donne qu'une action, dans la session de la première entrée")
    void meme_appel_sous_deux_entrees() {
        JournalConformite a = new JournalConformite(new JournalSession("A", Optional.empty(),
                List.of(appel("a.jsonl", 3, "u-1", "toolu_1")), Set.of(), 0));
        JournalConformite b = new JournalConformite(new JournalSession("B", Optional.empty(),
                List.of(appel("b.jsonl", 3, "u-9", "toolu_1")), Set.of(), 0));

        Actions actions = Actions.de(List.of(a, b));

        assertThat(actions.de(a)).hasSize(1);
        assertThat(actions.de(b)).isEmpty();
    }
}
