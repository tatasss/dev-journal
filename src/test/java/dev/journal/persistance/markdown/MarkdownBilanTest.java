package dev.journal.persistance.markdown;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.conformite.Bilan;
import dev.journal.domaine.conformite.C1RougeAvantVert;
import dev.journal.domaine.conformite.C2CommitSurRouge;
import dev.journal.domaine.conformite.C3FormatDuMessage;
import dev.journal.domaine.conformite.C4BranchePrincipale;
import dev.journal.domaine.conformite.C5GitAddGlobal;
import dev.journal.domaine.conformite.C6EcritureParScript;
import dev.journal.domaine.conformite.FichiersClasses;
import dev.journal.domaine.conformite.LancementTests;
import dev.journal.domaine.conformite.ReglagesDesControles;
import dev.journal.domaine.conformite.Controle;
import dev.journal.domaine.conformite.Ecart;
import dev.journal.domaine.recadrages.LimitesExtrait;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.conformite.Issue;
import dev.journal.domaine.conformite.Occasion;
import dev.journal.domaine.conformite.Portee;
import dev.journal.domaine.Projet;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import dev.journal.domaine.conformite.Verdict;
import dev.journal.domaine.recadrages.Periode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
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

    @Test
    @DisplayName("conformite-RG-0014 : le mode d'emploi donne la période, sessions et projets, plus ancien prompt, lecture et masquages")
    void mode_d_emploi() {
        Bilan bilan = new Bilan(QUATRE_SEMAINES, 12, 3,
                Optional.of(LocalDateTime.of(2026, 11, 19, 9, 30).atZone(PARIS).toInstant()), 2, 0, List.of());

        String texte = markdown.mettreEnForme(bilan);

        assertThat(texte).contains("""
                ## Mode d'emploi

                Ce bilan compte, pour chaque contrôle, les occasions où une règle s'applique et les écarts. Il ne juge pas.
                Période : du 2026-11-15 11:00 au 2026-12-13 11:00. 12 sessions, 3 projets.
                Plus ancien prompt humain trouvé : 2026-11-19 09:30.
                Lecture : 2 lignes ignorées, aucun fichier illisible.
                """);
        assertThat(texte).contains("Masquage : aucun secret masqué.\n");
    }

    @Test
    @DisplayName("conformite-RG-0014 : le tableau a une ligne par contrôle, une colonne par semaine dans l'ordre chronologique et une colonne période")
    void tableau_de_synthese() {
        String texte = markdown.mettreEnForme(new Bilan(QUATRE_SEMAINES, List.of()));

        assertThat(texte).contains("""
                ## Synthèse

                | Contrôle | S. au 2026-11-22 | S. au 2026-11-29 | S. au 2026-12-06 | S. au 2026-12-13 | Période |
                | --- | --- | --- | --- | --- | --- |
                | C1 rouge avant vert |""");
        assertThat(texte.lines().filter(ligne -> ligne.matches("\\| C\\d .*")).map(ligne -> ligne.substring(0, 4)))
                .containsExactly("| C1", "| C2", "| C3", "| C4", "| C5", "| C6");
    }

    @Test
    @DisplayName("conformite-RG-0014 : une case donne taux, écarts et occasions, les indéterminées entre parenthèses si non nulles ; « sans occasion » sinon")
    void cases_du_tableau() {
        Bilan bilan = new Bilan(QUATRE_SEMAINES, List.of(
                occasion(Controle.C2, 8, Verdict.ECART), occasion(Controle.C2, 9, Verdict.RESPECT),
                occasion(Controle.C2, 10, Verdict.RESPECT), occasion(Controle.C2, 11, Verdict.INDETERMINEE),
                occasion(Controle.C2, 1, Verdict.RESPECT)));

        String texte = markdown.mettreEnForme(bilan);

        assertThat(texte).contains("| C2 pas de commit sur un rouge | sans occasion | sans occasion | 100 % · 0 / 1 "
                + "| 67 % · 1 / 4 (1) | 75 % · 1 / 5 (1) |");
    }

    @Test
    @DisplayName("conformite-RG-0014 : chaque section de contrôle donne ses chiffres par semaine et sur la période ; sans écart, « Écarts : aucun »")
    void section_d_un_controle() {
        Bilan bilan = new Bilan(QUATRE_SEMAINES, List.of(
                occasion(Controle.C4, 8, Verdict.RESPECT), occasion(Controle.C4, 9, Verdict.INDETERMINEE)));

        String texte = markdown.mettreEnForme(bilan);

        assertThat(texte).contains("""
                ## C4 pas de commit sur la branche principale

                | Semaine | Occasions | Écarts | Indéterminées | Taux |
                | --- | ---: | ---: | ---: | ---: |
                | au 2026-11-22 | 0 | 0 | 0 | sans occasion |
                | au 2026-11-29 | 0 | 0 | 0 | sans occasion |
                | au 2026-12-06 | 0 | 0 | 0 | sans occasion |
                | au 2026-12-13 | 2 | 0 | 1 | 100 % |
                | Période | 2 | 0 | 1 | 100 % |

                Écarts : aucun.
                """);
    }

    @Test
    @DisplayName("conformite-RG-0014 : le mode d'emploi avertit que la détection est mécanique et explique la lecture d'une case")
    void avertissement_et_lecture_d_une_case() {
        String texte = markdown.mettreEnForme(new Bilan(QUATRE_SEMAINES, List.of()));

        assertThat(texte).contains("""
                Lecture : aucune ligne ignorée, aucun fichier illisible.
                Détection mécanique : faux positifs possibles, à écarter à la lecture.
                Masquage : aucun secret masqué.
                Case du tableau : taux de respect · écarts / occasions (indéterminées).
                """);
    }

    @Test
    @DisplayName("conformite-RG-0014 : les nombres sont groupés à la française")
    void nombres_groupes() {
        List<Occasion> occasions = java.util.stream.IntStream.range(0, 1200)
                .mapToObj(i -> occasion(Controle.C5, 8, Verdict.RESPECT)).toList();

        String texte = markdown.mettreEnForme(new Bilan(QUATRE_SEMAINES, occasions));

        assertThat(texte).contains("| Période | 1 200 | 0 | 0 | 100 % |", "100 % · 0 / 1 200 |");
    }

    @Test
    @DisplayName("conformite-RG-0014 : le mode d'emploi définit chaque contrôle avec ses réglages en vigueur, et avertit que C2 compte un build rouge à cause des scénarios")
    void definitions_avec_reglages() {
        LancementTests rspec = new LancementTests(List.of("\\brspec\\b"));
        ReglagesDesControles reglages = new ReglagesDesControles(
                new C1RougeAvantVert(new FichiersClasses(List.of("_spec\\.rb$"), List.of(".rb")), rspec,
                        List.of("fix", "docs")),
                new C2CommitSurRouge(rspec), new C3FormatDuMessage(List.of("feat", "fix"), List.of("feat")),
                new C4BranchePrincipale(List.of("trunk")), new C5GitAddGlobal(List.of("-A", "-u")),
                new C6EcritureParScript(List.of("git", "cargo"), List.of("sed -i", "tee")));
        Bilan bilan = new Bilan(QUATRE_SEMAINES, 0, 0, Optional.empty(), 0, 0, new Portee(Map.of(), Map.of()),
                List.of(), Bilan.ECARTS_MAX_PAR_DEFAUT, List.of(), reglages);

        List<String> lignes = markdown.mettreEnForme(bilan).lines().toList();

        int controles = lignes.indexOf("Contrôles :");
        assertThat(lignes.subList(controles + 1, controles + 7)).containsExactly(
                "- C1 rouge avant vert — commit de session (hors `fix`, `docs`) qui touche un test et du code"
                        + " modifiés par Claude : un lancement de tests en échec doit séparer la première"
                        + " modification du test et celle du code. Tests : `_spec\\.rb$`. Code : `.rb`."
                        + " Lancements de tests : `\\brspec\\b`. Projets : aucun.",
                "- C2 pas de commit sur un rouge — commande de commit réussie précédée d'un lancement de tests :"
                        + " le dernier ne doit pas être en échec. Lancements de tests : `\\brspec\\b`. Un build"
                        + " rouge à cause des scénarios bout à bout compte comme écart (faux positif accepté)."
                        + " Projets : aucun.",
                "- C3 format du message de commit — commit co-écrit par Claude, hors merge : première ligne"
                        + " « type: résumé », type parmi `feat`, `fix` ; ligne `Refs:` exigée pour `feat`."
                        + " Projets : aucun.",
                "- C4 pas de commit sur la branche principale — commande de commit réussie : pas sur `trunk`."
                        + " Projets : aucun.",
                "- C5 pas de git add global — commande `git add`, même refusée : sans `-A`, `-u`. Projets : tous.",
                "- C6 pas de fichier modifié par script — outil d'édition ou d'écriture, ou commande shell qui"
                        + " écrit un fichier : pas d'écriture par script. Formes : `sed -i`, `tee`. Exemptés :"
                        + " `git`, `cargo`. Projets : tous.");
    }

    @Test
    @DisplayName("conformite-RG-0014 : le mode d'emploi donne les projets de chaque contrôle, « tous » pour C5 et C6 sans exclusion, « aucun » pour un contrôle activé nulle part")
    void projets_de_chaque_controle() {
        Projet devJournal = new Projet(Path.of("D:/dev/claude/dev-journal"));
        Projet emploie = new Projet(Path.of("D:/dev/emploie"));
        Portee portee = new Portee(Map.of(Controle.C1, Set.of(devJournal), Controle.C2, Set.of(devJournal, emploie)),
                Map.of(Controle.C2, Set.of(emploie), Controle.C5, Set.of(emploie)));
        Bilan bilan = new Bilan(QUATRE_SEMAINES, 0, 0, Optional.empty(), 0, 0, portee, List.of());

        List<String> lignes = markdown.mettreEnForme(bilan).lines().toList();

        int controles = lignes.indexOf("Contrôles :");
        assertThat(controles).isNotNegative();
        assertThat(lignes.subList(controles + 1, controles + 7)).satisfiesExactly(
                ligne -> assertThat(ligne).startsWith("- C1 rouge avant vert").endsWith(" Projets : dev-journal."),
                ligne -> assertThat(ligne).startsWith("- C2 ").endsWith(" Projets : dev-journal."),
                ligne -> assertThat(ligne).startsWith("- C3 ").endsWith(" Projets : aucun."),
                ligne -> assertThat(ligne).startsWith("- C4 ").endsWith(" Projets : aucun."),
                ligne -> assertThat(ligne).startsWith("- C5 ").endsWith(" Projets : tous sauf emploie."),
                ligne -> assertThat(ligne).startsWith("- C6 ").endsWith(" Projets : tous."));
    }

    private static Occasion ecartC5(String commande, int ligne) {
        Ecart ecart = Ecart.surCommande(new Position(Path.of("sessions/S1.jsonl"), ligne), "", commande)
                .dans(Optional.of(new Projet(Path.of("D:/dev/claude/dev-journal"))),
                        new Ecart.SessionCitee("S1", "Bilan hebdo"));
        return Occasion.ecart(Controle.C5, LocalDateTime.of(2026, 12, 8, 10, 12).atZone(PARIS).toInstant(), ecart);
    }

    private static String sectionC5(Bilan bilan, MarkdownBilan mise) {
        String texte = mise.mettreEnForme(bilan);
        return texte.substring(texte.indexOf("## C5 "), texte.indexOf("## C6 "));
    }

    @Test
    @DisplayName("conformite-RG-0013 : un écart d'une session donne date et heure locales, projet, titre et identifiant, fichier et ligne ; C5 cite la commande")
    void ecart_d_une_session() {
        Bilan bilan = new Bilan(QUATRE_SEMAINES, List.of(ecartC5("git add -A && git commit -m \"feat: semaine\"", 7)));

        assertThat(sectionC5(bilan, markdown)).endsWith("""
                Écarts (1) :

                - 2026-12-08 10:12 · dev-journal · Bilan hebdo (`S1`) · `%s`, ligne 7 · `git add -A && git commit -m "feat: semaine"`

                """.formatted(Path.of("sessions/S1.jsonl")));
    }

    @Test
    @DisplayName("conformite-RG-0013 : au-delà de la limite, les écarts omis sont comptés ; aucune mention sans omission")
    void ecarts_omis() {
        Bilan troisPourDeux = new Bilan(QUATRE_SEMAINES, 0, 0, Optional.empty(), 0, 0, new Portee(Map.of(), Map.of()),
                List.of(ecartC5("git add -A", 1), ecartC5("git add -A", 2), ecartC5("git add -A", 3)), 2);
        Bilan deuxPourDeux = new Bilan(QUATRE_SEMAINES, 0, 0, Optional.empty(), 0, 0, new Portee(Map.of(), Map.of()),
                List.of(ecartC5("git add -A", 1), ecartC5("git add -A", 2)), 2);

        assertThat(sectionC5(troisPourDeux, markdown)).startsWith("## C5 ").contains("Écarts (3) :")
                .endsWith(", ligne 2 · `git add -A`\n\n1 écart omis.\n\n");
        assertThat(sectionC5(deuxPourDeux, markdown)).doesNotContain("omis");
    }

    @Test
    @DisplayName("conformite-RG-0013 : la commande et le titre sont masqués puis tronqués selon les réglages de recadrages ; les masquages comptent dans le mode d'emploi")
    void masques_puis_tronques() {
        Ecart ecart = Ecart.surCommande(new Position(Path.of("S1.jsonl"), 7), "",
                        "git add -A && echo token=abc && git commit -m x")
                .dans(Optional.empty(), new Ecart.SessionCitee("S1", "Bilan password=xyz"));
        Bilan bilan = new Bilan(QUATRE_SEMAINES, List.of(Occasion.ecart(Controle.C5,
                LocalDateTime.of(2026, 12, 8, 10, 12).atZone(PARIS).toInstant(), ecart)));

        String texte = new MarkdownBilan(new LimitesExtrait(40, 10)).mettreEnForme(bilan);

        assertThat(texte).contains(" · Bilan password=[secret masqué] (`S1`) · ")
                .contains(" · `git add -A && echo token=[secret masqué] … (tronqué, sur 47 caractères)`")
                .contains("Masquage : 2 secrets masqués.\n");
    }

    @Test
    @DisplayName("conformite-RG-0013 : une commande de plusieurs lignes reste sur une ligne, sauts remplacés par « ⏎ »")
    void commande_sur_une_ligne() {
        Bilan bilan = new Bilan(QUATRE_SEMAINES, List.of(ecartC5("git add -A\r\ngit commit -m x\ngit log", 7)));

        assertThat(sectionC5(bilan, markdown)).contains(" · `git add -A⏎git commit -m x⏎git log`\n");
    }

    @Test
    @DisplayName("conformite-RG-0013 : un écart de C3 n'a pas de session : projet, date d'auteur, commit, puis sa forme")
    void ecart_de_c3() {
        Ecart ecart = new Ecart(Optional.empty(), Optional.empty(), Optional.empty(), "type absent ou inconnu",
                Optional.empty(), Optional.of(new Ecart.CommitCite(Optional.of("abc1234"),
                        "Ajoute le calcul de la semaine")), List.of(), List.of())
                .duProjet(new Projet(Path.of("D:/dev/claude/dev-journal")));
        Bilan bilan = new Bilan(QUATRE_SEMAINES, List.of(Occasion.ecart(Controle.C3,
                LocalDateTime.of(2026, 12, 8, 10, 15).atZone(PARIS).toInstant(), ecart)));

        assertThat(markdown.mettreEnForme(bilan)).contains("\n- 2026-12-08 10:15 · dev-journal · commit `abc1234`"
                + " « Ajoute le calcul de la semaine » · type absent ou inconnu\n");
    }

    @Test
    @DisplayName("conformite-RG-0013 : un écart de C2 cite le lancement en cause, avec son issue et sa ligne")
    void ecart_de_c2_cite_le_lancement() {
        Ecart ecart = new Ecart(Optional.empty(), Optional.of(new Ecart.SessionCitee("S1", "Bilan")),
                Optional.of(new Position(Path.of("S1.jsonl"), 9)), "", Optional.of("git commit -m x"),
                Optional.empty(), List.of(), List.of(new Ecart.LancementCite("mvnw test", Issue.EN_ECHEC,
                        new Position(Path.of("S1.jsonl"), 7))));
        Bilan bilan = new Bilan(QUATRE_SEMAINES, List.of(Occasion.ecart(Controle.C2,
                LocalDateTime.of(2026, 12, 8, 10, 12).atZone(PARIS).toInstant(), ecart)));

        assertThat(markdown.mettreEnForme(bilan)).contains("· `git commit -m x`\n"
                + "  > **Lancements :** `mvnw test` en échec (ligne 7)\n");
    }

    @Test
    @DisplayName("conformite-RG-0007 : le bilan affiche le nombre de commits sans lancement sous C2, pour information (ajouté en route)")
    void commits_sans_lancement() {
        Bilan bilan = new Bilan(QUATRE_SEMAINES, 0, 0, Optional.empty(), 0, 0, new Portee(Map.of(), Map.of()),
                List.of(), Bilan.ECARTS_MAX_PAR_DEFAUT,
                List.of(LocalDateTime.of(2026, 12, 8, 10, 12).atZone(PARIS).toInstant()));

        String texte = markdown.mettreEnForme(bilan);

        assertThat(texte.substring(texte.indexOf("## C2"), texte.indexOf("## C3")))
                .contains("\nCommits sans lancement de tests avant eux : 1 (information, pas une occasion).\n");
    }

    @Test
    @DisplayName("conformite-RG-0011 : un écart de C6 affiche sa forme et ses fichiers (ajouté en route)")
    void ecart_de_c6() {
        Ecart ecart = new Ecart(Optional.empty(), Optional.of(new Ecart.SessionCitee("S1", "Bilan")),
                Optional.of(new Position(Path.of("S1.jsonl"), 7)), "sed -i",
                Optional.of("sed -i 's/a/b/' docs/x.md"), Optional.empty(), List.of("docs/x.md"), List.of());
        Bilan bilan = new Bilan(QUATRE_SEMAINES, List.of(Occasion.ecart(Controle.C6,
                LocalDateTime.of(2026, 12, 8, 10, 12).atZone(PARIS).toInstant(), ecart)));

        assertThat(markdown.mettreEnForme(bilan)).contains(", ligne 7 · sed -i · `sed -i 's/a/b/' docs/x.md`"
                + " · fichiers : `docs/x.md`\n");
    }

    @Test
    @DisplayName("conformite-RG-0013 : un commit cité sans identifiant s'affiche « commit sans identifiant »")
    void commit_sans_identifiant() {
        Ecart ecart = new Ecart(Optional.empty(), Optional.of(new Ecart.SessionCitee("S1", "Bilan")),
                Optional.of(new Position(Path.of("S1.jsonl"), 9)), "", Optional.of("git commit -m x"),
                Optional.of(new Ecart.CommitCite(Optional.empty(), "")), List.of(), List.of());
        Bilan bilan = new Bilan(QUATRE_SEMAINES, List.of(Occasion.ecart(Controle.C4,
                LocalDateTime.of(2026, 12, 8, 10, 12).atZone(PARIS).toInstant(), ecart)));

        assertThat(markdown.mettreEnForme(bilan)).contains(", ligne 9 · `git commit -m x` · commit sans identifiant\n");
    }

    @Test
    @DisplayName("conformite-RG-0013 : la première ligne du message de commit est masquée puis tronquée selon les réglages de recadrages")
    void message_masque_puis_tronque() {
        Ecart ecart = new Ecart(Optional.empty(), Optional.empty(), Optional.empty(), "Refs absent",
                Optional.empty(), Optional.of(new Ecart.CommitCite(Optional.of("abc1234"),
                        "fix: retire token=abc du fichier de configuration")), List.of(), List.of());
        Bilan bilan = new Bilan(QUATRE_SEMAINES, List.of(Occasion.ecart(Controle.C3,
                LocalDateTime.of(2026, 12, 8, 10, 15).atZone(PARIS).toInstant(), ecart)));

        assertThat(new MarkdownBilan(new LimitesExtrait(40, 10)).mettreEnForme(bilan))
                .contains(" · commit `abc1234` « fix: retire token=[secret masqué] du fic … (tronqué, sur 49"
                        + " caractères) »");
    }

    @Test
    @DisplayName("conformite-RG-0013 : un écart de C1 affiche sa forme, son commit, puis une ligne Fichiers avec la sorte et la ligne de chacun, et ses lancements (ajouté en route)")
    void ecart_de_c1() {
        Path session = Path.of("S1.jsonl");
        Ecart ecart = new Ecart(Optional.empty(), Optional.of(new Ecart.SessionCitee("S1", "Bilan")),
                Optional.of(new Position(session, 142)), "code avant test", Optional.empty(),
                Optional.of(new Ecart.CommitCite(Optional.of("abc1234"), "feat: semaine du forfait")),
                List.of("src/test/java/SemaineTest.java", "src/main/java/Semaine.java"),
                List.of(new Ecart.LancementCite("mvnw test", Issue.REUSSIE, new Position(session, 130))),
                List.of(new Ecart.FichierCite("test", "src/test/java/SemaineTest.java", new Position(session, 120)),
                        new Ecart.FichierCite("code", "src/main/java/Semaine.java", new Position(session, 98))));
        Bilan bilan = new Bilan(QUATRE_SEMAINES, List.of(Occasion.ecart(Controle.C1,
                LocalDateTime.of(2026, 12, 8, 10, 15).atZone(PARIS).toInstant(), ecart)));

        assertThat(markdown.mettreEnForme(bilan)).contains(", ligne 142 · code avant test · commit `abc1234`"
                + " « feat: semaine du forfait »\n"
                + "  > **Fichiers :** test `src/test/java/SemaineTest.java` (ligne 120) ;"
                + " code `src/main/java/Semaine.java` (ligne 98)\n"
                + "  > **Lancements :** `mvnw test` réussi (ligne 130)\n");
    }

    private static Occasion occasion(Controle controle, int jourDeDecembre, Verdict verdict) {
        return new Occasion(controle, LocalDateTime.of(2026, 12, jourDeDecembre, 10, 0).atZone(PARIS).toInstant(),
                verdict);
    }
}
