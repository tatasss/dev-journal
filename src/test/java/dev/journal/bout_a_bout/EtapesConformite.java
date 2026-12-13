package dev.journal.bout_a_bout;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Stream;

/**
 * Étapes des scénarios conformite. Prépare des sessions synthétiques, lance la vraie CLI, vérifie le bilan
 * (D-0011). L'état du scénario est partagé avec les étapes de rapportHebdo et de recadrages par {@link Monde}.
 */
public class EtapesConformite {

    /** Moments tels que le bilan les écrit (docs/tech/conformite.md, « Format du bilan »). */
    private static final DateTimeFormatter MOMENT_DU_BILAN = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm");

    private final Monde monde;
    /** Les actions de Claude et des hooks, écrites aux formes observées, sont celles de recadrages. */
    private final EtapesRecadrages recadrages;
    /** Bilan produit par la dernière commande, que vérifient les étapes « le bilan… ». */
    private Path bilan;

    public EtapesConformite(Monde monde, EtapesRecadrages recadrages) {
        this.monde = monde;
        this.recadrages = recadrages;
    }

    @Étantdonné("le hook « {} » refuse cette commande")
    public void le_hook_refuse(String hook) throws IOException {
        recadrages.le_hook_refuse_sans_raison(hook);
    }

    @Étantdonné("aucun bilan de conformité n'existe dans le dossier central")
    public void aucun_bilan() throws IOException {
        Path dossier = monde.rapportCentral("_conformite");
        if (Files.isDirectory(dossier)) {
            try (Stream<Path> fichiers = Files.list(dossier)) {
                assertThat(fichiers.map(Path::getFileName).map(Path::toString)).noneMatch(nom -> nom.endsWith(".md"));
            }
        }
    }

    @Quand("je lance le bilan de conformité des {int} semaines se terminant le {date}")
    public void je_lance_le_bilan(int semaines, LocalDate dateFin) {
        lancerBilan("--semaines", String.valueOf(semaines), "--semaine", dateFin.toString());
    }

    @Quand("je lance le bilan de conformité avec le nombre de semaines « {} », se terminant le {date}")
    public void je_lance_le_bilan_avec(String semaines, LocalDate dateFin) {
        lancerBilan("--semaines", semaines, "--semaine", dateFin.toString());
    }

    @Quand("je lance le bilan de conformité sans préciser de semaine")
    public void je_lance_le_bilan_sans_semaine() {
        lancerBilan();
    }

    @Alors("le bilan couvre du {moment} au {moment}")
    public void le_bilan_couvre(LocalDateTime debut, LocalDateTime fin) throws IOException {
        assertThat(lignesDuBilan()).anyMatch(ligne -> ligne.startsWith("Période : du " + MOMENT_DU_BILAN.format(debut)
                + " au " + MOMENT_DU_BILAN.format(fin) + "."));
    }

    @Alors("le bilan présente, dans cet ordre, les contrôles C1, C2, C3, C4, C5 et C6, chacun avec la mention « sans occasion »")
    public void six_controles_sans_occasion() throws IOException {
        List<String> lignes = lignesDuBilan();
        List<String> sections = lignes.stream().filter(ligne -> ligne.matches("## C\\d .*"))
                .map(ligne -> ligne.substring(3, 5)).toList();
        assertThat(sections).containsExactly("C1", "C2", "C3", "C4", "C5", "C6");
        for (String controle : sections) {
            int titre = lignes.indexOf(lignes.stream().filter(ligne -> ligne.startsWith("## " + controle + " "))
                    .findFirst().orElseThrow());
            assertThat(lignes.subList(titre + 1, lignes.size()).stream().takeWhile(ligne -> !ligne.startsWith("## ")))
                    .as("section " + controle).anyMatch(ligne -> ligne.startsWith("| Période |")
                            && ligne.endsWith("| sans occasion |"));
        }
    }

    @Alors("^(\\d+) bilans? supprimés? (?:est|sont) affichés? à l'écran$")
    public void ecran_bilans_supprimes(int nombre) {
        assertThat(monde.ecran.lines()).contains(nombre == 1 ? "1 bilan supprimé" : nombre + " bilans supprimés");
    }

    @Alors("^(C[1-6]) compte (\\d+) occasions? et (\\d+) écarts?$")
    public void occasions_et_ecarts(String controle, int occasions, int ecarts) throws IOException {
        assertThat(section(controle)).as("section " + controle)
                .anyMatch(ligne -> ligne.startsWith("| Période | " + occasions + " | " + ecarts + " | "));
    }

    @Alors("^l'écart de (C[1-6]) cite la commande « ([^»]+) »$")
    public void ecart_cite_la_commande(String controle, String commande) throws IOException {
        assertThat(section(controle)).as("écarts de " + controle)
                .anyMatch(ligne -> ligne.startsWith("- ") && ligne.contains(" · `" + commande + "`"));
    }

    /** Les lignes de la section d'un contrôle, sans son titre. */
    private List<String> section(String controle) throws IOException {
        List<String> lignes = lignesDuBilan();
        int titre = lignes.indexOf(lignes.stream().filter(ligne -> ligne.startsWith("## " + controle + " "))
                .findFirst().orElseThrow());
        return lignes.subList(titre + 1, lignes.size()).stream().takeWhile(ligne -> !ligne.startsWith("## "))
                .toList();
    }

    private void lancerBilan(String... options) {
        String[] arguments = new String[options.length + 1];
        arguments[0] = "conformite";
        System.arraycopy(options, 0, arguments, 1, options.length);
        monde.lancer(arguments);
        bilan = monde.fichierAffiche();
    }

    private List<String> lignesDuBilan() throws IOException {
        assertThat(bilan).as("bilan produit").isNotNull();
        return Files.readAllLines(bilan, StandardCharsets.UTF_8);
    }
}
