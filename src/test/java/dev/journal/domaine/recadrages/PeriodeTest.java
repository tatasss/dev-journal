package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PeriodeTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    private static ZonedDateTime paris(int annee, int mois, int jour, int heure, int minute) {
        return LocalDateTime.of(annee, mois, jour, heure, minute).atZone(PARIS);
    }

    @Test
    @DisplayName("recadrages-RG-0001 : 4 semaines se terminant le 13 décembre 2026 commencent le 15 novembre à 11:00")
    void debut_de_quatre_semaines() {
        Periode periode = Periode.seTerminantLe(LocalDate.of(2026, 12, 13), 4, ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(periode.debut()).isEqualTo(paris(2026, 11, 15, 11, 0));
        assertThat(periode.fin()).isEqualTo(paris(2026, 12, 13, 11, 0));
    }

    @Test
    @DisplayName("recadrages-RG-0001 : une période d'une semaine est la semaine elle-même")
    void une_seule_semaine() {
        Periode periode = Periode.seTerminantLe(LocalDate.of(2026, 12, 13), 1, ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(periode.debut()).isEqualTo(paris(2026, 12, 6, 11, 0));
        assertThat(periode.fin()).isEqualTo(paris(2026, 12, 13, 11, 0));
    }

    @Test
    @DisplayName("recadrages-RG-0001 : une période qui traverse le passage à l'heure d'hiver commence à 11:00 heure locale")
    void changement_d_heure() {
        // Passage à l'heure d'hiver le dimanche 25 octobre 2026 : la période dure 4 × 168 h + 1 h.
        Periode periode = Periode.seTerminantLe(LocalDate.of(2026, 11, 8), 4, ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(periode.debut()).isEqualTo(paris(2026, 10, 11, 11, 0));
    }

    @Test
    @DisplayName("recadrages-RG-0001 : le début de la période en fait partie, sa fin non")
    void bornes_incluse_et_exclue() {
        Periode periode = Periode.seTerminantLe(LocalDate.of(2026, 12, 13), 4, ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(periode.contient(paris(2026, 11, 15, 11, 0).toInstant())).isTrue();
        assertThat(periode.contient(paris(2026, 12, 13, 11, 0).toInstant())).isFalse();
        assertThat(periode.contient(paris(2026, 11, 15, 10, 59).toInstant())).isFalse();
    }

    @Test
    @DisplayName("recadrages-RG-0001 : la semaine d'un instant de la période est celle qui le contient")
    void semaine_d_un_instant() {
        Periode periode = Periode.seTerminantLe(LocalDate.of(2026, 12, 13), 4, ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(periode.semaineDe(paris(2026, 11, 22, 11, 0).toInstant()))
                .hasValue(Semaine.seTerminantLe(LocalDate.of(2026, 11, 29), ReglageReset.PAR_DEFAUT, PARIS));
        assertThat(periode.semaineDe(paris(2026, 12, 13, 10, 59).toInstant()))
                .hasValue(Semaine.seTerminantLe(LocalDate.of(2026, 12, 13), ReglageReset.PAR_DEFAUT, PARIS));
        assertThat(periode.semaineDe(paris(2026, 12, 13, 11, 0).toInstant())).isEmpty();
    }
}
