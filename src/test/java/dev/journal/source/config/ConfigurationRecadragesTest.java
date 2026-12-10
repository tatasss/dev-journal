package dev.journal.source.config;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.recadrages.InstructionsRepetees;
import dev.journal.domaine.recadrages.LimitesExtrait;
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

    @Test
    @DisplayName("recadrages-RG-0006 : les seuils (4 mots, 60 %, 200 mots, 2 sessions) sont lus de la configuration ; une valeur illisible donne le défaut et un avertissement")
    void seuils_de_repetition() throws IOException {
        ConfigurationProperties lus = configuration("recadrages.repetition.mots-min=5",
                "recadrages.repetition.part-min=70", "recadrages.repetition.mots-max=150",
                "recadrages.repetition.sessions-min=3");
        assertThat(lus.seuilsRepetition()).isEqualTo(new InstructionsRepetees.Seuils(5, 70, 150, 3));
        assertThat(lus.avertissements()).isEmpty();

        ConfigurationProperties illisible = configuration("recadrages.repetition.part-min=beaucoup",
                "recadrages.repetition.sessions-min=0");
        assertThat(illisible.seuilsRepetition()).isEqualTo(InstructionsRepetees.Seuils.PAR_DEFAUT);
        assertThat(illisible.avertissements()).hasSize(2).anySatisfy(avertissement -> assertThat(avertissement)
                .contains("recadrages.repetition.part-min", "beaucoup", "60"));
    }

    @Test
    @DisplayName("recadrages-RG-0010 : les limites (caractères, outils) sont lues de la configuration ; une valeur illisible, nulle ou négative donne le défaut et un avertissement")
    void limites_des_extraits() throws IOException {
        ConfigurationProperties lus = configuration("recadrages.extrait.caracteres=500",
                "recadrages.extrait.outils=5");
        assertThat(lus.limitesExtrait()).isEqualTo(new LimitesExtrait(500, 5));
        assertThat(lus.avertissements()).isEmpty();

        ConfigurationProperties illisible = configuration("recadrages.extrait.caracteres=beaucoup",
                "recadrages.extrait.outils=-1");
        assertThat(illisible.limitesExtrait()).isEqualTo(LimitesExtrait.PAR_DEFAUT);
        assertThat(illisible.avertissements()).hasSize(2).anySatisfy(avertissement -> assertThat(avertissement)
                .contains("recadrages.extrait.caracteres", "beaucoup", "1000"));

        ConfigurationProperties nulle = configuration("recadrages.extrait.outils=0");
        assertThat(nulle.limitesExtrait()).isEqualTo(LimitesExtrait.PAR_DEFAUT);
        assertThat(nulle.avertissements()).hasSize(1);
    }

    private ConfigurationProperties configuration(String... lignes) throws IOException {
        Path fichier = dossierCentral.resolve("config.properties");
        Files.write(fichier, List.of(lignes), StandardCharsets.UTF_8);
        return new ConfigurationProperties(fichier);
    }
}
