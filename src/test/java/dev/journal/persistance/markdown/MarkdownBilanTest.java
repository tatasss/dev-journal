package dev.journal.persistance.markdown;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.conformite.Bilan;
import dev.journal.domaine.recadrages.Periode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MarkdownBilanTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final Periode QUATRE_SEMAINES =
            Periode.seTerminantLe(LocalDate.of(2026, 12, 13), 4, ReglageReset.PAR_DEFAUT, PARIS);

    private final MarkdownBilan markdown = new MarkdownBilan();

    @Test
    @DisplayName("conformite-RG-0014 : le titre, puis le mode d'emploi, puis le tableau de synthèse, puis une section par contrôle de C1 à C6")
    void ordre_des_parties() {
        String texte = markdown.mettreEnForme(new Bilan(QUATRE_SEMAINES, List.of()));

        assertThat(texte).startsWith("# Bilan de conformité — 4 semaines se terminant le 2026-12-13\n");
        assertThat(texte.lines().filter(ligne -> ligne.startsWith("## ")).toList()).containsExactly(
                "## Mode d'emploi", "## Synthèse", "## C1 rouge avant vert", "## C2 pas de commit sur un rouge",
                "## C3 format du message de commit", "## C4 pas de commit sur la branche principale",
                "## C5 pas de git add global", "## C6 pas de fichier modifié par script");
    }
}
