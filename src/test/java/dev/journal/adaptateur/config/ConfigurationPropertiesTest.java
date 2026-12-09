package dev.journal.adaptateur.config;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.ReglageReset;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigurationPropertiesTest {

    @TempDir
    Path dossierCentral;

    @Test
    @DisplayName("RG-0001 : sans fichier de configuration, le reset est le dimanche à 11:00")
    void sans_fichier_reset_par_defaut() {
        ConfigurationProperties configuration = new ConfigurationProperties(dossierCentral.resolve("config.properties"));

        assertThat(configuration.reglageReset()).isEqualTo(ReglageReset.PAR_DEFAUT);
    }
}
