package dev.journal.persistance.fichiers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import dev.journal.domaine.Projet;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FichiersDepotRapportsTest {

    @TempDir
    Path dossierCentral;

    @Test
    @DisplayName("RG-0010 : le rapport est écrit dans <dossier central>/<nom du répertoire du projet>/<date de fin>.md")
    void ecrit_sous_le_nom_du_repertoire_du_projet() {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);
        Projet projet = new Projet(Path.of("D", "dev", "claude", "dev-journal"));

        Path emplacement = depot.ecrire(projet, LocalDate.of(2026, 12, 6), "contenu du rapport");

        Path attendu = dossierCentral.resolve("dev-journal").resolve("2026-12-06.md");
        assertThat(emplacement).isEqualTo(attendu);
        assertThat(attendu).hasContent("contenu du rapport").usingCharset(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("RG-0010 : relancer le rapport d'une semaine remplace le fichier, sans reste de l'ancien contenu")
    void relancer_remplace_le_fichier() {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);
        Projet projet = new Projet(Path.of("D", "dev", "claude", "dev-journal"));
        depot.ecrire(projet, LocalDate.of(2026, 12, 6), "ancien rapport, nettement plus long que le nouveau");

        Path emplacement = depot.ecrire(projet, LocalDate.of(2026, 12, 6), "nouveau");

        assertThat(emplacement).hasContent("nouveau").usingCharset(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("RG-0010 : un second projet au même nom de répertoire reçoit le nom préfixé par son parent")
    void collision_prefixe_par_le_parent() {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);

        Path premier = depot.ecrire(new Projet(Path.of("D:\\a\\api")), LocalDate.of(2026, 12, 6), "rapport de a");
        Path second = depot.ecrire(new Projet(Path.of("D:\\b\\api")), LocalDate.of(2026, 12, 6), "rapport de b");

        assertThat(premier).isEqualTo(dossierCentral.resolve("api").resolve("2026-12-06.md"));
        assertThat(premier).hasContent("rapport de a").usingCharset(StandardCharsets.UTF_8);
        assertThat(second).isEqualTo(dossierCentral.resolve("b-api").resolve("2026-12-06.md"));
    }

    @Test
    @DisplayName("RG-0010 : le nom attribué ne change plus, même relu par un nouveau dépôt")
    void nom_stable_entre_deux_lancements() {
        FichiersDepotRapports premierLancement = new FichiersDepotRapports(dossierCentral);
        premierLancement.ecrire(new Projet(Path.of("D:\\a\\api")), LocalDate.of(2026, 11, 29), "a");
        premierLancement.ecrire(new Projet(Path.of("D:\\b\\api")), LocalDate.of(2026, 11, 29), "b");

        // Ordre inversé : sans registre, D:\b\api prendrait « api ».
        FichiersDepotRapports secondLancement = new FichiersDepotRapports(dossierCentral);
        Path b = secondLancement.ecrire(new Projet(Path.of("D:\\b\\api")), LocalDate.of(2026, 12, 6), "b");
        Path a = secondLancement.ecrire(new Projet(Path.of("D:\\a\\api")), LocalDate.of(2026, 12, 6), "a");

        assertThat(b).isEqualTo(dossierCentral.resolve("b-api").resolve("2026-12-06.md"));
        assertThat(a).isEqualTo(dossierCentral.resolve("api").resolve("2026-12-06.md"));
    }

    @Test
    @DisplayName("RG-0010 : si le nom préfixé est pris aussi, on remonte d'un parent de plus")
    void collision_du_nom_prefixe() {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);
        LocalDate dimanche = LocalDate.of(2026, 12, 6);

        depot.ecrire(new Projet(Path.of("D:\\a\\api")), dimanche, "api");
        depot.ecrire(new Projet(Path.of("D:\\x\\a\\api")), dimanche, "a-api");
        Path troisieme = depot.ecrire(new Projet(Path.of("D:\\y\\a\\api")), dimanche, "y-a-api");

        assertThat(troisieme).isEqualTo(dossierCentral.resolve("y-a-api").resolve("2026-12-06.md"));
    }

    @Test
    @DisplayName("RG-0010 : la lettre du lecteur compte comme dernier parent")
    void lettre_du_lecteur() {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);
        LocalDate dimanche = LocalDate.of(2026, 12, 6);

        depot.ecrire(new Projet(Path.of("D:\\api")), dimanche, "D");
        Path second = depot.ecrire(new Projet(Path.of("E:\\api")), dimanche, "E");

        assertThat(second).isEqualTo(dossierCentral.resolve("e-api").resolve("2026-12-06.md"));
    }

    @Test
    @DisplayName("RG-0011 : les rapports d'un projet sont listés par date ; les autres fichiers sont ignorés")
    void liste_les_rapports_du_projet() throws IOException {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);
        Projet projet = new Projet(Path.of("D:\\dev\\claude\\dev-journal"));
        depot.ecrire(projet, LocalDate.of(2026, 12, 6), "récent");
        depot.ecrire(projet, LocalDate.of(2026, 7, 26), "ancien");
        depot.ecrire(new Projet(Path.of("D:\\dev\\autre")), LocalDate.of(2026, 10, 4), "autre projet");
        Path dossier = dossierCentral.resolve("dev-journal");
        for (String autre : List.of("notes.md", "2026-13-45.md", "2026-10-04.txt", "2026-10-04.md.bak")) {
            Files.writeString(dossier.resolve(autre), "à garder", StandardCharsets.UTF_8);
        }

        assertThat(depot.lister(projet)).containsExactly(LocalDate.of(2026, 7, 26), LocalDate.of(2026, 12, 6));
    }

    @Test
    @DisplayName("RG-0011 : supprimer efface le rapport de cette date, et lui seul")
    void supprime_le_rapport_d_une_date() {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);
        Projet projet = new Projet(Path.of("D:\\dev\\claude\\dev-journal"));
        Path ancien = depot.ecrire(projet, LocalDate.of(2026, 7, 26), "ancien");
        Path recent = depot.ecrire(projet, LocalDate.of(2026, 12, 6), "récent");

        depot.supprimer(projet, LocalDate.of(2026, 7, 26));

        assertThat(ancien).doesNotExist();
        assertThat(recent).exists();
    }

    @Test
    @DisplayName("RG-0010 : le registre relu conserve les chemins Windows tels quels")
    void registre_conserve_les_chemins_windows() {
        Projet particulier = new Projet(Path.of("D:\\dev\\mes projets\\café=1\\api"));
        Projet autre = new Projet(Path.of("D:\\b\\api"));
        new FichiersDepotRapports(dossierCentral).ecrire(autre, LocalDate.of(2026, 11, 29), "1");
        new FichiersDepotRapports(dossierCentral).ecrire(particulier, LocalDate.of(2026, 11, 29), "2");

        Path relu = new FichiersDepotRapports(dossierCentral).ecrire(particulier, LocalDate.of(2026, 12, 6), "3");

        assertThat(relu).isEqualTo(dossierCentral.resolve("café=1-api").resolve("2026-12-06.md"));
    }

    @Test
    @DisplayName("RG-0010 (rapportHebdo-TECH-02) : le même projet écrit avec une autre casse garde son sous-dossier")
    void meme_projet_avec_une_autre_casse() {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);
        depot.ecrire(new Projet(Path.of("D:\\dev\\claude")), LocalDate.of(2026, 11, 29), "1");

        Path relu = depot.ecrire(new Projet(Path.of("d:\\dev\\claude")), LocalDate.of(2026, 12, 6), "2");

        assertThat(relu).isEqualTo(dossierCentral.resolve("claude").resolve("2026-12-06.md"));
    }

    @Test
    @DisplayName("RG-0010-CA-04 (rapportHebdo-TECH-04) : un projet à la racine d'un lecteur est rangé sous la lettre du lecteur")
    void projet_a_la_racine_d_un_lecteur() {
        Path emplacement = new FichiersDepotRapports(dossierCentral)
                .ecrire(new Projet(Path.of("D:\\")), LocalDate.of(2026, 12, 6), "1");

        assertThat(emplacement).isEqualTo(dossierCentral.resolve("d").resolve("2026-12-06.md"));
        assertThat(emplacement).isRegularFile();
    }

    @Test
    @DisplayName("RG-0010 : un projet nommé comme la lettre d'un lecteur déjà attribuée reçoit le nom préfixé par son parent")
    void projet_au_nom_de_la_racine() {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);
        depot.ecrire(new Projet(Path.of("D:\\")), LocalDate.of(2026, 11, 29), "racine");

        Path emplacement = depot.ecrire(new Projet(Path.of("D:\\x\\d")), LocalDate.of(2026, 12, 6), "projet d");

        assertThat(emplacement).isEqualTo(dossierCentral.resolve("x-d").resolve("2026-12-06.md"));
    }

    @Test
    @DisplayName("RG-0010-CA-05 (rapportHebdo-TECH-14) : tous les préfixes pris, le nom reçoit le suffixe -2")
    void suffixe_quand_tous_les_prefixes_sont_pris() {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);
        depot.ecrire(new Projet(Path.of("D:\\a\\api")), LocalDate.of(2026, 11, 29), "api");
        depot.ecrire(new Projet(Path.of("D:\\d\\api")), LocalDate.of(2026, 11, 29), "d-api");

        Path emplacement = depot.ecrire(new Projet(Path.of("D:\\api")), LocalDate.of(2026, 12, 6), "projet");

        assertThat(emplacement).isEqualTo(dossierCentral.resolve("d-api-2").resolve("2026-12-06.md"));
    }

    @Test
    @DisplayName("RG-0010 (rapportHebdo-TECH-14) : le suffixe -2 pris aussi, le nom reçoit le plus petit suffixe libre")
    void plus_petit_suffixe_libre() {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);
        depot.ecrire(new Projet(Path.of("D:\\a\\api")), LocalDate.of(2026, 11, 29), "api");
        depot.ecrire(new Projet(Path.of("D:\\d\\api")), LocalDate.of(2026, 11, 29), "d-api");
        depot.ecrire(new Projet(Path.of("D:\\d-api-2")), LocalDate.of(2026, 11, 29), "répertoire nommé d-api-2");

        Path emplacement = depot.ecrire(new Projet(Path.of("D:\\api")), LocalDate.of(2026, 12, 6), "projet");

        assertThat(emplacement).isEqualTo(dossierCentral.resolve("d-api-3").resolve("2026-12-06.md"));
    }

    @Test
    @DisplayName("RG-0010 (recadrages Q11) : un nom qui commence par _ est réservé, le projet reçoit le nom préfixé par son parent")
    void nom_reserve_prefixe_par_le_parent() {
        Path emplacement = new FichiersDepotRapports(dossierCentral)
                .ecrire(new Projet(Path.of("D:\\dev\\_outils")), LocalDate.of(2026, 12, 6), "projet");

        assertThat(emplacement).isEqualTo(dossierCentral.resolve("dev-_outils").resolve("2026-12-06.md"));
    }

    @Test
    @DisplayName("RG-0010 (recadrages Q11) : un nom préfixé qui commence encore par _ est réservé aussi, on remonte d'un parent")
    void nom_prefixe_reserve_aussi() {
        Path emplacement = new FichiersDepotRapports(dossierCentral)
                .ecrire(new Projet(Path.of("D:\\_a\\_outils")), LocalDate.of(2026, 12, 6), "projet");

        assertThat(emplacement).isEqualTo(dossierCentral.resolve("d-_a-_outils").resolve("2026-12-06.md"));
    }

    @Test
    @DisplayName("RG-0010 (recadrages Q11) : un projet en _ à la racine d'un lecteur est préfixé par la lettre du lecteur")
    void nom_reserve_a_la_racine_d_un_lecteur() {
        Path emplacement = new FichiersDepotRapports(dossierCentral)
                .ecrire(new Projet(Path.of("D:\\_outils")), LocalDate.of(2026, 12, 6), "projet");

        assertThat(emplacement).isEqualTo(dossierCentral.resolve("d-_outils").resolve("2026-12-06.md"));
    }

    @Test
    @DisplayName("RG-0010 (recadrages Q11) : deux projets en _ de même nom reçoivent chacun leur nom préfixé")
    void deux_noms_reserves_de_meme_nom() {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);

        Path premier = depot.ecrire(new Projet(Path.of("D:\\a\\_outils")), LocalDate.of(2026, 12, 6), "a");
        Path second = depot.ecrire(new Projet(Path.of("D:\\b\\_outils")), LocalDate.of(2026, 12, 6), "b");

        assertThat(premier).isEqualTo(dossierCentral.resolve("a-_outils").resolve("2026-12-06.md"));
        assertThat(second).isEqualTo(dossierCentral.resolve("b-_outils").resolve("2026-12-06.md"));
    }

    @Test
    @DisplayName("RG-0010 : un nom en _ attribué avant la réservation est gardé, un nom attribué ne change plus")
    void nom_reserve_deja_attribue_garde() throws IOException {
        Properties registre = new Properties();
        registre.setProperty(Path.of("D:\\dev\\_outils").toString(), "_outils");
        try (Writer redacteur = Files.newBufferedWriter(dossierCentral.resolve("projets.properties"), StandardCharsets.UTF_8)) {
            registre.store(redacteur, null);
        }

        Path emplacement = new FichiersDepotRapports(dossierCentral)
                .ecrire(new Projet(Path.of("D:\\dev\\_outils")), LocalDate.of(2026, 12, 6), "projet");

        assertThat(emplacement).isEqualTo(dossierCentral.resolve("_outils").resolve("2026-12-06.md"));
    }

    @Test
    @DisplayName("RG-0011 (rapportHebdo-TECH-06) : un ancien rapport ouvert par un autre programme ne fait pas échouer la suppression")
    void ancien_rapport_ouvert_ailleurs() throws IOException {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);
        Projet projet = new Projet(Path.of("D:\\dev\\claude\\dev-journal"));
        Path ancien = depot.ecrire(projet, LocalDate.of(2026, 7, 26), "ancien");

        // FileInputStream ouvre sans partage de suppression sous Windows, comme un éditeur qui garde le fichier.
        try (var ouvert = new java.io.FileInputStream(ancien.toFile())) {
            assertThat(ouvert).isNotNull();
            assertThatCode(() -> depot.supprimer(projet, LocalDate.of(2026, 7, 26))).doesNotThrowAnyException();
        }
    }

    @Test
    @DisplayName("RG-0011 : une suppression empêchée par un autre programme est signalée et le rapport reste en place")
    void suppression_empechee_signalee() throws IOException {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);
        Projet projet = new Projet(Path.of("D:\\dev\\claude\\dev-journal"));
        Path ancien = depot.ecrire(projet, LocalDate.of(2026, 7, 26), "ancien");

        try (var ouvert = new java.io.FileInputStream(ancien.toFile())) {
            assertThat(ouvert).isNotNull();
            assertThat(depot.supprimer(projet, LocalDate.of(2026, 7, 26))).isFalse();
        }
        assertThat(ancien).exists();
    }

    @Test
    @DisplayName("RG-0011 : une suppression réussie est signalée")
    void suppression_reussie_signalee() {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);
        Projet projet = new Projet(Path.of("D:\\dev\\claude\\dev-journal"));
        Path ancien = depot.ecrire(projet, LocalDate.of(2026, 7, 26), "ancien");

        assertThat(depot.supprimer(projet, LocalDate.of(2026, 7, 26))).isTrue();
        assertThat(ancien).doesNotExist();
    }
}
