package dev.journal.domaine;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SemaineTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    private static ZonedDateTime paris(int annee, int mois, int jour, int heure, int minute) {
        return LocalDateTime.of(annee, mois, jour, heure, minute).atZone(PARIS);
    }

    @Test
    @DisplayName("RG-0001 : la semaine se terminant le 6 décembre 2026 va du 29 novembre 11:00 au 6 décembre 11:00")
    void bornes_de_la_semaine_designee_par_sa_date_de_fin() {
        Semaine semaine = Semaine.seTerminantLe(LocalDate.of(2026, 12, 6), ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(semaine.debut()).isEqualTo(paris(2026, 11, 29, 11, 0));
        assertThat(semaine.fin()).isEqualTo(paris(2026, 12, 6, 11, 0));
    }

    @Test
    @DisplayName("RG-0001 : un instant à 11:00:00 pile le dimanche de début appartient à la semaine")
    void le_debut_est_inclus() {
        Semaine semaine = Semaine.seTerminantLe(LocalDate.of(2026, 12, 6), ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(semaine.contient(paris(2026, 11, 29, 11, 0).toInstant())).isTrue();
    }

    @Test
    @DisplayName("RG-0001 : un instant à 11:00:00 pile le dimanche de fin n'appartient pas à la semaine")
    void la_fin_est_exclue() {
        Semaine semaine = Semaine.seTerminantLe(LocalDate.of(2026, 12, 6), ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(semaine.contient(paris(2026, 12, 6, 11, 0).toInstant())).isFalse();
    }

    @Test
    @DisplayName("RG-0001 : le mercredi 9 décembre 2026 à 15:00, la dernière semaine complète se termine le 6 décembre")
    void derniere_semaine_complete_un_mercredi() {
        Semaine semaine = Semaine.derniereComplete(paris(2026, 12, 9, 15, 0).toInstant(), ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(semaine.fin()).isEqualTo(paris(2026, 12, 6, 11, 0));
    }

    @Test
    @DisplayName("RG-0001 : le dimanche 6 décembre 2026 à 11:00 pile, la dernière semaine complète se termine ce jour-là")
    void derniere_semaine_complete_a_l_heure_du_reset() {
        Semaine semaine = Semaine.derniereComplete(paris(2026, 12, 6, 11, 0).toInstant(), ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(semaine.fin()).isEqualTo(paris(2026, 12, 6, 11, 0));
    }

    @Test
    @DisplayName("RG-0001 : le dimanche 6 décembre 2026 à 10:59, la dernière semaine complète se termine le 29 novembre")
    void derniere_semaine_complete_juste_avant_le_reset() {
        Semaine semaine = Semaine.derniereComplete(paris(2026, 12, 6, 10, 59).toInstant(), ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(semaine.fin()).isEqualTo(paris(2026, 11, 29, 11, 0));
    }

    @Test
    @DisplayName("RG-0001 : une semaine contenant le passage à l'heure d'hiver (25 octobre 2026) dure 169 h")
    void semaine_du_passage_a_l_heure_d_hiver() {
        Semaine semaine = Semaine.seTerminantLe(LocalDate.of(2026, 10, 25), ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(semaine.duree()).isEqualTo(Duration.ofHours(169));
    }

    @Test
    @DisplayName("RG-0001 : une semaine contenant le passage à l'heure d'été (29 mars 2026) dure 167 h")
    void semaine_du_passage_a_l_heure_d_ete() {
        Semaine semaine = Semaine.seTerminantLe(LocalDate.of(2026, 3, 29), ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(semaine.duree()).isEqualTo(Duration.ofHours(167));
    }

    @Test
    @DisplayName("RG-0001 : avec un reset réglé le lundi à 09:00, la semaine va du lundi 09:00 au lundi suivant 09:00")
    void reset_regle_sur_un_autre_jour_et_une_autre_heure() {
        ReglageReset lundiNeufHeures = new ReglageReset(DayOfWeek.MONDAY, LocalTime.of(9, 0));

        Semaine semaine = Semaine.derniereComplete(paris(2026, 12, 9, 15, 0).toInstant(), lundiNeufHeures, PARIS);

        assertThat(semaine.debut()).isEqualTo(paris(2026, 11, 30, 9, 0));
        assertThat(semaine.fin()).isEqualTo(paris(2026, 12, 7, 9, 0));
    }

    @Test
    @DisplayName("RG-0001 (Q7) : le mercredi 9 décembre 2026 désigne la semaine se terminant le dimanche 13 décembre")
    void un_mercredi_designe_la_semaine_qui_le_contient() {
        Semaine semaine = Semaine.designeePar(LocalDate.of(2026, 12, 9), ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(semaine.fin()).isEqualTo(paris(2026, 12, 13, 11, 0));
    }

    @Test
    @DisplayName("RG-0001 (Q7) : le dimanche 6 décembre 2026 désigne la semaine se terminant ce jour-là")
    void le_jour_du_reset_designe_la_semaine_qui_se_termine() {
        Semaine semaine = Semaine.designeePar(LocalDate.of(2026, 12, 6), ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(semaine.fin()).isEqualTo(paris(2026, 12, 6, 11, 0));
    }

    @Test
    @DisplayName("RG-0001 (Q7) : avec un reset le lundi à 09:00, le dimanche 6 décembre 2026 désigne la semaine se terminant le lundi 7 décembre")
    void la_date_designe_la_semaine_selon_le_jour_du_reset() {
        ReglageReset lundiNeufHeures = new ReglageReset(DayOfWeek.MONDAY, LocalTime.of(9, 0));

        Semaine semaine = Semaine.designeePar(LocalDate.of(2026, 12, 6), lundiNeufHeures, PARIS);

        assertThat(semaine.fin()).isEqualTo(paris(2026, 12, 7, 9, 0));
    }
}
