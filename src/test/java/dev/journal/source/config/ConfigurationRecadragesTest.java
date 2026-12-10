package dev.journal.source.config;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.recadrages.InstructionsRepetees;
import dev.journal.domaine.recadrages.Marqueurs;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Réglages du relevé des recadrages dans {@code config.properties} (docs/tech/recadrages.md, « Réglages »). */
class ConfigurationRecadragesTest {

    @TempDir
    Path dossierCentral;

    @Test
    @DisplayName("recadrages-RG-0002 : recadrages.marqueurs est une liste séparée par des virgules, espaces retirés, éléments vides ignorés")
    void marqueurs_lus() throws IOException {
        ConfigurationProperties configuration = configuration("recadrages.marqueurs= non , pas ça,, bof ,");

        assertThat(configuration.marqueurs()).containsExactly("non", "pas ça", "bof");
        assertThat(configuration.avertissements()).isEmpty();
    }

    @Test
    @DisplayName("recadrages-RG-0002 : sans recadrages.marqueurs, la liste par défaut est retenue, sans avertissement")
    void marqueurs_par_defaut() throws IOException {
        assertThat(configuration("autre=1").marqueurs()).isEqualTo(Marqueurs.PAR_DEFAUT);
        assertThat(new ConfigurationProperties(dossierCentral.resolve("absent.properties")).marqueurs())
                .isEqualTo(Marqueurs.PAR_DEFAUT);
    }

    @Test
    @DisplayName("recadrages-RG-0002 : une liste de marqueurs vide après lecture est illisible : liste par défaut et avertissement")
    void marqueurs_vides() throws IOException {
        ConfigurationProperties configuration = configuration("recadrages.marqueurs= , ,");

        assertThat(configuration.marqueurs()).isEqualTo(Marqueurs.PAR_DEFAUT);
        assertThat(configuration.avertissements()).singleElement().asString()
                .contains("recadrages.marqueurs", "liste par défaut");
    }

    @Test
    @DisplayName("recadrages-RG-0006 : une liste de mots vides en configuration remplace la liste par défaut")
    void mots_vides_lus() throws IOException {
        ConfigurationProperties configuration = configuration("recadrages.mots-vides= Après, LE ,, ça");

        assertThat(configuration.motsVides()).containsExactlyInAnyOrder("apres", "le", "ca");
        assertThat(configuration("autre=1").motsVides()).isEqualTo(InstructionsRepetees.MOTS_VIDES_PAR_DEFAUT);
        assertThat(configuration.avertissements()).isEmpty();
    }

    private ConfigurationProperties configuration(String... lignes) throws IOException {
        Path fichier = dossierCentral.resolve("config.properties");
        Files.write(fichier, List.of(lignes), StandardCharsets.UTF_8);
        return new ConfigurationProperties(fichier);
    }
}
