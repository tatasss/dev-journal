package dev.journal.persistance.markdown;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Releve;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MarkdownReleveTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final Periode QUATRE_SEMAINES =
            Periode.seTerminantLe(LocalDate.of(2026, 12, 13), 4, ReglageReset.PAR_DEFAUT, PARIS);

    private final MarkdownReleve markdown = new MarkdownReleve();

    @Test
    @DisplayName("recadrages-RG-0011 : le fichier commence par le titre puis le mode d'emploi, avec la période, les sessions et les projets")
    void titre_puis_mode_d_emploi() {
        Releve releve = new Releve(QUATRE_SEMAINES, 12, 3,
                Optional.of(LocalDateTime.of(2026, 11, 19, 9, 30).atZone(PARIS).toInstant()), 0, 0, List.of());

        String texte = markdown.mettreEnForme(releve);

        assertThat(texte).startsWith("""
                # Relevé des recadrages — 4 semaines se terminant le 2026-12-13

                ## Mode d'emploi

                Période : du 2026-11-15 11:00 au 2026-12-13 11:00. 12 sessions, 3 projets.
                Plus ancien prompt humain trouvé : 2026-11-19 09:30.
                """);
    }

    @Test
    @DisplayName("recadrages-RG-0011 : les nombres sont groupés à la française et accordés au singulier")
    void nombres_groupes_et_accordes() {
        Periode uneSemaine = Periode.seTerminantLe(LocalDate.of(2026, 12, 13), 1, ReglageReset.PAR_DEFAUT, PARIS);

        String texte = markdown.mettreEnForme(new Releve(uneSemaine, 1200, 1, Optional.empty(), 0, 0, List.of()));

        assertThat(texte).startsWith("# Relevé des recadrages — 1 semaine se terminant le 2026-12-13\n")
                .contains("Période : du 2026-12-06 11:00 au 2026-12-13 11:00. 1 200 sessions, 1 projet.\n");
    }

    @Test
    @DisplayName("recadrages-RG-0011 : le mode d'emploi donne les lignes ignorées et les fichiers illisibles, avant l'avertissement")
    void lecture_des_sessions() {
        assertThat(markdown.mettreEnForme(new Releve(QUATRE_SEMAINES, 12, 3, Optional.empty(), 2, 0, List.of())))
                .contains("""
                        Plus ancien prompt humain trouvé : aucun.
                        Lecture : 2 lignes ignorées, aucun fichier illisible.
                        Détection heuristique""");
        assertThat(markdown.mettreEnForme(new Releve(QUATRE_SEMAINES, 12, 3, Optional.empty(), 0, 1, List.of())))
                .contains("Lecture : aucune ligne ignorée, 1 fichier illisible.\n");
        assertThat(markdown.mettreEnForme(new Releve(QUATRE_SEMAINES, 12, 3, Optional.empty(), 1, 1200, List.of())))
                .contains("Lecture : 1 ligne ignorée, 1 200 fichiers illisibles.\n");
    }

    @Test
    @DisplayName("recadrages-RG-0011 : le mode d'emploi avertit que la détection est heuristique et contient des faux positifs")
    void avertissement_heuristique() {
        String texte = markdown.mettreEnForme(new Releve(QUATRE_SEMAINES, 12, 3, Optional.empty(), 0, 0, List.of()));

        assertThat(texte).contains("Détection heuristique : faux positifs possibles, à écarter à la lecture.\n");
    }

    @Test
    @DisplayName("recadrages-RG-0011 : les sept catégories sont présentes dans l'ordre de la fiche, avec « aucun » si elles sont vides")
    void sept_categories_vides() {
        String texte = markdown.mettreEnForme(new Releve(QUATRE_SEMAINES, 0, 0, Optional.empty(), 0, 0, List.of()));

        assertThat(texte).endsWith("""
                ## Recadrages par le texte

                aucun

                ## Interruptions

                aucun

                ## Refus

                aucun

                ## Erreurs d'outils

                aucun

                ## Commandes en échec

                aucun

                ## Instructions répétées

                aucun

                ## Reverts

                aucun
                """);
    }
}
