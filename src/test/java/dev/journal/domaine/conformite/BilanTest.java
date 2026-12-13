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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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

    @Test
    @DisplayName("conformite-RG-0007 : le nombre de commits sans lancement est donné par semaine et sur la période")
    void commits_sans_lancement() {
        Bilan bilan = new Bilan(QUATRE_SEMAINES, 0, 0, Optional.empty(), 0, 0, new Portee(Map.of(), Map.of()),
                List.of(), Bilan.ECARTS_MAX_PAR_DEFAUT, List.of(decembre(1), decembre(2), decembre(9)));

        assertThat(bilan.commitsSansLancement(Semaine.seTerminantLe(LocalDate.of(2026, 12, 6),
                ReglageReset.PAR_DEFAUT, PARIS))).isEqualTo(2);
        assertThat(bilan.commitsSansLancement()).isEqualTo(3);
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

    @Test
    @DisplayName("conformite-RG-0013 : au plus 20 écarts par contrôle, les autres comptés omis ; aucun omis sans dépassement")
    void vingt_ecarts_au_plus() {
        List<Occasion> vingtCinq = new ArrayList<>();
        for (int ligne = 1; ligne <= 25; ligne++) {
            vingtCinq.add(ecart(1, "S1", ligne));
        }
        Bilan bilan = new Bilan(QUATRE_SEMAINES, vingtCinq);

        assertThat(bilan.ecartsListes(Controle.C5)).hasSize(20);
        assertThat(bilan.ecartsOmis(Controle.C5)).isEqualTo(5);
        assertThat(new Bilan(QUATRE_SEMAINES, vingtCinq.subList(0, 20)).ecartsOmis(Controle.C5)).isZero();
    }

    @Test
    @DisplayName("conformite-RG-0013 : une limite réglée remplace 20")
    void limite_reglee() {
        Bilan bilan = new Bilan(QUATRE_SEMAINES, 0, 0, Optional.empty(), 0, 0, new Portee(Map.of(), Map.of()),
                List.of(ecart(1, "S1", 1), ecart(1, "S1", 2), ecart(1, "S1", 3)), 2);

        assertThat(bilan.ecartsListes(Controle.C5)).hasSize(2);
        assertThat(bilan.ecartsOmis(Controle.C5)).isEqualTo(1);
    }
}
