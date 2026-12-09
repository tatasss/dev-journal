package dev.journal.application;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.application.port.LectureSessions;
import dev.journal.application.port.DepotRapports;
import dev.journal.application.port.HistoriqueGit;
import dev.journal.domaine.Commit;
import dev.journal.domaine.Projet;
import dev.journal.domaine.PromptHumain;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Session;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LancementProgrammeTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final Projet DEV_JOURNAL = new Projet(Path.of("D:\\dev\\claude\\dev-journal"));
    private static final Projet EMPLOIE = new Projet(Path.of("D:\\dev\\emploie"));
    private static final Projet LOLDLE = new Projet(Path.of("D:\\dev\\claude\\loldle"));
    private static final LocalDate DIMANCHE_13 = LocalDate.of(2026, 12, 13);

    private final List<Session> sessions = new ArrayList<>();
    private final DepotEnMemoire depot = new DepotEnMemoire();
    /** Échecs consignés, sous la forme « instant échec ». */
    private final List<String> journal = new ArrayList<>();

    @Test
    @DisplayName("RG-0012 : pour la dernière semaine complète, un rapport par projet ayant une session dans la semaine")
    void un_rapport_par_projet_actif() {
        session("S1", DEV_JOURNAL, LocalDateTime.of(2026, 12, 10, 10, 0));
        session("S2", EMPLOIE, LocalDateTime.of(2026, 12, 11, 10, 0));
        session("S3", LOLDLE, LocalDateTime.of(2026, 12, 2, 10, 0));

        lancement(LocalDateTime.of(2026, 12, 13, 11, 1)).lancer();

        assertThat(depot.projetsAyantUnRapportLe(DIMANCHE_13)).containsExactlyInAnyOrder(DEV_JOURNAL, EMPLOIE);
    }

    @Test
    @DisplayName("RG-0012 : les semaines manquées sont rattrapées depuis la plus ancienne session, dans l'ordre")
    void semaines_manquees_rattrapees() {
        session("S1", DEV_JOURNAL, LocalDateTime.of(2026, 12, 3, 10, 0), LocalDateTime.of(2026, 12, 17, 10, 0));
        session("S2", EMPLOIE, LocalDateTime.of(2026, 12, 10, 10, 0));

        List<RapportProduit> produits = lancement(LocalDateTime.of(2026, 12, 22, 9, 0)).lancer().produits();

        assertThat(depot.ecritures).containsExactly(
                "dev-journal/2026-12-06", "emploie/2026-12-13", "dev-journal/2026-12-20");
        assertThat(produits).hasSize(3);
    }

    @Test
    @DisplayName("RG-0012 : un rapport déjà existant n'est pas reproduit")
    void rapport_existant_pas_reproduit() {
        session("S1", DEV_JOURNAL, LocalDateTime.of(2026, 12, 10, 10, 0));
        session("S2", EMPLOIE, LocalDateTime.of(2026, 12, 11, 10, 0));
        depot.existe(DEV_JOURNAL, DIMANCHE_13);

        List<RapportProduit> produits = lancement(LocalDateTime.of(2026, 12, 13, 11, 1)).lancer().produits();

        assertThat(depot.ecritures).containsExactly("emploie/2026-12-13");
        assertThat(produits).hasSize(1);
    }

    @Test
    @DisplayName("RG-0012 : la semaine en cours, incomplète, n'est jamais produite")
    void semaine_en_cours_pas_produite() {
        session("S1", DEV_JOURNAL, LocalDateTime.of(2026, 12, 10, 10, 0));

        List<RapportProduit> produits = lancement(LocalDateTime.of(2026, 12, 13, 10, 59)).lancer().produits();

        assertThat(produits).isEmpty();
        assertThat(depot.ecritures).isEmpty();
    }

    @Test
    @DisplayName("RG-0012 : une semaine plus ancienne que la durée de conservation n'est pas produite")
    void semaine_hors_conservation_pas_produite() {
        session("S1", DEV_JOURNAL, LocalDateTime.of(2026, 9, 17, 10, 0), LocalDateTime.of(2026, 9, 24, 10, 0));

        lancement(LocalDateTime.of(2026, 12, 22, 9, 0)).lancer();

        assertThat(depot.ecritures).containsExactly("dev-journal/2026-09-27");
    }

    @Test
    @DisplayName("RG-0012 : sans aucune session, rien n'est produit, sans erreur")
    void sans_session_rien_produit() {
        sessions.add(new Session("sans-repertoire", Optional.empty(),
                List.of(new PromptHumain(LocalDateTime.of(2026, 12, 10, 10, 0).atZone(PARIS).toInstant()))));

        assertThat(lancement(LocalDateTime.of(2026, 12, 13, 11, 1)).lancer().produits()).isEmpty();
        assertThat(depot.ecritures).isEmpty();
    }

    @Test
    @DisplayName("RG-0012 (rapportHebdo-TECH-15) : l'échec d'un projet n'empêche pas les rapports des autres projets")
    void echec_d_un_projet_isole() {
        session("S1", DEV_JOURNAL, LocalDateTime.of(2026, 12, 10, 10, 0));
        session("S2", EMPLOIE, LocalDateTime.of(2026, 12, 11, 10, 0));
        depot.echoueEnEcrivant(DEV_JOURNAL);

        lancement(LocalDateTime.of(2026, 12, 13, 11, 1)).lancer();

        assertThat(depot.projetsAyantUnRapportLe(DIMANCHE_13)).containsExactly(EMPLOIE);
    }

    @Test
    @DisplayName("RG-0012 (rapportHebdo-TECH-15) : l'échec rendu porte le projet, la date de fin et la cause")
    void echec_rendu() {
        session("S1", DEV_JOURNAL, LocalDateTime.of(2026, 12, 10, 10, 0));
        depot.echoueEnEcrivant(DEV_JOURNAL);

        Lancement lancement = lancement(LocalDateTime.of(2026, 12, 13, 11, 1)).lancer();

        assertThat(lancement.echecs()).containsExactly(new EchecProduction(DEV_JOURNAL, DIMANCHE_13,
                "java.io.IOException: Écriture du rapport impossible : disque plein"));
    }

    @Test
    @DisplayName("RG-0012 (rapportHebdo-TECH-15) : chaque échec est consigné au journal, à l'heure du lancement")
    void echec_consigne() {
        session("S1", DEV_JOURNAL, LocalDateTime.of(2026, 12, 10, 10, 0));
        depot.echoueEnEcrivant(DEV_JOURNAL);

        lancement(LocalDateTime.of(2026, 12, 13, 11, 1)).lancer();

        assertThat(journal).containsExactly(LocalDateTime.of(2026, 12, 13, 11, 1).atZone(PARIS).toInstant() + " "
                + new EchecProduction(DEV_JOURNAL, DIMANCHE_13,
                        "java.io.IOException: Écriture du rapport impossible : disque plein"));
    }

    @Test
    @DisplayName("RG-0012 (rapportHebdo-TECH-15) : un échec sur une semaine n'empêche pas le rattrapage des suivantes")
    void echec_d_une_semaine_isole() {
        session("S1", DEV_JOURNAL, LocalDateTime.of(2026, 12, 3, 10, 0), LocalDateTime.of(2026, 12, 10, 10, 0));
        depot.echoueEnEcrivant(DEV_JOURNAL, LocalDate.of(2026, 12, 6));

        lancement(LocalDateTime.of(2026, 12, 13, 11, 1)).lancer();

        assertThat(depot.ecritures).containsExactly("dev-journal/2026-12-13");
    }

    @Test
    @DisplayName("RG-0012 : rien n'est consigné au journal quand tous les rapports sont produits")
    void aucun_echec_rien_consigne() {
        session("S1", DEV_JOURNAL, LocalDateTime.of(2026, 12, 10, 10, 0));
        session("S2", EMPLOIE, LocalDateTime.of(2026, 12, 11, 10, 0));

        Lancement lancement = lancement(LocalDateTime.of(2026, 12, 13, 11, 1)).lancer();

        assertThat(lancement.echecs()).isEmpty();
        assertThat(journal).isEmpty();
    }

    private LancementProgramme lancement(LocalDateTime maintenant) {
        Clock horloge = Clock.fixed(maintenant.atZone(PARIS).toInstant(), PARIS);
        RattachementProjet rattachement = new RattachementProjet(() -> new LectureSessions(sessions, 0), new SansDepotGit());
        Period conservation = Period.ofMonths(3);
        ProduireRapport produireRapport = new ProduireRapport(horloge, ReglageReset.PAR_DEFAUT, rattachement,
                new SansDepotGit(), rapport -> "rapport", depot, conservation);
        return new LancementProgramme(horloge, ReglageReset.PAR_DEFAUT, rattachement, produireRapport, depot,
                conservation, (instant, echec) -> journal.add(instant + " " + echec));
    }

    private void session(String id, Projet projet, LocalDateTime... prompts) {
        sessions.add(new Session(id, Optional.of(projet.chemin()), Arrays.stream(prompts)
                .map(moment -> new PromptHumain(moment.atZone(PARIS).toInstant()))
                .toList()));
    }

    /** Aucun répertoire n'est dans un dépôt git : chaque projet est son répertoire de lancement. */
    private static final class SansDepotGit implements HistoriqueGit {

        @Override
        public Optional<Path> racineDepot(Path repertoire) {
            return Optional.empty();
        }

        @Override
        public Optional<List<Commit>> commits(Path depot) {
            return Optional.empty();
        }
    }

    /** Rapports présents, par projet ; chaque écriture est comptée. */
    private static final class DepotEnMemoire implements DepotRapports {
        final Map<Projet, SortedSet<LocalDate>> rapports = new HashMap<>();
        final List<String> ecritures = new ArrayList<>();
        final Set<Projet> enEchec = new HashSet<>();
        final Set<String> semainesEnEchec = new HashSet<>();

        /** L'écriture des rapports de ce projet échoue, comme un disque plein ou un dossier inaccessible. */
        void echoueEnEcrivant(Projet projet) {
            enEchec.add(projet);
        }

        /** Seule l'écriture de ce rapport-là échoue. */
        void echoueEnEcrivant(Projet projet, LocalDate dateFin) {
            semainesEnEchec.add(projet.chemin().getFileName() + "/" + dateFin);
        }

        void existe(Projet projet, LocalDate dateFin) {
            rapports.computeIfAbsent(projet, p -> new TreeSet<>()).add(dateFin);
        }

        List<Projet> projetsAyantUnRapportLe(LocalDate dateFin) {
            return rapports.entrySet().stream()
                    .filter(entree -> entree.getValue().contains(dateFin))
                    .map(Map.Entry::getKey)
                    .toList();
        }

        @Override
        public Path ecrire(Projet projet, LocalDate dateFin, String contenu) {
            if (enEchec.contains(projet) || semainesEnEchec.contains(projet.chemin().getFileName() + "/" + dateFin)) {
                throw new UncheckedIOException(new IOException("Écriture du rapport impossible : disque plein"));
            }
            existe(projet, dateFin);
            ecritures.add(projet.chemin().getFileName() + "/" + dateFin);
            return projet.chemin().resolve(dateFin + ".md");
        }

        @Override
        public List<LocalDate> lister(Projet projet) {
            return List.copyOf(rapports.getOrDefault(projet, new TreeSet<>()));
        }

        @Override
        public boolean supprimer(Projet projet, LocalDate dateFin) {
            return rapports.getOrDefault(projet, new TreeSet<>()).remove(dateFin);
        }
    }
}
