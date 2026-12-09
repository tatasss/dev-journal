package dev.journal.domaine;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RapportHebdoTest {

    private static final Semaine SEMAINE =
            Semaine.seTerminantLe(LocalDate.of(2026, 12, 6), ReglageReset.PAR_DEFAUT, ZoneId.of("Europe/Paris"));

    @Test
    @DisplayName("RG-0009 : le rapport additionne les lignes ignorées des sessions qu'il liste")
    void lignes_ignorees_des_sessions() {
        RapportHebdo rapport = new RapportHebdo(new Projet(Path.of("dev-journal")), SEMAINE, List.of(
                avecLignesIgnorees("3f2b8c1e-0000-4000-8000-000000000001", 2),
                avecLignesIgnorees("9a0c44d2-0000-4000-8000-000000000002", 0),
                avecLignesIgnorees("c7e19b05-0000-4000-8000-000000000003", 3)));

        assertThat(rapport.lignesIgnorees()).isEqualTo(5);
    }

    private static SessionDeLaSemaine avecLignesIgnorees(String id, int lignesIgnorees) {
        return new SessionDeLaSemaine(id, 1, false, Tokens.AUCUN, new Cout.NonDisponible(), Session.idCourt(id),
                lignesIgnorees);
    }
}
