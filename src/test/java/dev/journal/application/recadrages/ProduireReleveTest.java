package dev.journal.application.recadrages;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.assertj.core.api.Assertions.tuple;

import dev.journal.application.RattachementProjet;
import dev.journal.application.port.HistoriqueGit;
import dev.journal.application.port.LectureSessions;
import dev.journal.application.recadrages.port.DepotReleves;
import dev.journal.application.recadrages.port.LectureJournaux;
import dev.journal.application.recadrages.port.MiseEnFormeReleve;
import dev.journal.application.recadrages.port.ReleveExistant;
import dev.journal.domaine.Commit;
import dev.journal.domaine.CommitDetaille;
import dev.journal.domaine.Projet;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.recadrages.Contexte;
import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.Extrait;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Occurrence;
import dev.journal.domaine.recadrages.Marqueurs;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.ReglesDuReleve;
import dev.journal.domaine.recadrages.Releve;
import dev.journal.domaine.recadrages.Resultat;
import dev.journal.domaine.recadrages.SessionCitee;
import dev.journal.domaine.recadrages.Signal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProduireReleveTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final LocalDate TREIZE_DECEMBRE = LocalDate.of(2026, 12, 13);
    private static final NombreDeSemaines QUATRE = NombreDeSemaines.lire(null);

    private final Clock mercrediSeizeDecembre =
            Clock.fixed(LocalDateTime.of(2026, 12, 16, 15, 0).atZone(PARIS).toInstant(), PARIS);
    private final List<JournalSession> journaux = new ArrayList<>();
    private int fichiersIllisibles;
    private final MiseEnFormeEnMemoire miseEnForme = new MiseEnFormeEnMemoire();
    private final DepotEnMemoire depot = new DepotEnMemoire();
    private final GitEnMemoire git = new GitEnMemoire();
    private final RattachementProjet rattachement =
            new RattachementProjet(() -> new LectureSessions(List.of(), 0), git);
    private final ProduireReleve produireReleve = new ProduireReleve(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
            () -> new LectureJournaux(journaux, fichiersIllisibles), rattachement, git, miseEnForme, depot,
            Period.ofMonths(3),
            new ReglagesReleve(new Marqueurs(Marqueurs.PAR_DEFAUT)));

    private static Instant paris(int mois, int jour, int heure, int minute) {
        return LocalDateTime.of(2026, mois, jour, heure, minute).atZone(PARIS).toInstant();
    }

    private static Echange.Prompt prompt(Instant horodatage, String texte) {
        return new Echange.Prompt(horodatage, Optional.empty(), new Position(Path.of("s.jsonl"), 1), texte);
    }

    private static Echange.Reponse reponse(Instant horodatage, String texte) {
        return new Echange.Reponse(horodatage, Optional.empty(), new Position(Path.of("s.jsonl"), 2), texte);
    }

    private static JournalSession journal(String id, String repertoire, Echange... echanges) {
        return new JournalSession(id, Optional.of(Path.of(repertoire)), List.of(echanges), Set.of(), 0);
    }

    @Test
    @DisplayName("recadrages-RG-0001 : une session avec un prompt humain dans la période est analysée, quel que soit son projet")
    void sessions_de_tous_les_projets() {
        journaux.add(journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0), "ajoute le relevé")));
        journaux.add(journal("S2", "D:/dev/emploie", prompt(paris(12, 11, 10, 0), "corrige le formulaire")));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.sessionsAnalysees()).isEqualTo(2);
    }

    @Test
    @DisplayName("recadrages-RG-0001 : une session sans prompt humain dans la période n'est pas analysée, même avec des réponses dans la période")
    void session_hors_periode() {
        journaux.add(journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0), "ajoute le relevé")));
        journaux.add(journal("S3", "D:/dev/emploie", prompt(paris(11, 10, 10, 0), "prépare la base"),
                reponse(paris(12, 10, 10, 0), "La base est prête.")));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.sessionsAnalysees()).isEqualTo(1);
    }

    @Test
    @DisplayName("recadrages-RG-0001 : le nombre de projets compte les projets distincts (racine git) des sessions analysées")
    void projets_distincts() {
        git.depots.add(Path.of("D:/dev/claude/dev-journal"));
        journaux.add(journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0), "ajoute le relevé")));
        journaux.add(journal("S2", "D:/dev/claude/dev-journal/src", prompt(paris(12, 10, 11, 0), "corrige le test")));
        journaux.add(journal("S3", "D:/dev/emploie", prompt(paris(12, 11, 10, 0), "corrige le formulaire")));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.projetsAnalyses()).isEqualTo(2);
    }

    @Test
    @DisplayName("recadrages-RG-0001 : une session dont les seuls prompts de la période sont repris d'une autre session n'est pas analysée")
    void session_qui_ne_fait_que_reprendre() {
        Echange.Prompt original = new Echange.Prompt(paris(12, 10, 10, 0), Optional.of("u-1"),
                new Position(Path.of("a.jsonl"), 2), "ajoute le relevé");
        Echange.Prompt copie = new Echange.Prompt(paris(12, 10, 10, 0), Optional.of("u-1"),
                new Position(Path.of("b.jsonl"), 2), "ajoute le relevé");
        journaux.add(journal("A", "D:/dev/claude/dev-journal", original));
        journaux.add(new JournalSession("B", Optional.of(Path.of("D:/dev/emploie")),
                List.of(copie, prompt(paris(10, 1, 10, 0), "hors période")), Set.of("A"), 0));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.sessionsAnalysees()).isEqualTo(1);
        assertThat(miseEnForme.recu.projetsAnalyses()).isEqualTo(1);
    }

    @Test
    @DisplayName("recadrages-RG-0006 : seuls les prompts de la période sont comparés")
    void instructions_repetees_de_la_periode() {
        String consigne = "lance les tests avant de commiter et montre le résultat";
        Echange.Prompt horsPeriode = new Echange.Prompt(paris(11, 2, 10, 0), Optional.of("u-1"),
                new Position(Path.of("s1.jsonl"), 1), consigne);
        Echange.Prompt dansS1 = new Echange.Prompt(paris(12, 9, 10, 0), Optional.of("u-2"),
                new Position(Path.of("s1.jsonl"), 2), consigne);
        Echange.Prompt dansS2 = new Echange.Prompt(paris(12, 10, 10, 0), Optional.of("u-3"),
                new Position(Path.of("s2.jsonl"), 1), consigne);
        Echange.Prompt horsPeriodeS3 = new Echange.Prompt(paris(11, 3, 10, 0), Optional.of("u-4"),
                new Position(Path.of("s3.jsonl"), 1), consigne);
        journaux.add(journal("S1", "D:/dev/claude/dev-journal", horsPeriode, dansS1));
        journaux.add(journal("S2", "D:/dev/claude/dev-journal", dansS2));
        journaux.add(journal("S3", "D:/dev/claude/dev-journal", horsPeriodeS3));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.instructionsRepetees()).singleElement()
                .extracting(groupe -> groupe.prompts().stream().map(candidat -> candidat.prompt()).toList())
                .isEqualTo(List.of(dansS1, dansS2));
    }

    @Test
    @DisplayName("recadrages-RG-0008 : un revert dont la date d'auteur est hors de la période n'est pas relevé")
    void revert_hors_periode() {
        Path depotProjet = Path.of("D:/dev/claude/dev-journal");
        git.depots.add(depotProjet);
        journaux.add(journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0), "ajoute le cache")));
        CommitDetaille annule = commitDetaille("3f2a9c41d07b8e65a1c2d3e4f5a6b7c8d9e0f1a2", paris(11, 2, 10, 0),
                "feat: cache des sessions");
        CommitDetaille revertAncien = commitDetaille("1111111111111111111111111111111111111111", paris(11, 3, 10, 0),
                "Revert\n\nThis reverts commit 3f2a9c4.");
        CommitDetaille revertRecent = commitDetaille("2222222222222222222222222222222222222222", paris(12, 9, 10, 0),
                "Revert\n\nThis reverts commit 3f2a9c4.");
        git.commitsDetailles.put(depotProjet, List.of(annule, revertAncien, revertRecent));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.reverts()).extracting(revert -> revert.revert().commit())
                .containsExactly(revertRecent);
    }

    @Test
    @DisplayName("recadrages-RG-0008 : les dépôts lus sont les racines git des projets analysés, chacun une seule fois")
    void depots_lus() {
        Path depotProjet = Path.of("D:/dev/claude/dev-journal");
        git.depots.add(depotProjet);
        git.depots.add(Path.of("D:/dev/autre"));
        journaux.add(journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0), "ajoute le cache")));
        journaux.add(journal("S2", "D:/dev/claude/dev-journal/src", prompt(paris(12, 11, 10, 0), "corrige le cache")));
        journaux.add(journal("S3", "D:/dev/sans-git", prompt(paris(12, 11, 11, 0), "range les notes")));
        journaux.add(journal("S4", "D:/dev/autre", prompt(paris(11, 2, 10, 0), "hors période")));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(git.lus).containsExactly(depotProjet);
    }

    @Test
    @DisplayName("recadrages-RG-0008 : un projet sans dépôt git n'a pas de revert, sans échec du relevé")
    void projet_sans_depot() {
        journaux.add(journal("S1", "D:/dev/sans-git", prompt(paris(12, 10, 10, 0), "range les notes")));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.reverts()).isEmpty();
        assertThat(depot.releves).hasSize(1);
    }

    @Test
    @DisplayName("recadrages-RG-0009 : le nom d'un projet est le nom de son répertoire")
    void nom_de_projet() {
        journaux.add(journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0), "ajoute le cache")));
        journaux.add(journal("S2", "D:/dev/emploie", prompt(paris(12, 11, 10, 0), "corrige le cache")));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.nomsDesProjets()).containsOnly(
                entry(new Projet(Path.of("D:/dev/claude/dev-journal")), "dev-journal"),
                entry(new Projet(Path.of("D:/dev/emploie")), "emploie"));
    }

    @Test
    @DisplayName("recadrages-RG-0009 : deux projets du relevé de même nom de répertoire sont désignés par leur chemin complet")
    void projets_homonymes() {
        journaux.add(journal("S1", "D:/perso/outils", prompt(paris(12, 10, 10, 0), "ajoute le cache")));
        journaux.add(journal("S2", "D:/travail/outils", prompt(paris(12, 11, 10, 0), "corrige le cache")));
        journaux.add(journal("S3", "D:/dev/emploie", prompt(paris(12, 11, 11, 0), "range les notes")));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.nomsDesProjets()).containsOnly(
                entry(new Projet(Path.of("D:/perso/outils")), Path.of("D:/perso/outils").toString()),
                entry(new Projet(Path.of("D:/travail/outils")), Path.of("D:/travail/outils").toString()),
                entry(new Projet(Path.of("D:/dev/emploie")), "emploie"));
    }

    @Test
    @DisplayName("recadrages-RG-0009 : le relevé reçoit ses motifs mesurés, triés par sessions décroissant")
    void motifs_mesures_et_tries() {
        journaux.add(journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0), "ajoute le cache"),
                erreur(paris(12, 10, 10, 1), "a", "File does not exist."),
                erreur(paris(12, 10, 10, 2), "b", "File does not exist."),
                erreur(paris(12, 10, 10, 3), "c", "String to replace not found in file.")));
        journaux.add(journal("S2", "D:/dev/emploie", prompt(paris(12, 11, 10, 0), "corrige le cache"),
                erreur(paris(12, 11, 10, 1), "d", "String to replace not found in file.")));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.motifs()).extracting(mesure -> mesure.motif().traces().size(),
                        mesure -> mesure.recurrence().sessions(), mesure -> mesure.recurrence().projets().size())
                .containsExactly(tuple(2, 2, 2), tuple(2, 1, 1));
    }

    @Test
    @DisplayName("recadrages-RG-0010 : chaque occurrence cite le projet, l'identifiant et le titre affiché de la session, la date et l'heure locales, le chemin du fichier et le numéro de ligne")
    void situation_d_une_occurrence() {
        Echange.Prompt recadrage = new Echange.Prompt(paris(12, 8, 14, 2), Optional.empty(),
                new Position(Path.of("C:/sessions/S1.jsonl"), 142), "non, garde le nom Semaine");
        journaux.add(new JournalSession("S1", Optional.of(Path.of("D:/dev/claude/dev-journal")),
                List.of(prompt(paris(12, 8, 14, 0), "renomme la classe Semaine"), recadrage), Set.of(), 0,
                Optional.of("Renommage"), Optional.empty()));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.extraits()).singleElement().satisfies(extrait -> {
            assertThat(extrait.projet()).contains(new Projet(Path.of("D:/dev/claude/dev-journal")));
            assertThat(extrait.idSession()).isEqualTo("S1");
            assertThat(extrait.titreSession()).isEqualTo("Renommage");
            assertThat(extrait.moment()).isEqualTo(LocalDateTime.of(2026, 12, 8, 14, 2));
            assertThat(extrait.occurrence().position())
                    .isEqualTo(new Position(Path.of("C:/sessions/S1.jsonl"), 142));
        });
    }

    @Test
    @DisplayName("recadrages-RG-0010 : un recadrage du relevé porte son contexte, réponse et outils ; une autre occurrence n'en a pas")
    void contexte_d_un_recadrage() {
        journaux.add(journal("S1", "D:/dev/claude/dev-journal",
                prompt(paris(12, 8, 14, 0), "renomme la classe Semaine"),
                new Echange.AppelOutil(paris(12, 8, 14, 1), Optional.empty(), new Position(Path.of("s.jsonl"), 3), "t1",
                        "Edit", "src/Semaine.java"),
                reponse(paris(12, 8, 14, 2), "J'ai renommé la classe en SemaineForfait."),
                new Echange.Prompt(paris(12, 8, 14, 3), Optional.empty(), new Position(Path.of("s.jsonl"), 5),
                        "non, garde le nom Semaine"),
                new Echange.ResultatOutil(paris(12, 8, 14, 4), Optional.empty(), new Position(Path.of("s.jsonl"), 6),
                        "t9", new Resultat.Erreur("File does not exist."))));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.extraits()).extracting(Extrait::contexte).containsExactly(
                Optional.of(new Contexte(Optional.of("J'ai renommé la classe en SemaineForfait."),
                        List.of(new Signal.Outil("Edit", "src/Semaine.java")), 1)),
                Optional.empty());
    }

    @Test
    @DisplayName("recadrages-RG-0010 : une occurrence recopiée cite la position dans le fichier de la session d'origine")
    void occurrence_recopiee() {
        Path origine = Path.of("C:/sessions/S1.jsonl");
        Path copie = Path.of("C:/sessions/S2.jsonl");
        journaux.add(new JournalSession("S1", Optional.of(Path.of("D:/dev/claude/dev-journal")), List.of(
                new Echange.Prompt(paris(12, 8, 14, 0), Optional.of("u-1"), new Position(origine, 1), "renomme"),
                new Echange.Prompt(paris(12, 8, 14, 1), Optional.of("u-2"), new Position(origine, 5), "non, pas ça")),
                Set.of(), 0));
        journaux.add(new JournalSession("S2", Optional.of(Path.of("D:/dev/claude/dev-journal")), List.of(
                new Echange.Prompt(paris(12, 8, 14, 0), Optional.of("u-1"), new Position(copie, 1), "renomme"),
                new Echange.Prompt(paris(12, 8, 14, 1), Optional.of("u-2"), new Position(copie, 2), "non, pas ça"),
                new Echange.Prompt(paris(12, 9, 9, 0), Optional.of("u-3"), new Position(copie, 3), "continue")),
                Set.of("S1"), 0));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.extraits()).singleElement().satisfies(extrait -> {
            assertThat(extrait.idSession()).isEqualTo("S1");
            assertThat(extrait.occurrence().position()).isEqualTo(new Position(origine, 5));
        });
    }

    @Test
    @DisplayName("recadrages-RG-0007 : un prompt recopié par une session reprise ne forme pas une instruction répétée avec son original (ajouté en revue fonctionnelle, recadrages-FONC-01)")
    void prompt_recopie_pas_une_instruction_repetee() {
        String consigne = "lance les tests avant de commiter et montre le résultat";
        Path origine = Path.of("C:/sessions/S1.jsonl");
        Path copie = Path.of("C:/sessions/S2.jsonl");
        journaux.add(new JournalSession("S1", Optional.of(Path.of("D:/dev/claude/dev-journal")), List.of(
                new Echange.Prompt(paris(12, 8, 14, 0), Optional.of("u-1"), new Position(origine, 1), consigne)),
                Set.of(), 0));
        journaux.add(new JournalSession("S2", Optional.of(Path.of("D:/dev/claude/dev-journal")), List.of(
                new Echange.Prompt(paris(12, 8, 14, 0), Optional.of("u-1"), new Position(copie, 1), consigne),
                new Echange.Prompt(paris(12, 9, 9, 0), Optional.of("u-2"), new Position(copie, 2), "reprends le cadrage")),
                Set.of("S1"), 0));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.instructionsRepetees()).isEmpty();
    }

    @Test
    @DisplayName("recadrages-RG-0010 : le relevé reçoit le titre et le projet de chaque session analysée, et les réglages en vigueur (ajouté en route)")
    void sessions_citees_et_regles() {
        journaux.add(new JournalSession("S1", Optional.of(Path.of("D:/dev/claude/dev-journal")),
                List.of(prompt(paris(12, 10, 10, 0), "ajoute le cache")), Set.of(), 0, Optional.of("Cache"),
                Optional.empty()));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.sessions()).containsOnly(entry("S1",
                new SessionCitee("Cache", Optional.of(new Projet(Path.of("D:/dev/claude/dev-journal"))))));
        assertThat(miseEnForme.recu.regles()).isEqualTo(ReglesDuReleve.PAR_DEFAUT);
    }

    private static Echange erreur(Instant horodatage, String id, String message) {
        return new Echange.ResultatOutil(horodatage, Optional.empty(), new Position(Path.of("s.jsonl"), 2), id,
                new Resultat.Erreur(message));
    }

    private static CommitDetaille commitDetaille(String hash, Instant dateAuteur, String message) {
        return new CommitDetaille(new Commit(hash.substring(0, 7), dateAuteur, message.lines().findFirst().orElse(""),
                false), hash, message);
    }

    @Test
    @DisplayName("recadrages-RG-0001 : une occurrence horodatée hors de la période n'est pas relevée, même dans une session analysée")
    void occurrence_hors_periode() {
        Echange.Prompt horsPeriode = new Echange.Prompt(paris(11, 2, 10, 0), Optional.of("u-2"),
                new Position(Path.of("s1.jsonl"), 3), "non, pas ça");
        Echange.Prompt dansLaPeriode = new Echange.Prompt(paris(12, 10, 10, 0), Optional.of("u-3"),
                new Position(Path.of("s1.jsonl"), 4), "non, reprends");
        journaux.add(journal("S1", "D:/dev/claude/dev-journal", prompt(paris(11, 1, 10, 0), "ajoute le relevé"),
                horsPeriode, dansLaPeriode));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occurrences()).extracting(Occurrence::position)
                .containsExactly(dansLaPeriode.position());
    }

    @Test
    @DisplayName("recadrages-RG-0002 : le premier prompt d'une session est le premier de son fichier, même s'il est hors de la période")
    void premier_prompt_hors_periode() {
        Echange.Prompt recadrage = new Echange.Prompt(paris(12, 10, 10, 0), Optional.of("u-2"),
                new Position(Path.of("s1.jsonl"), 3), "non, reprends");
        journaux.add(journal("S1", "D:/dev/claude/dev-journal", prompt(paris(11, 1, 10, 0), "ajoute le relevé"),
                recadrage));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occurrences()).extracting(Occurrence::position)
                .containsExactly(recadrage.position());
    }

    @Test
    @DisplayName("recadrages-RG-0001 : une session sans répertoire de lancement est analysée et comptée sans projet")
    void session_sans_repertoire() {
        journaux.add(journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0), "ajoute le relevé")));
        journaux.add(new JournalSession("S2", Optional.empty(), List.of(prompt(paris(12, 10, 11, 0), "corrige")),
                Set.of(), 0));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.sessionsAnalysees()).isEqualTo(2);
        assertThat(miseEnForme.recu.projetsAnalyses()).isEqualTo(1);
    }

    @Test
    @DisplayName("recadrages-RG-0001 : le plus ancien prompt humain est le plus ancien des sessions analysées, même avant la période")
    void plus_ancien_prompt() {
        journaux.add(journal("S1", "D:/dev/claude/dev-journal", prompt(paris(11, 2, 9, 30), "reprends le cadrage"),
                prompt(paris(12, 10, 10, 0), "ajoute le relevé")));
        journaux.add(journal("S2", "D:/dev/emploie", prompt(paris(11, 19, 9, 30), "corrige le formulaire")));
        journaux.add(journal("S3", "D:/dev/emploie", prompt(paris(10, 1, 9, 30), "hors période")));

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.plusAncienPrompt()).hasValue(paris(11, 2, 9, 30));
    }

    @Test
    @DisplayName("recadrages-RG-0001 : sans session analysée, le plus ancien prompt humain est absent")
    void sans_session_pas_de_plus_ancien_prompt() {
        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.plusAncienPrompt()).isEmpty();
    }

    @Test
    @DisplayName("recadrages-RG-0001 : sans semaine désignée, la période se termine par la dernière semaine complète")
    void sans_semaine_designee() {
        produireReleve.produire(QUATRE);

        assertThat(miseEnForme.recu.periode())
                .isEqualTo(Periode.seTerminantLe(TREIZE_DECEMBRE, 4, ReglageReset.PAR_DEFAUT, PARIS));
    }

    @Test
    @DisplayName("recadrages-RG-0001 : une date désignée qui n'est pas une fin de semaine est ramenée à la fin de sa semaine")
    void date_ramenee_a_la_fin_de_sa_semaine() {
        Path fichier = produireReleve.produire(QUATRE, LocalDate.of(2026, 12, 10)).fichier();

        assertThat(miseEnForme.recu.periode())
                .isEqualTo(Periode.seTerminantLe(TREIZE_DECEMBRE, 4, ReglageReset.PAR_DEFAUT, PARIS));
        assertThat(fichier).isEqualTo(Path.of("2026-12-13-4s.md"));
    }

    @Test
    @DisplayName("recadrages-RG-0012 : les lignes ignorées sont additionnées sur les sessions analysées seulement, avec les fichiers illisibles")
    void lignes_ignorees_et_fichiers_illisibles() {
        journaux.add(new JournalSession("S1", Optional.of(Path.of("D:/dev/claude/dev-journal")),
                List.of(prompt(paris(12, 10, 10, 0), "ajoute le relevé")), Set.of(), 2));
        journaux.add(new JournalSession("S2", Optional.of(Path.of("D:/dev/emploie")),
                List.of(prompt(paris(12, 11, 10, 0), "corrige")), Set.of(), 1));
        journaux.add(new JournalSession("S3", Optional.of(Path.of("D:/dev/emploie")),
                List.of(prompt(paris(10, 1, 10, 0), "hors période")), Set.of(), 5));
        fichiersIllisibles = 1;

        produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.lignesIgnorees()).isEqualTo(3);
        assertThat(miseEnForme.recu.fichiersIllisibles()).isEqualTo(1);
    }

    @Test
    @DisplayName("recadrages-RG-0011 : un relevé dont la fin est antérieure à aujourd'hui moins la durée de conservation est supprimé")
    void conservation() {
        depot.releves.add(new ReleveExistant(LocalDate.of(2026, 8, 30), 4));
        depot.releves.add(new ReleveExistant(LocalDate.of(2026, 11, 29), 4));

        ReleveProduit produit = produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(depot.releves).containsExactly(new ReleveExistant(LocalDate.of(2026, 11, 29), 4),
                new ReleveExistant(TREIZE_DECEMBRE, 4));
        assertThat(produit.supprimes()).isEqualTo(1);
    }

    @Test
    @DisplayName("recadrages-RG-0011 : un relevé dont la fin est égale à la limite de conservation est gardé")
    void conservation_limite_incluse() {
        depot.releves.add(new ReleveExistant(LocalDate.of(2026, 9, 16), 4));

        ReleveProduit produit = produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(depot.releves).contains(new ReleveExistant(LocalDate.of(2026, 9, 16), 4));
        assertThat(produit.supprimes()).isZero();
    }

    @Test
    @DisplayName("recadrages-RG-0011 : le relevé qui vient d'être produit n'est jamais supprimé, même plus ancien que la limite")
    void conservation_epargne_le_produit() {
        ReleveProduit produit = produireReleve.produire(QUATRE, LocalDate.of(2026, 8, 30));

        assertThat(depot.releves).containsExactly(new ReleveExistant(LocalDate.of(2026, 8, 30), 4));
        assertThat(produit.supprimes()).isZero();
    }

    @Test
    @DisplayName("recadrages-RG-0011 : la conservation concerne les relevés de tous les nombres de semaines")
    void conservation_tous_nombres_de_semaines() {
        depot.releves.add(new ReleveExistant(LocalDate.of(2026, 8, 30), 1));
        depot.releves.add(new ReleveExistant(LocalDate.of(2026, 8, 30), 12));

        ReleveProduit produit = produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(depot.releves).containsExactly(new ReleveExistant(TREIZE_DECEMBRE, 4));
        assertThat(produit.supprimes()).isEqualTo(2);
    }

    @Test
    @DisplayName("recadrages-RG-0011 : le résultat rend le nombre de relevés qu'on n'a pas pu supprimer")
    void conservation_suppression_empechee() {
        depot.releves.add(new ReleveExistant(LocalDate.of(2026, 8, 30), 4));
        depot.releves.add(new ReleveExistant(LocalDate.of(2026, 8, 23), 4));
        depot.verrouilles.add(new ReleveExistant(LocalDate.of(2026, 8, 30), 4));

        ReleveProduit produit = produireReleve.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(produit.supprimes()).isEqualTo(1);
        assertThat(produit.nonSupprimes()).isEqualTo(1);
    }

    private static final class GitEnMemoire implements HistoriqueGit {
        private final List<Path> depots = new ArrayList<>();
        private final Map<Path, List<CommitDetaille>> commitsDetailles = new HashMap<>();
        private final List<Path> lus = new ArrayList<>();

        @Override
        public Optional<List<CommitDetaille>> commitsDetailles(Path depot) {
            lus.add(depot);
            return Optional.ofNullable(commitsDetailles.get(depot));
        }

        @Override
        public Optional<Path> racineDepot(Path repertoire) {
            return depots.stream().filter(repertoire::startsWith).findFirst();
        }

        @Override
        public Optional<List<Commit>> commits(Path depot) {
            return Optional.empty();
        }
    }

    private static final class MiseEnFormeEnMemoire implements MiseEnFormeReleve {
        private Releve recu;

        @Override
        public String mettreEnForme(Releve releve) {
            recu = releve;
            return "relevé";
        }
    }

    private static final class DepotEnMemoire implements DepotReleves {
        private final List<ReleveExistant> releves = new ArrayList<>();
        private final List<ReleveExistant> verrouilles = new ArrayList<>();

        @Override
        public Path ecrire(LocalDate dateFin, int semaines, String contenu) {
            ReleveExistant ecrit = new ReleveExistant(dateFin, semaines);
            if (!releves.contains(ecrit)) {
                releves.add(ecrit);
            }
            return Path.of(dateFin + "-" + semaines + "s.md");
        }

        @Override
        public List<ReleveExistant> lister() {
            return List.copyOf(releves);
        }

        @Override
        public boolean supprimer(ReleveExistant releve) {
            if (verrouilles.contains(releve)) {
                return false;
            }
            releves.remove(releve);
            return true;
        }
    }
}
