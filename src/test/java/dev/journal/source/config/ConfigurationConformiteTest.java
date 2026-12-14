package dev.journal.source.config;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.conformite.Controle;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Les réglages de conformite dans {@code config.properties} (D-0028). */
class ConfigurationConformiteTest {

    @TempDir
    Path dossierCentral;

    @Test
    @DisplayName("conformite-RG-0002 : les chemins des clés conformite.Cn.projets et conformite.Cn.exclus sont lus, séparés par des virgules, / accepté")
    void projets_actives_et_exclus() throws IOException {
        ConfigurationProperties configuration = configuration(
                "conformite.C1.projets=D:/dev/claude/dev-journal, D:/dev/emploie",
                "conformite.C5.exclus=D:/dev/emploie");

        assertThat(configuration.projetsActives()).isEqualTo(Map.of(Controle.C1,
                List.of(Path.of("D:/dev/claude/dev-journal"), Path.of("D:/dev/emploie"))));
        assertThat(configuration.projetsExclus()).isEqualTo(Map.of(Controle.C5, List.of(Path.of("D:/dev/emploie"))));
        assertThat(configuration.avertissements()).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0002 : une clé illisible donne le défaut et un avertissement qui cite la clé")
    void cle_illisible() throws IOException {
        ConfigurationProperties configuration = configuration(
                "conformite.C1.projets=D:/dev/claude/dev-journal, D:/dev/<emploie>",
                "conformite.C2.projets=D:/dev/claude/dev-journal");

        assertThat(configuration.projetsActives()).isEqualTo(Map.of(Controle.C2,
                List.of(Path.of("D:/dev/claude/dev-journal"))));
        assertThat(configuration.avertissements()).singleElement().asString().contains("conformite.C1.projets");
    }

    @Test
    @DisplayName("conformite-RG-0013 : la limite d'écarts listés est lue dans conformite.ecarts.max ; 20 sans clé")
    void limite_d_ecarts() throws IOException {
        assertThat(configuration("conformite.ecarts.max=5").ecartsMax()).isEqualTo(5);
        assertThat(configuration("").ecartsMax()).isEqualTo(20);
    }

    @Test
    @DisplayName("conformite-RG-0010 : les arguments de git add global sont lus dans conformite.c5.arguments ; la liste par défaut sans clé")
    void arguments_de_c5() throws IOException {
        assertThat(configuration("conformite.c5.arguments=-A, -u").argumentsC5()).contains(List.of("-A", "-u"));
        assertThat(configuration("").argumentsC5()).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0011 : les programmes exemptés de C6 sont lus dans conformite.c6.programmes-exemptes ; la liste par défaut sans clé")
    void programmes_exemptes_de_c6() throws IOException {
        assertThat(configuration("conformite.c6.programmes-exemptes=git, make").programmesExemptesC6())
                .contains(List.of("git", "make"));
        assertThat(configuration("").programmesExemptesC6()).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0011 : les formes actives de C6 sont lues dans conformite.c6.formes ; toutes sans clé (ajouté en route)")
    void formes_de_c6() throws IOException {
        assertThat(configuration("conformite.c6.formes=sed -i, >, rm").formesC6())
                .contains(List.of("sed -i", ">", "rm"));
        assertThat(configuration("").formesC6()).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0009 : les branches principales sont lues dans conformite.c4.branches ; la liste par défaut sans clé (ajouté en route)")
    void branches_de_c4() throws IOException {
        assertThat(configuration("conformite.c4.branches=trunk, develop").branchesC4())
                .contains(List.of("trunk", "develop"));
        assertThat(configuration("").branchesC4()).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0008 : les deux listes de types de C3 sont lues dans conformite.c3.types et conformite.c3.types-refs ; les listes par défaut sans clé (ajouté en route)")
    void types_de_c3() throws IOException {
        ConfigurationProperties reglee = configuration("conformite.c3.types=feat, perf",
                "conformite.c3.types-refs=perf");

        assertThat(reglee.typesC3()).contains(List.of("feat", "perf"));
        assertThat(reglee.typesRefsC3()).contains(List.of("perf"));
        assertThat(configuration("").typesC3()).isEmpty();
        assertThat(configuration("").typesRefsC3()).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0006 : types exemptés, extensions et motifs de test de C1 sont lus dans conformite.c1.types-exemptes, conformite.c1.extensions et conformite.c1.motifs-test, les motifs séparés par des retours à la ligne ; les listes par défaut sans clé (ajouté en route)")
    void listes_de_c1() throws IOException {
        ConfigurationProperties reglee = configuration("conformite.c1.types-exemptes=docs, chore",
                "conformite.c1.extensions=.rb, .ex",
                "conformite.c1.motifs-test=^spec/, ou non\\n\\",
                "    _it\\\\.rb$");

        assertThat(reglee.typesExemptesC1()).contains(List.of("docs", "chore"));
        assertThat(reglee.extensionsC1()).contains(List.of(".rb", ".ex"));
        assertThat(reglee.motifsTestC1()).contains(List.of("^spec/, ou non", "_it\\.rb$"));
        assertThat(configuration("").typesExemptesC1()).isEmpty();
        assertThat(configuration("").extensionsC1()).isEmpty();
        assertThat(configuration("").motifsTestC1()).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0004 : les motifs de lancement de tests sont lus dans conformite.tests.motifs, séparés par des retours à la ligne ; la liste par défaut sans clé (ajouté en route)")
    void motifs_de_tests() throws IOException {
        assertThat(configuration("conformite.tests.motifs=\\\\bmake\\\\s+check\\\\b\\n\\", "    \\\\bctest\\\\b")
                .motifsTests()).contains(List.of("\\bmake\\s+check\\b", "\\bctest\\b"));
        assertThat(configuration("").motifsTests()).isEmpty();
    }

    @Test
    @DisplayName("conformite-TECH-02 : un motif de lancement ou de test illisible (expression invalide) donne la liste par défaut et un avertissement qui cite la clé")
    void motif_illisible() throws IOException {
        ConfigurationProperties configuration =
                configuration("conformite.tests.motifs=mvnw(", "conformite.c1.motifs-test=[Test");

        assertThat(configuration.motifsTests()).isEmpty();
        assertThat(configuration.motifsTestC1()).isEmpty();
        assertThat(configuration.avertissements()).hasSize(2)
                .anySatisfy(avertissement -> assertThat(avertissement).contains("conformite.tests.motifs"))
                .anySatisfy(avertissement -> assertThat(avertissement).contains("conformite.c1.motifs-test"));
    }

    private ConfigurationProperties configuration(String... lignes) throws IOException {
        Path fichier = dossierCentral.resolve("config.properties");
        Files.write(fichier, List.of(lignes), StandardCharsets.UTF_8);
        return new ConfigurationProperties(fichier);
    }
}
