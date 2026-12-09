package dev.journal.adaptateur.config;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.ReglageReset;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.Period;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ConfigurationPropertiesTest {

    @TempDir
    Path dossierCentral;

    @Test
    @DisplayName("RG-0001 : sans fichier de configuration, le reset est le dimanche à 11:00")
    void sans_fichier_reset_par_defaut() {
        ConfigurationProperties configuration = new ConfigurationProperties(dossierCentral.resolve("config.properties"));

        assertThat(configuration.reglageReset()).isEqualTo(ReglageReset.PAR_DEFAUT);
    }

    @Test
    @DisplayName("RG-0001 : semaine.reset.jour=lundi et semaine.reset.heure=09:00 règlent le reset le lundi à 09:00")
    void jour_et_heure_lus_dans_le_fichier() throws IOException {
        ConfigurationProperties configuration = configuration(
                "semaine.reset.jour=lundi",
                "semaine.reset.heure=09:00");

        assertThat(configuration.reglageReset()).isEqualTo(new ReglageReset(DayOfWeek.MONDAY, LocalTime.of(9, 0)));
    }

    @Test
    @DisplayName("RG-0001 : un fichier de configuration sans les clés du reset garde le dimanche à 11:00")
    void fichier_sans_les_cles_du_reset() throws IOException {
        ConfigurationProperties configuration = configuration("autre.parametre=valeur");

        assertThat(configuration.reglageReset()).isEqualTo(ReglageReset.PAR_DEFAUT);
    }

    @Test
    @DisplayName("RG-0001 : avec seulement semaine.reset.jour=samedi, le reset est le samedi à 11:00")
    void seul_le_jour_est_donne() throws IOException {
        ConfigurationProperties configuration = configuration("semaine.reset.jour=samedi");

        assertThat(configuration.reglageReset()).isEqualTo(new ReglageReset(DayOfWeek.SATURDAY, LocalTime.of(11, 0)));
    }

    @Test
    @DisplayName("RG-0001 (Q8) : une heure illisible prend la valeur par défaut, le jour reste celui du fichier")
    void heure_illisible() throws IOException {
        ConfigurationProperties configuration = configuration(
                "semaine.reset.jour=lundi",
                "semaine.reset.heure=11h");

        assertThat(configuration.reglageReset()).isEqualTo(new ReglageReset(DayOfWeek.MONDAY, LocalTime.of(11, 0)));
    }

    @Test
    @DisplayName("RG-0001 (Q8) : un jour illisible prend la valeur par défaut, l'heure reste celle du fichier")
    void jour_illisible() throws IOException {
        ConfigurationProperties configuration = configuration(
                "semaine.reset.jour=dimange",
                "semaine.reset.heure=09:00");

        assertThat(configuration.reglageReset()).isEqualTo(new ReglageReset(DayOfWeek.SUNDAY, LocalTime.of(9, 0)));
    }

    @Test
    @DisplayName("RG-0001 (Q8) : une valeur illisible produit un avertissement citant la clé, la valeur lue et la valeur retenue")
    void avertissement_pour_une_valeur_illisible() throws IOException {
        ConfigurationProperties configuration = configuration("semaine.reset.heure=11h");

        configuration.reglageReset();

        assertThat(configuration.avertissements()).singleElement()
                .asString().contains("semaine.reset.heure", "11h", "11:00");
    }

    @Test
    @DisplayName("RG-0001 (Q8) : un jour illisible produit un avertissement citant la clé, la valeur lue et la valeur retenue")
    void avertissement_pour_un_jour_illisible() throws IOException {
        ConfigurationProperties configuration = configuration("semaine.reset.jour=dimange");

        configuration.reglageReset();

        assertThat(configuration.avertissements()).singleElement()
                .asString().contains("semaine.reset.jour", "dimange", "dimanche");
    }

    @Test
    @DisplayName("RG-0011 : sans paramètre, les rapports sont conservés 3 mois")
    void conservation_par_defaut() throws IOException {
        assertThat(new ConfigurationProperties(dossierCentral.resolve("config.properties")).conservation())
                .isEqualTo(Period.ofMonths(3));
        assertThat(configuration("autre.parametre=valeur").conservation()).isEqualTo(Period.ofMonths(3));
    }

    @Test
    @DisplayName("RG-0011 : rapports.conservation.mois=6 conserve les rapports 6 mois")
    void conservation_lue_dans_le_fichier() throws IOException {
        assertThat(configuration("rapports.conservation.mois= 6 ").conservation()).isEqualTo(Period.ofMonths(6));
    }

    @ParameterizedTest
    @ValueSource(strings = {"trois", "2.5", "0", "-1"})
    @DisplayName("RG-0011 (Q8) : une durée illisible, nulle ou négative donne 3 mois et un avertissement")
    void conservation_illisible(String valeur) throws IOException {
        ConfigurationProperties configuration = configuration("rapports.conservation.mois=" + valeur);

        assertThat(configuration.conservation()).isEqualTo(Period.ofMonths(3));
        assertThat(configuration.avertissements()).singleElement()
                .asString().contains("rapports.conservation.mois", "« " + valeur + " »", "3");
    }

    @Test
    @DisplayName("Q8 (rapportHebdo-TECH-03) : un fichier enregistré en ANSI, accent dans un commentaire, reste lisible")
    void fichier_enregistre_en_ansi() throws IOException {
        Path fichier = dossierCentral.resolve("config.properties");
        Files.writeString(fichier, "# réglage du reset\nsemaine.reset.jour=lundi\n", StandardCharsets.ISO_8859_1);

        assertThat(new ConfigurationProperties(fichier).reglageReset().jour()).isEqualTo(DayOfWeek.MONDAY);
    }

    private ConfigurationProperties configuration(String... lignes) throws IOException {
        Path fichier = dossierCentral.resolve("config.properties");
        Files.write(fichier, List.of(lignes), StandardCharsets.UTF_8);
        return new ConfigurationProperties(fichier);
    }
}
