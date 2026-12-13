package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Position;
import java.nio.file.Path;
import java.util.Optional;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BilanTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final Periode QUATRE_SEMAINES =
            Periode.seTerminantLe(LocalDate.of(2026, 12, 13), 4, ReglageReset.PAR_DEFAUT, PARIS);

    private static Instant decembre(int jour) {
        return LocalDateTime.of(2026, 12, jour, 10, 0).atZone(PARIS).toInstant();
    }

    @Test
    @DisplayName("conformite-RG-0003 : les comptes de la période sont la somme de ceux des semaines")
    void periode_somme_des_semaines() {
        Bilan bilan = new Bilan(QUATRE_SEMAINES, List.of(
                new Occasion(Controle.C2, decembre(1), Verdict.ECART),
                new Occasion(Controle.C2, decembre(2), Verdict.RESPECT),
                new Occasion(Controle.C2, decembre(8), Verdict.INDETERMINEE),
                new Occasion(Controle.C2, decembre(9), Verdict.RESPECT),
                new Occasion(Controle.C5, decembre(9), Verdict.ECART)));

        assertThat(bilan.taux(Controle.C2, Semaine.seTerminantLe(LocalDate.of(2026, 12, 6), ReglageReset.PAR_DEFAUT,
                PARIS))).isEqualTo(new Taux(2, 1, 0));
        assertThat(bilan.taux(Controle.C2)).isEqualTo(new Taux(4, 1, 1));
    }

    private static Occasion ecart(int jour, String session, int ligne) {
        Ecart ecart = Ecart.surCommande(new Position(Path.of(session + ".jsonl"), ligne), "", "git add -A")
                .dans(Optional.empty(), new Ecart.SessionCitee(session, "titre"));
        return Occasion.ecart(Controle.C5, decembre(jour), ecart);
    }

    @Test
    @DisplayName("conformite-RG-0013 : les écarts d'un contrôle sont listés du plus récent au plus ancien ; à date égale, par session puis par ligne")
    void ordre_des_ecarts() {
        Bilan bilan = new Bilan(QUATRE_SEMAINES, List.of(ecart(1, "S2", 5), ecart(9, "S1", 3), ecart(1, "S1", 9),
                ecart(1, "S1", 4), new Occasion(Controle.C5, decembre(10), Verdict.RESPECT)));

        assertThat(bilan.ecarts(Controle.C5)).extracting(occasion -> occasion.ecart().orElseThrow().position()
                .orElseThrow()).extracting(position -> position.fichier().toString() + ":" + position.ligne())
                .containsExactly("S1.jsonl:3", "S1.jsonl:4", "S1.jsonl:9", "S2.jsonl:5");
    }
}
