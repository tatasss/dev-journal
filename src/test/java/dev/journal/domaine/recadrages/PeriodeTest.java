package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.ReglageReset;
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
}
