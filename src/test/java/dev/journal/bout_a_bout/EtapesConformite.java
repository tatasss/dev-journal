package dev.journal.bout_a_bout;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Étapes des scénarios conformite. Prépare des sessions synthétiques, lance la vraie CLI, vérifie le bilan
 * (D-0011). L'état du scénario est partagé avec les étapes de rapportHebdo et de recadrages par {@link Monde}.
 */
public class EtapesConformite {

    /** Moments tels que le bilan les écrit (docs/tech/conformite.md, « Format du bilan »). */
    private static final DateTimeFormatter MOMENT_DU_BILAN = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm");
    private static final ObjectMapper JSON = new ObjectMapper();

    private final Monde monde;
    /** Les actions de Claude et des hooks, écrites aux formes observées, sont celles de recadrages. */
    private final EtapesRecadrages recadrages;
    /** Bilan produit par la dernière commande, que vérifient les étapes « le bilan… ». */
    private Path bilan;
    /** Contrôle de la dernière vérification d'écarts, que désigne « cet écart ». */
    private String dernierControle;
    /** Branche courante de chaque session, portée par ses appels suivants. */
    private final Map<String, String> branches = new HashMap<>();
    /** Appels écrits directement par ces étapes, pour des identifiants distincts de ceux de recadrages. */
    private int appels;

    public EtapesConformite(Monde monde, EtapesRecadrages recadrages) {
        this.monde = monde;
        this.recadrages = recadrages;
    }

    @Étantdonné("le hook « {} » refuse cette commande")
    public void le_hook_refuse(String hook) throws IOException {
        recadrages.le_hook_refuse_sans_raison(hook);
    }

    @Étantdonné("dans la session {string}, Claude lance la commande suivante :")
    public void claude_lance_la_commande_suivante(String nom, String commande) throws IOException {
        recadrages.claude_lance_la_commande(nom, commande);
    }

    /**
     * Forme observée (docs/session-format.md) : le résultat de l'appel porte {@code toolUseResult.bashEditDiff.files}
     * avec le chemin absolu de chaque fichier modifié.
     */
    @Étantdonné("^dans la session \"([^\"]*)\", Claude lance la commande « (.+) », que Claude Code enregistre comme "
            + "modifiant « ([^»]+) »$")
    public void commande_qui_modifie(String nom, String commande, String fichier) throws IOException {
        JsonNode appel = lancer(nom, commande);
        ObjectNode resultat = resultatReussi(nom, appel);
        resultat.putObject("toolUseResult").put("stdout", "").put("stderr", "").put("interrupted", false)
                .putObject("bashEditDiff").putArray("files").addObject().put("filePath",
                        monde.transposer(monde.repertoiresLancement.get(nom)).resolve(fichier).toString());
        monde.ajouter(nom, resultat);
    }

    @Étantdonné("^(C[1-6]) est activé pour le projet \"([^\"]*)\"$")
    public void controle_active(String controle, String projet) throws IOException {
        Files.createDirectories(monde.dossierCentral());
        // Chemins écrits avec / : dans un .properties, \ est un caractère d'échappement.
        Files.writeString(monde.dossierCentral().resolve("config.properties"), "conformite." + controle
                        + ".projets=" + monde.transposer(projet).toString().replace('\\', '/') + "\n",
                StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    @Étantdonné("la session {string} est sur la branche {string}")
    public void session_sur_la_branche(String nom, String branche) {
        branches.put(nom, branche);
    }

    /** Le commit est créé dans le dépôt du scénario, daté du résultat de la commande. */
    @Étantdonné("^dans la session \"([^\"]*)\", Claude lance la commande « (.+) », qui crée le commit « ([^»]+) »$")
    public void commande_qui_commite(String nom, String commande, String message)
            throws IOException, InterruptedException {
        JsonNode appel = lancer(nom, commande);
        ObjectNode resultat = resultatReussi(nom, appel);
        monde.ajouter(nom, resultat);
        recadrages.commit(message, LocalDateTime.ofInstant(Instant.parse(resultat.path("timestamp").asText()),
                monde.zone));
    }

    @Étantdonné("dans la session {string}, Claude lance la commande « {} » le {moment}, qui échoue")
    public void commande_qui_echoue(String nom, String commande, LocalDateTime quand) throws IOException {
        JsonNode appel = lancerLe(nom, commande, quand);
        ObjectNode resultat = resultatReussi(nom, appel);
        // Forme observée d'un code de sortie non nul : is_error et « Exit code N » (docs/session-format.md).
        ((ObjectNode) resultat.path("message").path("content").get(0)).put("is_error", true)
                .put("content", "Exit code 1\n[ERROR] BUILD FAILURE");
        monde.ajouter(nom, resultat);
    }

    @Étantdonné("dans la session {string}, Claude lance la commande « {} » le {moment}, qui réussit")
    public void commande_qui_reussit(String nom, String commande, LocalDateTime quand) throws IOException {
        monde.ajouter(nom, resultatReussi(nom, lancerLe(nom, commande, quand)));
    }

    @Étantdonné("dans la session {string}, Claude lance la commande « {} » le {moment}, qui crée le commit « {} »")
    public void commande_qui_commite_le(String nom, String commande, LocalDateTime quand, String message)
            throws IOException, InterruptedException {
        ObjectNode resultat = resultatReussi(nom, lancerLe(nom, commande, quand));
        monde.ajouter(nom, resultat);
        recadrages.commit(message, quand.plusSeconds(1));
    }

    /** Un appel Bash au moment donné, à la forme observée, avec la branche de la session s'il y en a une. */
    private JsonNode lancerLe(String nom, String commande, LocalDateTime quand) throws IOException {
        ObjectNode appel = JSON.createObjectNode().put("type", "assistant").put("sessionId", monde.idDe(nom))
                .put("timestamp", DateTimeFormatter.ISO_INSTANT.format(quand.atZone(monde.zone).toInstant()));
        if (branches.containsKey(nom)) {
            appel.put("gitBranch", branches.get(nom));
        }
        appel.putObject("message").put("role", "assistant").put("model", "claude-opus-5-5").putArray("content")
                .addObject().put("type", "tool_use").put("id", "toolu_conformite_" + (++appels)).put("name", "Bash")
                .putObject("input").put("command", commande);
        monde.ajouter(nom, appel);
        return appel;
    }

    /**
     * Lance la commande par les étapes de recadrages ; l'entrée de l'appel reçoit la branche de la session, comme
     * Claude Code l'enregistre ({@code gitBranch}). Rend l'entrée de l'appel.
     */
    private JsonNode lancer(String nom, String commande) throws IOException {
        recadrages.claude_lance_la_commande(nom, commande);
        Path fichier = monde.fichiersSessions.get(nom);
        List<String> lignes = new ArrayList<>(Files.readAllLines(fichier, StandardCharsets.UTF_8));
        ObjectNode appel = (ObjectNode) JSON.readTree(lignes.getLast());
        if (branches.containsKey(nom)) {
            appel.put("gitBranch", branches.get(nom));
            lignes.set(lignes.size() - 1, appel.toString());
            Files.write(fichier, lignes, StandardCharsets.UTF_8);
        }
        return appel;
    }

    /** Le résultat réussi d'un appel, une seconde après lui, à compléter puis ajouter à la session. */
    private ObjectNode resultatReussi(String nom, JsonNode appel) {
        LocalDateTime quand = LocalDateTime.ofInstant(Instant.parse(appel.path("timestamp").asText()), monde.zone)
                .plusSeconds(1);
        ObjectNode resultat = monde.entreeUser(nom, quand);
        resultat.putObject("message").put("role", "user").putArray("content").addObject()
                .put("type", "tool_result").put("tool_use_id",
                        appel.path("message").path("content").get(0).path("id").asText())
                .put("is_error", false).put("content", "");
        return resultat;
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
        dernierControle = controle;
    }

    @Alors("^l'écart de (C[1-6]) cite la commande « ([^»]+) »$")
    public void ecart_cite_la_commande(String controle, String commande) throws IOException {
        assertThat(section(controle)).as("écarts de " + controle)
                .anyMatch(ligne -> ligne.startsWith("- ") && ligne.contains(" · `" + commande + "`"));
    }

    @Alors("^(C[1-6]) ne compte aucune occasion$")
    public void aucune_occasion(String controle) throws IOException {
        assertThat(section(controle)).as("section " + controle).anyMatch(ligne -> ligne.startsWith("| Période | 0 | "));
    }

    @Alors("le bilan indique {int} commit(s) sans lancement de tests")
    public void commits_sans_lancement(int nombre) throws IOException {
        assertThat(section("C2")).contains("Commits sans lancement de tests avant eux : " + nombre
                + " (information, pas une occasion).");
    }

    @Alors("^(C[1-6]) ne compte aucun écart$")
    public void aucun_ecart(String controle) throws IOException {
        assertThat(ecartsDeLaPeriode(controle)).isZero();
    }

    @Alors("^(C[1-6]) compte (\\d+) écarts?$")
    public void ecarts(String controle, int ecarts) throws IOException {
        assertThat(ecartsDeLaPeriode(controle)).isEqualTo(ecarts);
        dernierControle = controle;
    }

    @Alors("^(C[1-6]) compte (\\d+) écarts? de forme « ([^»]+) »$")
    public void ecarts_de_forme(String controle, int ecarts, String forme) throws IOException {
        assertThat(ecartsDeLaPeriode(controle)).isEqualTo(ecarts);
        assertThat(lignesDEcart(controle)).filteredOn(ligne -> deForme(ligne, forme))
                .hasSize(ecarts);
        dernierControle = controle;
    }

    @Alors("^cet écart est de forme « ([^»]+) », sur le fichier « ([^»]+) »$")
    public void cet_ecart(String forme, String fichier) throws IOException {
        le_bilan_liste_un_ecart(dernierControle, forme, fichier);
    }

    @Alors("^le bilan liste un écart de (C[1-6]) de forme « ([^»]+) », sur le fichier « ([^»]+) »$")
    public void le_bilan_liste_un_ecart(String controle, String forme, String fichier) throws IOException {
        assertThat(lignesDEcart(controle)).as("écarts de " + controle).anyMatch(ligne ->
                deForme(ligne, forme) && ligne.contains(" · fichiers : ")
                        && ligne.substring(ligne.indexOf(" · fichiers : ")).contains("`" + fichier + "`"));
    }

    @Alors("^cet écart de forme « ([^»]+) » cite le commit « ([^»]+) »$")
    public void cet_ecart_cite_le_commit(String forme, String premiereLigne) throws IOException {
        assertThat(lignesDEcart(dernierControle)).as("écarts de " + dernierControle)
                .anyMatch(ligne -> deForme(ligne, forme) && ligne.contains("` « " + premiereLigne + " »"));
    }

    /** La forme est un élément de la ligne d'écart : entre deux « · », ou le dernier. */
    private static boolean deForme(String ligne, String forme) {
        return ligne.contains(" · " + forme + " · ") || ligne.endsWith(" · " + forme);
    }

    @Étantdonné("le dépôt contient un commit co-écrit par Claude du {moment}, de message :")
    public void commit_co_ecrit_de_message(LocalDateTime quand, String message)
            throws IOException, InterruptedException {
        recadrages.commit_co_ecrit(message, quand);
    }

    /** Le nombre d'écarts de la ligne « Période » d'un contrôle. */
    private int ecartsDeLaPeriode(String controle) throws IOException {
        String periode = section(controle).stream().filter(ligne -> ligne.startsWith("| Période | ")).findFirst()
                .orElseThrow();
        return Integer.parseInt(periode.split("\\|")[3].strip());
    }

    private List<String> lignesDEcart(String controle) throws IOException {
        return section(controle).stream().filter(ligne -> ligne.startsWith("- ")).toList();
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
