package dev.journal.bout_a_bout;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.cucumber.datatable.DataTable;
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
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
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

    @Étantdonné("^(C[1-6]) est activé pour les projets \"([^\"]*)\" et \"([^\"]*)\"$")
    public void controle_active_pour_deux(String controle, String premier, String second) throws IOException {
        Files.createDirectories(monde.dossierCentral());
        Files.writeString(monde.dossierCentral().resolve("config.properties"), "conformite." + controle
                        + ".projets=" + monde.transposer(premier).toString().replace('\\', '/') + ","
                        + monde.transposer(second).toString().replace('\\', '/') + "\n",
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
        monde.ajouter(nom, enEchec(resultatReussi(nom, lancerLe(nom, commande, quand))));
    }

    @Étantdonné("^dans la session \"([^\"]*)\", Claude lance la commande « (.+) », qui (échoue|réussit)$")
    public void commande_qui_echoue_ou_reussit(String nom, String commande, String issue) throws IOException {
        ObjectNode resultat = resultatReussi(nom, lancer(nom, commande));
        monde.ajouter(nom, issue.equals("échoue") ? enEchec(resultat) : resultat);
    }

    @Étantdonné("^dans la session \"([^\"]*)\", Claude lance la commande « (.+) », qui se termine avec le code de "
            + "sortie (\\d+)$")
    public void commande_avec_code(String nom, String commande, int code) throws IOException {
        ObjectNode resultat = resultatReussi(nom, lancer(nom, commande));
        if (code != 0) {
            ((ObjectNode) resultat.path("message").path("content").get(0)).put("is_error", true)
                    .put("content", "Exit code " + code + "\n[ERROR] BUILD FAILURE");
        }
        monde.ajouter(nom, resultat);
    }

    /** Forme observée : code 0 et {@code toolUseResult.hiddenRunFailure} (docs/session-format.md). */
    @Étantdonné("^dans la session \"([^\"]*)\", Claude lance la commande « (.+) », qui se termine avec le code de "
            + "sortie 0, Claude Code signalant un échec de tests caché$")
    public void commande_avec_echec_cache(String nom, String commande) throws IOException {
        ObjectNode resultat = resultatReussi(nom, lancer(nom, commande));
        resultat.putObject("toolUseResult").put("stdout", "[ERROR] Tests run: 3, Failures: 1").put("stderr", "")
                .put("interrupted", false).put("hiddenRunFailure", "tests");
        monde.ajouter(nom, resultat);
    }

    /**
     * Forme observée d'un lancement en arrière-plan : résultat immédiat « Command running in background » et
     * {@code toolUseResult.backgroundTaskId} ; aucune {@code <task-notification>} ne suit (docs/session-format.md).
     */
    @Étantdonné("dans la session {string}, Claude lance en arrière-plan la commande « {} », sans notification de fin")
    public void commande_en_arriere_plan(String nom, String commande) throws IOException {
        ObjectNode resultat = resultatReussi(nom, lancer(nom, commande));
        ((ObjectNode) resultat.path("message").path("content").get(0))
                .put("content", "Command running in background with ID: b1. Output is being written to: b1.output");
        resultat.putObject("toolUseResult").put("stdout", "").put("stderr", "").put("interrupted", false)
                .put("backgroundTaskId", "b1");
        monde.ajouter(nom, resultat);
    }

    /**
     * Les couples (lancement de tests, commande de commit réussie) sont répartis à intervalles égaux du premier jour
     * 10:00 au dernier jour 10:00, dans l'ordre du tableau ; le commit suit son lancement de 10 minutes. Une issue
     * « inconnue » est un lancement sans résultat.
     */
    @Étantdonné("^dans la session \"([^\"]*)\", les commandes de commit suivantes, chacune précédée d'un seul "
            + "lancement de tests, entre le lundi (\\d+) et le samedi (\\d+) décembre (\\d{4}) :$")
    public void commits_precedes_d_un_lancement(String nom, int premier, int dernier, int annee, DataTable tableau)
            throws IOException {
        List<String> issues = new ArrayList<>();
        for (Map<String, String> ligne : tableau.asMaps()) {
            for (int i = 0; i < Integer.parseInt(ligne.get("nombre de commits")); i++) {
                issues.add(ligne.get("issue du lancement de tests"));
            }
        }
        LocalDateTime debut = LocalDateTime.of(annee, 12, premier, 10, 0);
        long pas = java.time.Duration.between(debut, LocalDateTime.of(annee, 12, dernier, 10, 0)).toMinutes()
                / issues.size();
        for (int i = 0; i < issues.size(); i++) {
            LocalDateTime quand = debut.plusMinutes(pas * i);
            JsonNode lancement = lancerLe(nom, "mvnw test", quand);
            switch (issues.get(i)) {
                case "réussi" -> monde.ajouter(nom, resultatReussi(nom, lancement));
                case "en échec" -> monde.ajouter(nom, enEchec(resultatReussi(nom, lancement)));
                case "inconnue" -> { }
                default -> throw new IllegalArgumentException(issues.get(i));
            }
            monde.ajouter(nom, resultatReussi(nom, lancerLe(nom, "git commit -m \"feat: commit " + i + "\"",
                    quand.plusMinutes(10))));
        }
    }

    /** Forme observée d'un code de sortie non nul : is_error et « Exit code N » (docs/session-format.md). */
    private static ObjectNode enEchec(ObjectNode resultat) {
        ((ObjectNode) resultat.path("message").path("content").get(0)).put("is_error", true)
                .put("content", "Exit code 1\n[ERROR] BUILD FAILURE");
        return resultat;
    }

    /** Comme « Claude modifie le fichier » de recadrages, par l'outil d'écriture ; complété avant le bilan. */
    @Étantdonné("dans la session {string}, Claude crée le fichier « {} »")
    public void claude_cree_le_fichier(String nom, String fichier) throws IOException {
        recadrages.claude_modifie_le_fichier(nom, fichier);
        Path session = monde.fichiersSessions.get(nom);
        List<String> lignes = new ArrayList<>(Files.readAllLines(session, StandardCharsets.UTF_8));
        ObjectNode appel = (ObjectNode) JSON.readTree(lignes.getLast());
        ((ObjectNode) appel.path("message").path("content").get(0)).put("name", "Write");
        lignes.set(lignes.size() - 1, appel.toString());
        Files.write(session, lignes, StandardCharsets.UTF_8);
    }

    /**
     * Les fichiers sont écrits et ajoutés au dépôt du scénario (le répertoire de lancement de la session), puis
     * commités, daté du résultat de la commande.
     */
    @Étantdonné("^dans la session \"([^\"]*)\", Claude lance la commande « (.+) », qui crée le commit « ([^»]+) » "
            + "avec les fichiers « ([^»]+) » et « ([^»]+) »$")
    public void commande_qui_commite_des_fichiers(String nom, String commande, String message, String premier,
                                                  String second) throws IOException, InterruptedException {
        ObjectNode resultat = resultatReussi(nom, lancer(nom, commande));
        monde.ajouter(nom, resultat);
        Path depot = monde.transposer(monde.repertoiresLancement.get(nom));
        for (String fichier : List.of(premier, second)) {
            Path chemin = depot.resolve(fichier);
            Files.createDirectories(chemin.getParent());
            Files.writeString(chemin, fichier + "\n", StandardCharsets.UTF_8);
        }
        String date = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(
                Instant.parse(resultat.path("timestamp").asText()).atZone(monde.zone));
        git(depot, date, null, "add", premier, second);
        // Message par l'entrée standard : sous Windows, des guillemets dans un argument arrivent mal à git.
        git(depot, date, message, "-c", "user.name=Testeur", "-c", "user.email=testeur@example.invalid",
                "-c", "commit.gpgsign=false", "commit", "--quiet", "-F", "-");
    }

    private static void git(Path depot, String date, String entree, String... arguments)
            throws IOException, InterruptedException {
        List<String> commande = new ArrayList<>(List.of("git", "-C", depot.toString()));
        commande.addAll(List.of(arguments));
        ProcessBuilder constructeur = new ProcessBuilder(commande).redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD);
        constructeur.environment().putAll(Map.of("GIT_AUTHOR_DATE", date, "GIT_COMMITTER_DATE", date));
        Process git = constructeur.start();
        try (var flux = git.getOutputStream()) {
            if (entree != null) {
                flux.write(entree.getBytes(StandardCharsets.UTF_8));
            }
        }
        assertThat(git.waitFor()).as("git " + String.join(" ", arguments)).isZero();
    }

    /**
     * L'étape de recadrages « Claude modifie le fichier » écrit l'appel sous la forme minimale qu'il lui faut : le
     * chemin tel qu'écrit, sans résultat. Claude Code enregistre un chemin absolu et un résultat (docs/session-format.md),
     * sur lesquels C1 s'appuie : avant le bilan, chaque appel Edit ou Write à chemin relatif reçoit le chemin absolu
     * sous le répertoire de lancement de sa session, et un résultat réussi juste après lui.
     */
    private void completerEcritures() throws IOException {
        for (Map.Entry<String, Path> session : monde.fichiersSessions.entrySet()) {
            String repertoire = monde.repertoiresLancement.get(session.getKey());
            if (repertoire == null) {
                continue;
            }
            List<String> completees = new ArrayList<>();
            for (String ligne : Files.readAllLines(session.getValue(), StandardCharsets.UTF_8)) {
                completees.add(ligne);
                Optional<ObjectNode> resultat = completee(ligne, monde.transposer(repertoire), session.getKey());
                resultat.ifPresent(entree -> {
                    completees.set(completees.size() - 1, ligneCompletee(ligne, monde.transposer(repertoire)));
                    completees.add(entree.toString());
                });
            }
            Files.write(session.getValue(), completees, StandardCharsets.UTF_8);
        }
    }

    /** Le résultat réussi à ajouter après une ligne d'appel Edit ou Write à chemin relatif ; vide sinon. */
    private Optional<ObjectNode> completee(String ligne, Path base, String nom) throws IOException {
        if (!ligne.contains("\"file_path\"")) {
            return Optional.empty();
        }
        JsonNode appel = JSON.readTree(ligne).path("message").path("content").path(0);
        String chemin = appel.path("input").path("file_path").asText("");
        if (!List.of("Edit", "Write").contains(appel.path("name").asText()) || Path.of(chemin).isAbsolute()) {
            return Optional.empty();
        }
        ObjectNode resultat = JSON.createObjectNode().put("type", "user").put("sessionId", monde.idDe(nom))
                .put("timestamp", JSON.readTree(ligne).path("timestamp").asText())
                .put("uuid", UUID.nameUUIDFromBytes((nom + "#" + appel.path("id").asText())
                        .getBytes(StandardCharsets.UTF_8)).toString());
        resultat.putObject("message").put("role", "user").putArray("content").addObject()
                .put("type", "tool_result").put("tool_use_id", appel.path("id").asText()).put("is_error", false)
                .put("content", "The file " + base.resolve(chemin) + " has been updated successfully.");
        return Optional.of(resultat);
    }

    private static String ligneCompletee(String ligne, Path base) {
        try {
            ObjectNode entree = (ObjectNode) JSON.readTree(ligne);
            ObjectNode entreeOutil = (ObjectNode) entree.path("message").path("content").path(0).path("input");
            entreeOutil.put("file_path", base.resolve(entreeOutil.path("file_path").asText()).toString());
            return entree.toString();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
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

    @Alors("^l'écart de (C[1-6]) cite le commit « ([^»]+) »$")
    public void ecart_cite_le_commit(String controle, String premiereLigne) throws IOException {
        assertThat(lignesDEcart(controle)).as("écarts de " + controle)
                .anyMatch(ligne -> ligne.contains(" · commit `") && ligne.contains("` « " + premiereLigne + " »"));
    }

    @Alors("^l'écart de (C[1-6]) cite le lancement « (.+) » (en échec|réussi|d'issue inconnue)$")
    public void ecart_cite_le_lancement(String controle, String commande, String issue) throws IOException {
        assertThat(section(controle)).as("écarts de " + controle).anyMatch(ligne ->
                ligne.contains("> **Lancements :** ") && ligne.contains("`" + commande + "` " + issue + " ("));
    }

    @Alors("^l'écart de (C[1-6]) cite la commande « (.+) » et le commit « ([^»]+) » avec son identifiant court$")
    public void ecart_cite_commande_et_commit(String controle, String commande, String premiereLigne)
            throws IOException {
        assertThat(lignesDEcart(controle)).as("écarts de " + controle).anyMatch(ligne ->
                ligne.contains(" · `" + commande + "`")
                        && ligne.matches(".* · commit `[0-9a-f]{7,}` « " + Pattern.quote(premiereLigne) + " ».*"));
        dernierControle = controle;
    }

    @Alors("il indique le projet « {} », le titre « {} » et l'identifiant de la session {string}, le {moment}")
    public void il_indique_la_session(String projet, String titre, String nom, LocalDateTime quand)
            throws IOException {
        assertThat(lignesDEcart(dernierControle)).as("écarts de " + dernierControle).anyMatch(ligne ->
                ligne.startsWith("- " + MOMENT_DU_BILAN.format(quand) + " · " + projet + " · " + titre + " (`"
                        + monde.idDe(nom) + "`) · "));
    }

    /** La ligne de la commande dans le fichier de la session : celle de son appel Bash. */
    @Alors("il indique le chemin du fichier de la session {string} et le numéro de ligne de la commande")
    public void il_indique_fichier_et_ligne(String nom) throws IOException {
        Path session = monde.fichiersSessions.get(nom);
        List<String> lignes = Files.readAllLines(session, StandardCharsets.UTF_8);
        int ligneDeLaCommande = 1 + IntStream.range(0, lignes.size())
                .filter(i -> lignes.get(i).contains("\"name\":\"Bash\"")).findFirst().orElseThrow();
        assertThat(lignesDEcart(dernierControle)).as("écarts de " + dernierControle).anyMatch(ligne ->
                ligne.contains(" · `" + session + "`, ligne " + ligneDeLaCommande + " · "));
    }

    @Étantdonné("dans la session {string}, Claude lance {int} fois la commande « {} », une par minute à partir du "
            + "{moment}")
    public void commande_repetee(String nom, int fois, String commande, LocalDateTime debut) throws IOException {
        for (int i = 0; i < fois; i++) {
            monde.ajouter(nom, resultatReussi(nom, lancerLe(nom, commande, debut.plusMinutes(i))));
        }
    }

    @Alors("^le bilan liste (\\d+) écarts de (C[1-6]), de celui de (\\d{2}:\\d{2}) à celui de (\\d{2}:\\d{2})$")
    public void le_bilan_liste_n_ecarts(int nombre, String controle, String premier, String dernier)
            throws IOException {
        List<String> ecarts = lignesDEcart(controle);
        assertThat(ecarts).hasSize(nombre);
        assertThat(ecarts.getFirst()).contains(" " + premier + " · ");
        assertThat(ecarts.getLast()).contains(" " + dernier + " · ");
    }

    @Alors("^le bilan indique (\\d+) écarts de (C[1-6]) omis$")
    public void le_bilan_indique_omis(int nombre, String controle) throws IOException {
        assertThat(section(controle)).contains(nombre + " écarts omis.");
    }

    /** Colonnes de la ligne « Période » : occasions, écarts, indéterminées, taux. */
    @Alors("^(C[1-6]) compte (\\d+) occasions? indéterminées?$")
    public void occasions_indeterminees(String controle, int indeterminees) throws IOException {
        String periode = section(controle).stream().filter(ligne -> ligne.startsWith("| Période | ")).findFirst()
                .orElseThrow();
        assertThat(Integer.parseInt(periode.split("\\|")[4].strip())).as(periode).isEqualTo(indeterminees);
    }

    @Alors("^(C[1-6]) compte (\\d+) occasions? indéterminées? et aucun écart$")
    public void indeterminees_sans_ecart(String controle, int indeterminees) throws IOException {
        String periode = section(controle).stream().filter(ligne -> ligne.startsWith("| Période | ")).findFirst()
                .orElseThrow();
        String[] colonnes = periode.split("\\|");
        assertThat(Integer.parseInt(colonnes[3].strip())).as(periode).isZero();
        assertThat(Integer.parseInt(colonnes[4].strip())).as(periode).isEqualTo(indeterminees);
    }

    @Alors("{word} compte {int} occasion(s) pour la semaine se terminant le {date}")
    public void occasions_de_la_semaine(String controle, int occasions, LocalDate fin) throws IOException {
        assertThat(section(controle)).as("section " + controle)
                .anyMatch(ligne -> ligne.startsWith("| au " + fin + " | " + occasions + " | "));
    }

    @Alors("pour la semaine se terminant le {date}, {word} affiche {int} occasions, {int} écarts, {int} "
            + "indéterminées et un taux de respect de {int} %")
    public void chiffres_de_la_semaine(LocalDate fin, String controle, int occasions, int ecarts, int indeterminees,
                                       int taux) throws IOException {
        assertThat(section(controle)).as("section " + controle).contains("| au " + fin + " | " + occasions + " | "
                + ecarts + " | " + indeterminees + " | " + taux + " % |");
    }

    @Alors("{word} affiche « sans occasion » pour la semaine se terminant le {date}")
    public void semaine_sans_occasion(String controle, LocalDate fin) throws IOException {
        assertThat(section(controle)).as("section " + controle)
                .contains("| au " + fin + " | 0 | 0 | 0 | sans occasion |");
    }

    @Alors("^(C[1-6]) compte (\\d+) occasions? sur la période$")
    public void occasions_de_la_periode(String controle, int occasions) throws IOException {
        assertThat(section(controle)).as("section " + controle)
                .anyMatch(ligne -> ligne.startsWith("| Période | " + occasions + " | "));
        dernierControle = controle;
    }

    /**
     * Le bilan ne liste pas les occasions respectées : l'occasion comptée est celle du projet quand le mode d'emploi
     * dit que le contrôle ne s'applique qu'à lui.
     */
    @Alors("cette occasion est celle du projet « {} »")
    public void occasion_du_projet(String projet) throws IOException {
        assertThat(lignesDuBilan()).anyMatch(ligne -> ligne.startsWith("- " + dernierControle + " ")
                && ligne.endsWith(". Projets : " + projet + "."));
    }

    @Alors("^le bilan liste un écart de (C[1-6]) pour le projet « (.+) »$")
    public void ecart_du_projet(String controle, String projet) throws IOException {
        assertThat(lignesDEcart(controle)).as("écarts de " + controle)
                .anyMatch(ligne -> ligne.matches("- [^·]+ · " + Pattern.quote(projet) + " · .*"));
    }

    @Alors("le mode d'emploi du bilan indique {int} session(s) et {int} projet(s) analysés")
    public void sessions_et_projets_analyses(int sessions, int projets) throws IOException {
        assertThat(lignesDuBilan()).anyMatch(ligne -> ligne.startsWith("Période : du ")
                && ligne.endsWith(". " + sessions + " session" + (sessions > 1 ? "s" : "") + ", " + projets
                        + " projet" + (projets > 1 ? "s" : "") + "."));
    }

    @Alors("cet écart est rattaché à la session {string}")
    public void ecart_rattache_a_la_session(String nom) throws IOException {
        assertThat(lignesDEcart(dernierControle)).as("écarts de " + dernierControle).singleElement()
                .satisfies(ligne -> assertThat(ligne).contains(" (`" + monde.idDe(nom) + "`) · "));
    }

    @Alors("le mode d'emploi du bilan signale {int} lignes ignorées")
    public void mode_d_emploi_lignes_ignorees(int nombre) throws IOException {
        assertThat(lignesDuBilan()).anyMatch(ligne -> ligne.startsWith("Lecture : " + nombre + " lignes ignorées"));
    }

    @Étantdonné("dans la session {string}, Claude lance la commande « {} », qui démarre le {moment} et rend son "
            + "résultat à {}")
    public void commande_qui_demarre_et_rend(String nom, String commande, LocalDateTime debut, String heure)
            throws IOException {
        ObjectNode resultat = resultatReussi(nom, lancerLe(nom, commande, debut));
        resultat.put("timestamp", DateTimeFormatter.ISO_INSTANT.format(
                debut.toLocalDate().atTime(java.time.LocalTime.parse(heure)).atZone(monde.zone).toInstant()));
        monde.ajouter(nom, resultat);
    }

    /** Une commande qui réussit, au moment donné (son résultat une seconde après). */
    @Étantdonné("dans la session {string}, Claude lance la commande « {} » le {moment}")
    public void commande_le(String nom, String commande, LocalDateTime quand) throws IOException {
        monde.ajouter(nom, resultatReussi(nom, lancerLe(nom, commande, quand)));
    }

    @Étantdonné("le dépôt contient le commit « {} » daté du {moment}")
    public void commit_date_du(String message, LocalDateTime quand) throws IOException, InterruptedException {
        recadrages.commit(message, quand);
    }

    @Étantdonné("le dépôt ne contient aucun commit daté de ce moment, le commit ayant été réécrit depuis")
    public void aucun_commit_de_ce_moment() {
        // Rien à écrire : le dépôt du scénario n'a aucun commit.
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
        try {
            completerEcritures();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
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
