package dev.journal.adaptateur.sortie.markdown;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.Commit;
import dev.journal.domaine.Cout;
import dev.journal.domaine.Projet;
import dev.journal.domaine.RapportHebdo;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import dev.journal.domaine.Session;
import dev.journal.domaine.SessionDeLaSemaine;
import dev.journal.domaine.Tokens;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MarkdownMiseEnFormeTest {

    private static final Semaine SEMAINE =
            Semaine.seTerminantLe(LocalDate.of(2026, 12, 6), ReglageReset.PAR_DEFAUT, ZoneId.of("Europe/Paris"));
    private static final Projet PROJET = new Projet(Path.of("dev-journal"));
    /** Tokens d'une session qui n'en a consommé aucun dans la semaine (RG-0005). */
    private static final String TOKENS_A_ZERO =
            " — tokens : 0 en entrée, 0 en sortie, 0 lus du cache, 0 écrits dans le cache";
    /** Fin de ligne d'une session sans tokens dans la semaine (RG-0005) ni coût enregistré (RG-0006). */
    private static final String SANS_TOKENS = TOKENS_A_ZERO + " — coût : non disponible";

    private final MarkdownMiseEnForme miseEnForme = new MarkdownMiseEnForme();

    @Test
    @DisplayName("RG-0001 : la période du rapport est écrite en français, du dimanche de début au dimanche de fin")
    void periode_en_francais() {
        Semaine semaine = Semaine.seTerminantLe(LocalDate.of(2026, 12, 6), ReglageReset.PAR_DEFAUT, ZoneId.of("Europe/Paris"));

        String texte = miseEnForme.mettreEnForme(new RapportHebdo(new Projet(Path.of("dev-journal")), semaine));

        assertThat(texte).contains("du dimanche 29 novembre 2026 à 11:00 au dimanche 6 décembre 2026 à 11:00");
    }

    @Test
    @DisplayName("RG-0003 : une ligne par session, identifiant court et nombre de prompts, sous le nombre de sessions")
    void une_ligne_par_session() {
        String texte = mettreEnForme(
                new SessionDeLaSemaine("3f2b8c1e-0000-4000-8000-000000000001", 3, false),
                new SessionDeLaSemaine("9a0c44d2-0000-4000-8000-000000000002", 2, false));

        assertThat(texte).contains("""
                ## Sessions (2)

                - 3f2b8c1e : 3 prompts humains%1$s
                - 9a0c44d2 : 2 prompts humains%1$s
                """.formatted(SANS_TOKENS));
    }

    @Test
    @DisplayName("RG-0003 : au singulier, la ligne indique « 1 prompt humain »")
    void un_seul_prompt() {
        assertThat(mettreEnForme(new SessionDeLaSemaine("3f2b8c1e-0000-4000-8000-000000000001", 1, false)))
                .contains("- 3f2b8c1e : 1 prompt humain" + SANS_TOKENS + "\n");
    }

    @Test
    @DisplayName("RG-0003 : une session à cheval est signalée « à cheval »")
    void session_a_cheval() {
        assertThat(mettreEnForme(new SessionDeLaSemaine("3f2b8c1e-0000-4000-8000-000000000001", 2, true)))
                .contains("- 3f2b8c1e : 2 prompts humains, à cheval" + SANS_TOKENS + "\n");
    }

    @Test
    @DisplayName("RG-0003 : une semaine sans session l'indique")
    void aucune_session() {
        assertThat(mettreEnForme()).contains("""
                ## Sessions (0)

                Aucune session cette semaine.
                """);
    }

    @Test
    @DisplayName("RG-0005 : la ligne d'une session donne ses quatre totaux de tokens")
    void tokens_d_une_session() {
        assertThat(mettreEnForme(new SessionDeLaSemaine("3f2b8c1e-0000-4000-8000-000000000001", 3, true,
                new Tokens(1_200, 500, 8_000, 2_000))))
                .contains("- 3f2b8c1e : 3 prompts humains, à cheval — tokens : 1 200 en entrée, 500 en sortie, "
                        + "8 000 lus du cache, 2 000 écrits dans le cache — coût : non disponible\n");
    }

    @Test
    @DisplayName("RG-0006 : la ligne d'une session finit par son coût, arrondi au centime, ou la raison de son absence")
    void cout_d_une_session() {
        String texte = mettreEnForme(
                new SessionDeLaSemaine("3f2b8c1e-0000-4000-8000-000000000001", 1, false, Tokens.AUCUN,
                        new Cout.Connu(new BigDecimal("1.625"))),
                new SessionDeLaSemaine("9a0c44d2-0000-4000-8000-000000000002", 1, false, Tokens.AUCUN,
                        new Cout.NonDisponible()),
                new SessionDeLaSemaine("c7e19b05-0000-4000-8000-000000000003", 1, true, Tokens.AUCUN,
                        new Cout.NonRepartissable()));

        assertThat(texte)
                .contains("- 3f2b8c1e : 1 prompt humain" + TOKENS_A_ZERO + " — coût : 1,63 $\n")
                .contains("- 9a0c44d2 : 1 prompt humain" + TOKENS_A_ZERO + " — coût : non disponible\n")
                .contains("- c7e19b05 : 1 prompt humain, à cheval" + TOKENS_A_ZERO + " — coût : non répartissable\n");
    }

    @Test
    @DisplayName("RG-0006 : le total de la semaine dit sur combien de sessions il porte et qu'il est indicatif")
    void cout_de_la_semaine() {
        String quatreSurCinq = mettreEnForme(
                avecCout("1.00"), avecCout("2.00"), avecCout("0.50"), avecCout("0.50"),
                new SessionDeLaSemaine("e5a0f7d1-0000-4000-8000-000000000005", 1, false));
        String aucunSurUn = mettreEnForme(new SessionDeLaSemaine("c7e19b05-0000-4000-8000-000000000003", 2, true,
                Tokens.AUCUN, new Cout.NonRepartissable()));
        String unSurUn = mettreEnForme(avecCout("1.63"));

        assertThat(quatreSurCinq).contains("""
                ## Coût indicatif de la semaine

                4,00 $, calculé sur 4 sessions sur 5 (équivalent tarif API, pas une dépense réelle)
                """);
        assertThat(aucunSurUn).contains("""
                ## Coût indicatif de la semaine

                non disponible, calculé sur 0 session sur 1
                """);
        assertThat(unSurUn).contains("1,63 $, calculé sur 1 session sur 1 (équivalent tarif API");
    }

    private static SessionDeLaSemaine avecCout(String montant) {
        return new SessionDeLaSemaine("3f2b8c1e-0000-4000-8000-000000000001", 1, false, Tokens.AUCUN,
                new Cout.Connu(new BigDecimal(montant)));
    }

    @Test
    @DisplayName("RG-0007 : la ligne d'une session commence par son titre, à la place de l'identifiant court")
    void titre_en_tete_de_ligne() {
        assertThat(mettreEnForme(new SessionDeLaSemaine("3f2b8c1e-0000-4000-8000-000000000001", 3, false, Tokens.AUCUN,
                new Cout.NonDisponible(), "Format des sessions")))
                .contains("- Format des sessions : 3 prompts humains" + SANS_TOKENS + "\n")
                .doesNotContain("3f2b8c1e");
    }

    @Test
    @DisplayName("RG-0009 : le rapport indique les lignes ignorées, au pluriel, au singulier ou « aucune »")
    void lignes_ignorees() {
        assertThat(rapportAvecLignesIgnorees(2)).endsWith("""
                ## Lecture des sessions

                2 lignes ignorées (illisibles ou d'un format inconnu)
                """);
        assertThat(rapportAvecLignesIgnorees(1))
                .contains("\n1 ligne ignorée (illisible ou d'un format inconnu)\n");
        assertThat(rapportAvecLignesIgnorees(0)).contains("\naucune ligne ignorée\n");
    }

    @Test
    @DisplayName("RG-0009 : un fichier de session illisible est signalé au singulier, après les lignes ignorées")
    void un_fichier_illisible() {
        assertThat(rapportAvecFichiersIllisibles(1)).endsWith("""
                ## Lecture des sessions

                aucune ligne ignorée
                1 fichier de session illisible
                """);
    }

    @Test
    @DisplayName("RG-0009 : plusieurs fichiers de session illisibles sont signalés au pluriel")
    void plusieurs_fichiers_illisibles() {
        assertThat(rapportAvecFichiersIllisibles(3)).endsWith("\n3 fichiers de session illisibles\n");
    }

    @Test
    @DisplayName("RG-0009 : sans fichier de session illisible, aucune ligne n'est ajoutée")
    void aucun_fichier_illisible() {
        assertThat(rapportAvecFichiersIllisibles(0)).endsWith("""
                ## Lecture des sessions

                aucune ligne ignorée
                """).doesNotContain("fichier de session");
    }

    private String rapportAvecFichiersIllisibles(int fichiersIllisibles) {
        return miseEnForme.mettreEnForme(
                new RapportHebdo(PROJET, SEMAINE, List.of(), Optional.of(List.of()), fichiersIllisibles));
    }

    private String rapportAvecLignesIgnorees(int lignesIgnorees) {
        String id = "3f2b8c1e-0000-4000-8000-000000000001";
        return miseEnForme.mettreEnForme(new RapportHebdo(PROJET, SEMAINE, List.of(new SessionDeLaSemaine(id, 1,
                false, Tokens.AUCUN, new Cout.NonDisponible(), Session.idCourt(id), lignesIgnorees)),
                Optional.of(List.of())));
    }

    @Test
    @DisplayName("RG-0008 : la section des commits liste hash court, date et message, marque les merges, "
            + "et indique l'absence de dépôt ou de commit")
    void section_des_commits() {
        ZoneId paris = ZoneId.of("Europe/Paris");
        List<Commit> commits = List.of(
                new Commit("3f2b8c1", LocalDateTime.of(2026, 12, 3, 10, 0).atZone(paris).toInstant(),
                        "Ajoute le calcul de semaine", false),
                new Commit("9a0c44d", LocalDateTime.of(2026, 12, 3, 18, 30).atZone(paris).toInstant(),
                        "Merge pull request #60 from tatasss/docs/ojalgo-presolve-corrige", true));

        assertThat(miseEnForme.mettreEnForme(new RapportHebdo(PROJET, SEMAINE, List.of(), Optional.of(commits))))
                .contains("""
                        ## Commits (2)

                        - 3f2b8c1 · jeudi 3 décembre 2026 à 10:00 · Ajoute le calcul de semaine
                        - 9a0c44d · jeudi 3 décembre 2026 à 18:30 · Merge pull request #60 from tatasss/docs/ojalgo-presolve-corrige (merge)
                        """);
        assertThat(miseEnForme.mettreEnForme(new RapportHebdo(PROJET, SEMAINE, List.of(), Optional.empty())))
                .contains("""
                        ## Commits

                        pas de dépôt git
                        """);
        assertThat(miseEnForme.mettreEnForme(new RapportHebdo(PROJET, SEMAINE, List.of(), Optional.of(List.of()))))
                .contains("""
                        ## Commits (0)

                        Aucun commit cette semaine.
                        """);
    }

    @Test
    @DisplayName("RG-0005 : le rapport donne les quatre totaux de tokens de la semaine, sommes des sessions")
    void tokens_de_la_semaine() {
        String texte = mettreEnForme(
                new SessionDeLaSemaine("3f2b8c1e-0000-4000-8000-000000000001", 3, false, new Tokens(200, 500, 8_000, 2_000)),
                new SessionDeLaSemaine("9a0c44d2-0000-4000-8000-000000000002", 2, true, new Tokens(1_000, 9_500, 1_250_000, 0)));

        assertThat(texte).contains("""
                ## Tokens de la semaine

                - 1 200 en entrée
                - 10 000 en sortie
                - 1 258 000 lus du cache
                - 2 000 écrits dans le cache
                """);
    }

    private String mettreEnForme(SessionDeLaSemaine... sessions) {
        return miseEnForme.mettreEnForme(new RapportHebdo(PROJET, SEMAINE, List.of(sessions)));
    }
}
