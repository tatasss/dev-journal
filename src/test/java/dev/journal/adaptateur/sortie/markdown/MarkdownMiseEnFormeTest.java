package dev.journal.adaptateur.sortie.markdown;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.Projet;
import dev.journal.domaine.RapportHebdo;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MarkdownMiseEnFormeTest {

    private final MarkdownMiseEnForme miseEnForme = new MarkdownMiseEnForme();

    @Test
    @DisplayName("RG-0001 : la période du rapport est écrite en français, du dimanche de début au dimanche de fin")
    void periode_en_francais() {
        Semaine semaine = Semaine.seTerminantLe(LocalDate.of(2026, 12, 6), ReglageReset.PAR_DEFAUT, ZoneId.of("Europe/Paris"));

        String texte = miseEnForme.mettreEnForme(new RapportHebdo(new Projet(Path.of("dev-journal")), semaine));

        assertThat(texte).contains("du dimanche 29 novembre 2026 à 11:00 au dimanche 6 décembre 2026 à 11:00");
    }
}
