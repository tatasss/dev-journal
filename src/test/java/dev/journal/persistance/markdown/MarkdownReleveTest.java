package dev.journal.persistance.markdown;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.Commit;
import dev.journal.domaine.CommitDetaille;
import dev.journal.domaine.Projet;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.recadrages.Categorie;
import dev.journal.domaine.recadrages.Contexte;
import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.Extrait;
import dev.journal.domaine.recadrages.InstructionsRepetees;
import dev.journal.domaine.recadrages.LimitesExtrait;
import dev.journal.domaine.recadrages.Motif;
import dev.journal.domaine.recadrages.MotifMesure;
import dev.journal.domaine.recadrages.Occurrence;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Recurrence;
import dev.journal.domaine.recadrages.ReglesDuReleve;
import dev.journal.domaine.recadrages.Releve;
import dev.journal.domaine.recadrages.Resultat;
import dev.journal.domaine.recadrages.Revert;
import dev.journal.domaine.recadrages.RevertDuProjet;
import dev.journal.domaine.recadrages.SessionCitee;
import dev.journal.domaine.recadrages.Signal;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
    @DisplayName("recadrages-RG-0015 : le nombre de masquages du mode d'emploi compte les « [secret masqué] » écrits dans le fichier")
    void nombre_de_masquages() {
        Occurrence erreur = new Occurrence(Categorie.ERREUR_OUTIL, "S1", Instant.parse("2026-12-10T09:00:00Z"),
                new Position(Path.of("C:/sessions/S1.jsonl"), 7), new Signal.ErreurOutil(
                Optional.of(new Signal.Outil("Bash", "psql password=azerty123")), "token: abc refusé"));

        String texte = markdown.mettreEnForme(avecMotifs(
                List.of(mesure(Categorie.ERREUR_OUTIL, "Bash · token: abc refusé", 1, erreur)), extrait(erreur)));

        assertThat(texte).contains("Détection heuristique : faux positifs possibles, à écarter à la lecture.\n"
                + "Masquage : 4 secrets masqués.\n");
        assertThat(markdown.mettreEnForme(new Releve(QUATRE_SEMAINES, 12, 3, Optional.empty(), 0, 0, List.of())))
                .contains("Masquage : aucun secret masqué.\n");
    }

    @Test
    @DisplayName("recadrages-RG-0015 : les identifiants de session et les chemins de fichiers de session ne sont pas masqués ; le titre de session l'est")
    void metadonnees_non_masquees() {
        String id = "0a1b2c3d-4e5f-6a7b-8c9d-0e1f2a3b4c5d6e7f";
        Occurrence erreur = new Occurrence(Categorie.ERREUR_OUTIL, id, Instant.parse("2026-12-10T09:00:00Z"),
                new Position(Path.of("C:/sessions/" + id + ".jsonl"), 7), new Signal.ErreurOutil(
                Optional.of(new Signal.Outil("Edit", "src/A.java")), "introuvable"));
        Extrait extrait = new Extrait(erreur, Optional.of(DEV_JOURNAL), id, "clé ghp_abcdef0123456789",
                LocalDateTime.of(2026, 12, 10, 10, 0), Optional.empty());

        String texte = markdown.mettreEnForme(avecMotifs(
                List.of(mesure(Categorie.ERREUR_OUTIL, "Edit · introuvable", 1, erreur)), extrait));

        assertThat(texte).contains(" · clé [secret masqué] (`" + id + "`) · `"
                + Path.of("C:/sessions/" + id + ".jsonl") + "`, ligne 7 · ");
    }

    @Test
    @DisplayName("recadrages-RG-0011 : le mode d'emploi donne une ligne de règle par signal, avec les marqueurs et les seuils en vigueur (ceux de la configuration, pas les défauts)")
    void regles_en_vigueur() {
        Releve releve = new Releve(QUATRE_SEMAINES, 12, 3, Optional.empty(), 0, 0, List.of(), List.of(), List.of(),
                Map.of(), List.of(), List.of(), Map.of(), new ReglesDuReleve(List.of("non", "pas ça"),
                new InstructionsRepetees.Seuils(5, 70, 150, 3), new LimitesExtrait(500, 5)));

        assertThat(markdown.mettreEnForme(releve)).contains("""
                Masquage : aucun secret masqué.
                Règles :
                - Recadrage par le texte : prompt humain, hors premier de sa session, contenant un marqueur \
                (non, pas ça).
                - Interruption : arrêt de Claude par l'utilisateur pendant une réponse ou un outil.
                - Refus : action bloquée avant exécution, par un hook, le classifieur, une vérification de \
                sécurité ou l'utilisateur.
                - Erreur d'outil : appel qu'un outil n'a pas pu exécuter.
                - Commande en échec : commande shell terminée avec un code de sortie non nul.
                - Instruction répétée : prompts proches (au moins 5 mots significatifs, 70 % de mots communs, \
                150 mots au plus) dans au moins 3 sessions.
                - Revert : commit dont le message contient « This reverts commit ».
                - Extraits : 500 caractères par texte, 5 outils au plus.

                ## Synthèse
                """);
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

    @Test
    @DisplayName("recadrages-RG-0011 : le tableau de synthèse donne, par catégorie, motifs, occurrences, sessions et projets distincts ; une session de deux motifs compte une fois")
    void tableau_de_synthese() {
        MotifMesure hook = mesure(Categorie.REFUS, "hook bloquer-git", 1, refus("S1", 1), refus("S2", 2));
        MotifMesure autre = mesure(Categorie.REFUS, "hook bloquer-rm", 1, refus("S2", 3), refus("S3", 4));

        String texte = markdown.mettreEnForme(avecMotifs(hook, autre));

        assertThat(texte).contains("""
                ## Synthèse

                | Catégorie | Motifs | Occurrences | Sessions | Projets |
                | --- | ---: | ---: | ---: | ---: |
                | Recadrages par le texte | 0 | 0 | 0 | 0 |
                | Interruptions | 0 | 0 | 0 | 0 |
                | Refus | 2 | 4 | 3 | 1 |
                | Erreurs d'outils | 0 | 0 | 0 | 0 |
                | Commandes en échec | 0 | 0 | 0 | 0 |
                | Instructions répétées | 0 | 0 | 0 | 0 |
                | Reverts | 0 | 0 | 0 | 0 |
                """);
    }

    @Test
    @DisplayName("recadrages-RG-0011 : la synthèse liste au plus 10 motifs, toutes catégories confondues, triés comme dans RG-0009")
    void dix_motifs_au_plus() {
        MotifMesure[] motifs = new MotifMesure[11];
        for (int i = 0; i < 11; i++) {
            motifs[i] = mesure(Categorie.REFUS, "hook h" + (i + 1), 1, refus("S" + i, 1));
        }

        String texte = markdown.mettreEnForme(avecMotifs(motifs));

        assertThat(texte).contains("""
                ### Les 10 motifs qui touchent le plus de sessions

                1. Refus · hook h1 — 1 session, 1 occurrence, dev-journal
                2. Refus · hook h2 — 1 session, 1 occurrence, dev-journal
                """).contains("10. Refus · hook h10 — ").doesNotContain("11. Refus · hook h11");
    }

    @Test
    @DisplayName("recadrages-RG-0011 : avec moins de 10 motifs, la synthèse les liste tous")
    void moins_de_dix_motifs() {
        String texte = markdown.mettreEnForme(avecMotifs(mesure(Categorie.REFUS, "hook h1", 1, refus("S1", 1)),
                mesure(Categorie.REFUS, "hook h2", 1, refus("S2", 1))));

        assertThat(texte).contains("1. Refus · hook h1 — ", "2. Refus · hook h2 — ").doesNotContain("3. ");
    }

    @Test
    @DisplayName("recadrages-RG-0009 : une catégorie liste ses motifs, chacun avec sa récurrence puis ses occurrences situées (ajouté en route)")
    void motif_et_occurrences_situees() {
        Occurrence premier = refus("S1", 1);
        Occurrence second = refus("S2", 2);
        MotifMesure motif = mesure(Categorie.REFUS, "hook bloquer-rm", 1, premier, second);

        String texte = markdown.mettreEnForme(avecMotifs(List.of(motif), extrait(premier), extrait(second)));

        assertThat(texte).contains("""
                ## Refus

                ### hook bloquer-rm — 2 occurrences, 2 sessions, 1 semaine, dev-journal

                - 2026-12-10 10:00 · dev-journal · Titre de S1 (`S1`) · `%s`, ligne 1 · Bash `rm -rf docs` \
                · hook bloquer-rm · « interdit »
                - 2026-12-10 10:00 · dev-journal · Titre de S2 (`S2`) · `%s`, ligne 2 · Bash `rm -rf docs` \
                · hook bloquer-rm · « interdit »
                """.formatted(Path.of("C:/sessions/S1.jsonl"), Path.of("C:/sessions/S2.jsonl")));
    }

    @Test
    @DisplayName("recadrages-RG-0005 : une erreur d'outil cite l'outil, sa cible et le message (ajouté en route)")
    void detail_d_une_erreur() {
        Occurrence erreur = new Occurrence(Categorie.ERREUR_OUTIL, "S1", Instant.parse("2026-12-10T09:00:00Z"),
                new Position(Path.of("C:/sessions/S1.jsonl"), 7), new Signal.ErreurOutil(
                Optional.of(new Signal.Outil("Edit", "src/A.java")), "String to replace not found in file."));

        String texte = markdown.mettreEnForme(avecMotifs(
                List.of(mesure(Categorie.ERREUR_OUTIL, "Edit · String to replace not found in file.", 1, erreur)),
                extrait(erreur)));

        assertThat(texte).contains(", ligne 7 · Edit `src/A.java` · « String to replace not found in file. »\n");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : une commande en échec cite la commande, le code de sortie et la première ligne de sortie, « inconnue » sans sortie (ajouté en route)")
    void detail_d_une_commande_en_echec() {
        Occurrence avecSortie = echec("S1", 1, Optional.of("BUILD FAILURE"));
        Occurrence sansSortie = echec("S2", 2, Optional.empty());

        String texte = markdown.mettreEnForme(avecMotifs(
                List.of(mesure(Categorie.COMMANDE_EN_ECHEC, "mvnw", 1, avecSortie, sansSortie)),
                extrait(avecSortie), extrait(sansSortie)));

        assertThat(texte).contains(", ligne 1 · `mvnw test` · code de sortie 1 · « BUILD FAILURE »\n",
                ", ligne 2 · `mvnw test` · code de sortie 1 · première ligne « inconnue »\n");
    }

    @Test
    @DisplayName("recadrages-RG-0010 : un recadrage cite ses marqueurs, son prompt, la dernière réponse et les outils appelés depuis le prompt précédent (ajouté en route)")
    void recadrage_et_son_contexte() {
        Occurrence recadrage = new Occurrence(Categorie.TEXTE, "S1", Instant.parse("2026-12-10T09:05:00Z"),
                new Position(Path.of("C:/sessions/S1.jsonl"), 9),
                new Signal.Recadrage("non, garde le nom Semaine", List.of("non")));
        Extrait extrait = new Extrait(recadrage, Optional.of(DEV_JOURNAL), "S1", "Renommage de Semaine",
                LocalDateTime.of(2026, 12, 10, 10, 5), Optional.of(new Contexte(
                Optional.of("J'ai renommé la classe en SemaineForfait."),
                List.of(new Signal.Outil("Edit", "src/Semaine.java"), new Signal.Outil("Bash", "mvnw test")), 2)));

        String texte = markdown.mettreEnForme(avecMotifs(
                List.of(mesure(Categorie.TEXTE, "x", 1, recadrage)), extrait));

        assertThat(texte).contains("""
                ## Recadrages par le texte

                ### « non, garde le nom Semaine » — 1 occurrence, 1 session, 1 semaine, dev-journal

                - 2026-12-10 10:05 · dev-journal · Renommage de Semaine (`S1`) · `%s`, ligne 9 · marqueurs : non
                  > **Prompt :** non, garde le nom Semaine
                  > **Dernière réponse :** J'ai renommé la classe en SemaineForfait.
                  > **Outils depuis le prompt précédent (2) :** Edit `src/Semaine.java` ; Bash `mvnw test`
                """.formatted(Path.of("C:/sessions/S1.jsonl")));
    }

    @Test
    @DisplayName("recadrages-RG-0011 : un prompt de plusieurs lignes ne coupe pas le titre de son motif (recadrages-TECH-07)")
    void titre_de_motif_sur_une_ligne() {
        Occurrence recadrage = new Occurrence(Categorie.TEXTE, "S1", Instant.parse("2026-12-10T09:05:00Z"),
                new Position(Path.of("C:/sessions/S1.jsonl"), 9),
                new Signal.Recadrage("non\ngarde le nom Semaine", List.of("non")));

        String texte = markdown.mettreEnForme(avecMotifs(List.of(mesure(Categorie.TEXTE, "x", 1, recadrage)),
                extrait(recadrage)));

        assertThat(texte.lines().filter(ligne -> ligne.startsWith("### « ")))
                .singleElement().asString().contains("garde le nom Semaine").contains(" — 1 occurrence");
    }

    @Test
    @DisplayName("recadrages-RG-0011 : hors citation, chaque saut de ligne d'un texte est remplacé par « ⏎ » (recadrages-TECH-07)")
    void saut_de_ligne_hors_citation() {
        Occurrence recadrage = new Occurrence(Categorie.TEXTE, "S1", Instant.parse("2026-12-10T09:05:00Z"),
                new Position(Path.of("C:/sessions/S1.jsonl"), 9),
                new Signal.Recadrage("non\r\ngarde le nom Semaine", List.of("non")));
        Extrait extrait = new Extrait(recadrage, Optional.of(DEV_JOURNAL), "S1", "Titre",
                LocalDateTime.of(2026, 12, 10, 10, 5), Optional.of(new Contexte(Optional.empty(), List.of(), 0)));

        String texte = markdown.mettreEnForme(avecMotifs(List.of(mesure(Categorie.TEXTE, "x", 1, recadrage)),
                extrait));

        assertThat(texte).contains("### « non⏎garde le nom Semaine » — 1 occurrence",
                "1. Recadrage par le texte · « non⏎garde le nom Semaine » — ",
                "  > **Prompt :** non\n  > garde le nom Semaine\n");
    }

    @Test
    @DisplayName("recadrages-RG-0011 : le message d'erreur de plusieurs lignes reste sur la ligne de son occurrence, avec « ⏎ » (recadrages-TECH-07)")
    void message_d_erreur_sur_une_ligne() {
        Occurrence erreur = new Occurrence(Categorie.ERREUR_OUTIL, "S1", Instant.parse("2026-12-10T09:00:00Z"),
                new Position(Path.of("C:/sessions/S1.jsonl"), 7), new Signal.ErreurOutil(
                Optional.of(new Signal.Outil("Bash", "cat <<EOF\nx\nEOF")), "première ligne\n\nseconde ligne"));

        String texte = markdown.mettreEnForme(avecMotifs(
                List.of(mesure(Categorie.ERREUR_OUTIL, "Bash · première ligne", 1, erreur)), extrait(erreur)));

        assertThat(texte).contains(", ligne 7 · Bash `cat <<EOF⏎x⏎EOF` · « première ligne⏎⏎seconde ligne »\n");
    }

    @Test
    @DisplayName("recadrages-RG-0010 : un texte cité au-delà de la limite est tronqué, et la troncature signalée avec la longueur d'origine (ajouté en route)")
    void citation_tronquee() {
        Occurrence recadrage = new Occurrence(Categorie.TEXTE, "S1", Instant.parse("2026-12-10T09:05:00Z"),
                new Position(Path.of("C:/sessions/S1.jsonl"), 9),
                new Signal.Recadrage("non, garde le nom Semaine", List.of("non")));
        Extrait extrait = new Extrait(recadrage, Optional.of(DEV_JOURNAL), "S1", "Titre",
                LocalDateTime.of(2026, 12, 10, 10, 5), Optional.of(new Contexte(Optional.of("Fait."), List.of(), 0)));
        Releve releve = new Releve(QUATRE_SEMAINES, 1, 1, Optional.empty(), 0, 0, List.of(), List.of(), List.of(),
                Map.of(DEV_JOURNAL, "dev-journal"), List.of(mesure(Categorie.TEXTE, "x", 1, recadrage)),
                List.of(extrait), Map.of(), new ReglesDuReleve(List.of("non"),
                InstructionsRepetees.Seuils.PAR_DEFAUT, new LimitesExtrait(10, 10)));

        String texte = markdown.mettreEnForme(releve);

        assertThat(texte).contains("### « non, garde … (tronqué, sur 25 caractères) » — 1 occurrence",
                "  > **Prompt :** non, garde … (tronqué, sur 25 caractères)\n",
                "  > **Dernière réponse :** Fait.\n");
    }

    @Test
    @DisplayName("recadrages-RG-0003 : une interruption indique la commande ou « réponse en cours », et le prompt rattaché ou « aucun » (ajouté en route)")
    void interruptions() {
        Occurrence commande = interruption("S1", 3, Optional.of(new Signal.Outil("Bash", "mvnw verify")),
                Optional.of("pas le build complet"));
        Occurrence reponse = interruption("S2", 4, Optional.empty(), Optional.empty());
        Contexte vide = new Contexte(Optional.empty(), List.of(), 0);

        String texte = markdown.mettreEnForme(avecMotifs(List.of(
                mesure(Categorie.INTERRUPTION, "a", 1, commande), mesure(Categorie.INTERRUPTION, "b", 1, reponse)),
                avecContexte(commande, vide), avecContexte(reponse, vide)));

        assertThat(texte).contains("### pendant Bash `mvnw verify` — 1 occurrence",
                        ", ligne 3 · pendant Bash `mvnw verify`\n  > **Prompt rattaché :** pas le build complet\n",
                        "### pendant « réponse en cours » — 1 occurrence",
                        ", ligne 4 · pendant « réponse en cours »\n  > **Prompt rattaché :** aucun\n");
    }

    @Test
    @DisplayName("recadrages-RG-0006 : une instruction répétée liste ses prompts, chacun situé dans sa session (ajouté en route)")
    void instruction_repetee() {
        InstructionsRepetees.Candidat premier = candidat("S1", 1, "lance les tests avant chaque commit");
        InstructionsRepetees.Candidat second = candidat("S2", 2, "lance bien les tests avant chaque commit");
        MotifMesure motif = new MotifMesure(new Motif(Categorie.INSTRUCTION_REPETEE, "x", List.of(premier, second)),
                new Recurrence(2, 2, Set.of(DEV_JOURNAL), 1, premier.moment()));

        String texte = markdown.mettreEnForme(new Releve(QUATRE_SEMAINES, 2, 1, Optional.empty(), 0, 0, List.of(),
                List.of(), List.of(), Map.of(DEV_JOURNAL, "dev-journal"), List.of(motif), List.of(),
                Map.of("S1", new SessionCitee("Titre de S1", Optional.of(DEV_JOURNAL)),
                        "S2", new SessionCitee("Titre de S2", Optional.of(DEV_JOURNAL))),
                ReglesDuReleve.PAR_DEFAUT));

        assertThat(texte).contains("""
                ## Instructions répétées

                ### « lance les tests avant chaque commit » — 2 occurrences, 2 sessions, 1 semaine, dev-journal

                - 2026-12-10 10:00 · dev-journal · Titre de S1 (`S1`) · `%s`, ligne 1 \
                · « lance les tests avant chaque commit »
                - 2026-12-10 10:00 · dev-journal · Titre de S2 (`S2`) · `%s`, ligne 2 \
                · « lance bien les tests avant chaque commit »
                """.formatted(Path.of("C:/sessions/S1.jsonl"), Path.of("C:/sessions/S2.jsonl")));
    }

    @Test
    @DisplayName("recadrages-RG-0008 : un revert cite son projet, son commit et chaque commit annulé, co-écrit par Claude ou « inconnu » (ajouté en route)")
    void revert() {
        CommitDetaille annule = new CommitDetaille(new Commit("3f2a9c4", Instant.parse("2026-12-01T09:30:00Z"),
                "feat: cache des sessions", false), "3f2a9c41d07b8e65a1c2d3e4f5a6b7c8d9e0f1a2",
                "feat: cache des sessions\n\nCo-Authored-By: Claude <noreply@anthropic.com>");
        CommitDetaille commit = new CommitDetaille(new Commit("9b8c7d6", Instant.parse("2026-12-10T09:00:00Z"),
                "Revert \"feat: cache des sessions\"", false), "9b8c7d6e5f4a3b2c1d0e9f8a7b6c5d4e3f2a1b0c",
                "Revert \"feat: cache des sessions\"\n\nThis reverts commit 3f2a9c4.\nThis reverts commit 1234567.");
        RevertDuProjet revert = new RevertDuProjet(DEV_JOURNAL, new Revert(commit, List.of(
                new Revert.Annule("3f2a9c4", Optional.of(annule)), new Revert.Annule("1234567", Optional.empty()))));
        MotifMesure motif = new MotifMesure(new Motif(Categorie.REVERT, commit.hash(), List.of(revert)),
                new Recurrence(1, 0, Set.of(DEV_JOURNAL), 1, revert.moment()));

        String texte = markdown.mettreEnForme(avecMotifs(motif));

        assertThat(texte).contains("""
                ## Reverts

                ### « Revert "feat: cache des sessions" » — 1 occurrence, 0 session, 1 semaine, dev-journal

                - 2026-12-10 10:00 · dev-journal · `9b8c7d6` · annule `3f2a9c4` « feat: cache des sessions », \
                co-écrit par Claude ; annule `1234567` (commit « inconnu »)
                """);
    }

    private static InstructionsRepetees.Candidat candidat(String session, int ligne, String texte) {
        return new InstructionsRepetees.Candidat(session, new Echange.Prompt(Instant.parse("2026-12-10T09:00:00Z"),
                Optional.empty(), new Position(Path.of("C:/sessions/" + session + ".jsonl"), ligne), texte));
    }

    private static Occurrence interruption(String session, int ligne, Optional<Signal.Outil> outil,
                                           Optional<String> prompt) {
        return new Occurrence(Categorie.INTERRUPTION, session, Instant.parse("2026-12-10T09:00:00Z"),
                new Position(Path.of("C:/sessions/" + session + ".jsonl"), ligne),
                new Signal.Interruption(outil, prompt));
    }

    private static Extrait avecContexte(Occurrence occurrence, Contexte contexte) {
        return new Extrait(occurrence, Optional.of(DEV_JOURNAL), occurrence.session(), "Titre",
                LocalDateTime.of(2026, 12, 10, 10, 0), Optional.of(contexte));
    }

    private static Occurrence echec(String session, int ligne, Optional<String> premiereLigne) {
        return new Occurrence(Categorie.COMMANDE_EN_ECHEC, session, Instant.parse("2026-12-10T09:00:00Z"),
                new Position(Path.of("C:/sessions/" + session + ".jsonl"), ligne),
                new Signal.CommandeEnEchec(Optional.of("mvnw test"), "mvnw", 1, premiereLigne));
    }

    private static Extrait extrait(Occurrence occurrence) {
        return new Extrait(occurrence, Optional.of(DEV_JOURNAL), occurrence.session(),
                "Titre de " + occurrence.session(), LocalDateTime.of(2026, 12, 10, 10, 0), Optional.empty());
    }

    private static Releve avecMotifs(List<MotifMesure> motifs, Extrait... extraits) {
        return new Releve(QUATRE_SEMAINES, 3, 1, Optional.empty(), 0, 0, List.of(), List.of(), List.of(),
                Map.of(DEV_JOURNAL, "dev-journal"), motifs, List.of(extraits));
    }

    private static final Projet DEV_JOURNAL = new Projet(Path.of("D:/dev/claude/dev-journal"));

    private static Releve avecMotifs(MotifMesure... motifs) {
        return new Releve(QUATRE_SEMAINES, 3, 1, Optional.empty(), 0, 0, List.of(), List.of(), List.of(),
                Map.of(DEV_JOURNAL, "dev-journal"), List.of(motifs), List.of());
    }

    private static MotifMesure mesure(Categorie categorie, String cle, int semaines, Occurrence... traces) {
        long sessions = Arrays.stream(traces).map(Occurrence::session).distinct().count();
        Instant derniere = Arrays.stream(traces).map(Occurrence::horodatage).max(Instant::compareTo).orElseThrow();
        return new MotifMesure(new Motif(categorie, cle, List.of(traces)),
                new Recurrence(traces.length, (int) sessions, Set.of(DEV_JOURNAL), semaines, derniere));
    }

    private static Occurrence refus(String session, int ligne) {
        return new Occurrence(Categorie.REFUS, session, Instant.parse("2026-12-10T09:00:00Z").plusSeconds(ligne),
                new Position(Path.of("C:/sessions/" + session + ".jsonl"), ligne),
                new Signal.Refus(new Resultat.Refus(Resultat.Origine.HOOK, Optional.of("bloquer-rm"),
                        Optional.of("interdit"), Optional.empty()), Optional.of(new Signal.Outil("Bash", "rm -rf docs"))));
    }
}
