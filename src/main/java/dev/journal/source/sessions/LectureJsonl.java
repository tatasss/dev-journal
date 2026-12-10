package dev.journal.source.sessions;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.cfg.JsonNodeFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Reconnaissances communes aux lecteurs de sessions (D-0022) : fichiers, lignes tolérées, prompt humain, répertoire,
 * identifiants, titres et {@code derived-from}. Les deux lectures ne peuvent donc pas diverger.
 */
final class LectureJsonl {

    static final String EXTENSION = ".jsonl";
    /** Décimaux lus exactement (rapportHebdo-RG-0006 : {@code totalCostUSD}), sans passer par un double. */
    private static final ObjectMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .disable(JsonNodeFeature.STRIP_TRAILING_BIGDECIMAL_ZEROES)
            .build();

    /** Une entrée lisible : son numéro de ligne physique (à partir de 1), son contenu, son horodatage et son répertoire. */
    record Entree(int ligne, JsonNode json, Optional<Instant> horodatage, Optional<Path> repertoire) {

        String type() {
            return json.path("type").asText();
        }
    }

    /** Ce que donne la lecture d'un dossier : les éléments lus et le nombre de fichiers illisibles. */
    record Lus<T>(List<T> elements, int illisibles) {
    }

    private LectureJsonl() {
    }

    /** Lit chaque fichier de session du dossier ; un fichier illisible (vide) est compté (rapportHebdo-RG-0009). */
    static <T> Lus<T> lireDossier(Path dossierSessions, Function<Path, Optional<T>> lire) {
        if (!Files.isDirectory(dossierSessions)) {
            return new Lus<>(List.of(), 0);
        }
        try (Stream<Path> fichiers = Files.find(dossierSessions, 2,
                (chemin, attributs) -> attributs.isRegularFile() && chemin.getFileName().toString().endsWith(EXTENSION))) {
            List<Optional<T>> lus = fichiers.map(lire).toList();
            int illisibles = (int) lus.stream().filter(Optional::isEmpty).count();
            return new Lus<>(lus.stream().flatMap(Optional::stream).toList(), illisibles);
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture des sessions impossible : " + dossierSessions, e);
        }
    }

    /** Identifiant de la session : le nom du fichier sans extension. */
    static String idSession(Path fichier) {
        String nom = fichier.getFileName().toString();
        return nom.substring(0, nom.length() - EXTENSION.length());
    }

    /**
     * Passe chaque entrée lisible du fichier à {@code traiter} et renvoie le nombre de lignes ignorées
     * (rapportHebdo-RG-0009) ; {@link IOException} si le fichier ne peut pas être lu du tout.
     */
    static int parcourir(Path fichier, Consumer<Entree> traiter) throws IOException {
        int lignesIgnorees = 0;
        int numero = 0;
        // RG-0009 : un octet qui n'est pas de l'UTF-8 valide est remplacé par U+FFFD, sans faire échouer la lecture.
        CharsetDecoder utf8Tolerant = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE);
        try (BufferedReader lecteur = new BufferedReader(
                new InputStreamReader(Files.newInputStream(fichier), utf8Tolerant))) {
            for (String ligne = lecteur.readLine(); ligne != null; ligne = lecteur.readLine()) {
                numero++;
                lignesIgnorees += ligne.isBlank() || lireLigne(ligne, numero, traiter) ? 0 : 1;
            }
        }
        return lignesIgnorees;
    }

    /** Passe l'entrée de la ligne à {@code traiter} ; faux si la ligne est illisible (rapportHebdo-RG-0009). */
    private static boolean lireLigne(String ligne, int numero, Consumer<Entree> traiter) {
        Optional<JsonNode> entree = objetJson(ligne);
        if (entree.isEmpty()) {
            return false;
        }
        // RG-0009 : un horodatage ou un répertoire illisible rend toute l'entrée illisible ; elle n'a aucun effet.
        try {
            traiter.accept(new Entree(numero, entree.get(), horodatage(entree.get()), repertoire(entree.get())));
            return true;
        } catch (DateTimeParseException | InvalidPathException e) {
            return false;
        }
    }

    /** L'objet JSON de la ligne ; vide si la ligne n'est pas du JSON, ou du JSON qui n'est pas une entrée. */
    private static Optional<JsonNode> objetJson(String ligne) {
        try {
            return Optional.of(JSON.readTree(ligne)).filter(JsonNode::isObject);
        } catch (JsonProcessingException e) {
            return Optional.empty();
        }
    }

    /**
     * rapportHebdo-RG-0004, liste blanche : seule une origine humaine désigne un message envoyé par l'utilisateur.
     * Format courant : {@code origin.kind} ; format plus ancien, sans {@code origin} : {@code turnOrigin}.
     */
    static boolean estPromptHumain(JsonNode entree) {
        JsonNode origine = entree.path("origin");
        String humaine = origine.isMissingNode()
                ? entree.path("turnOrigin").asText()
                : origine.path("kind").asText();
        return entree.path("type").asText().equals("user")
                && humaine.equals("human")
                && !entree.path("isMeta").asBoolean()
                && !entree.path("isCompactSummary").asBoolean()
                && !estCommandeTapee(debutDuTexte(entree));
    }

    /** Commande shell ({@code !…}, {@code <bash-…>}) ou de Claude Code ({@code /…}, {@code <command-…>}). */
    private static boolean estCommandeTapee(String texte) {
        return texte.startsWith("<bash-") || texte.startsWith("<command-");
    }

    /** Début du texte du message : le contenu s'il est une chaîne, sinon son premier bloc de texte. */
    private static String debutDuTexte(JsonNode entree) {
        JsonNode contenu = entree.path("message").path("content");
        if (contenu.isTextual()) {
            return contenu.asText();
        }
        for (JsonNode bloc : contenu) {
            if (bloc.path("type").asText().equals("text")) {
                return bloc.path("text").asText();
            }
        }
        return "";
    }

    /** rapportHebdo-RG-0007 : titre porté par l'entrée, s'il est de ce type ; un titre vide ou blanc est ignoré. */
    static Optional<String> titre(JsonNode entree, String type, String champ) {
        JsonNode titre = entree.path(champ);
        if (!entree.path("type").asText().equals(type) || !titre.isTextual() || titre.asText().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(titre.asText());
    }

    /** rapportHebdo-RG-0013 : identifiant de l'entrée ({@code uuid}), gardé quand elle est reprise ailleurs. */
    static Optional<String> idEntree(JsonNode entree) {
        return identifiant(entree.path("uuid"));
    }

    /** rapportHebdo-RG-0013 : un identifiant vide n'en est pas un (rapportHebdo-TECH-18). */
    static Optional<String> identifiant(JsonNode valeur) {
        return valeur.isTextual() && !valeur.asText().isEmpty() ? Optional.of(valeur.asText()) : Optional.empty();
    }

    /**
     * rapportHebdo-RG-0013 : sessions dont la session {@code id} est issue, d'après une entrée {@code derived-from} ;
     * compact désigne la session elle-même.
     */
    static void issueDe(JsonNode entree, String id, Set<String> issueDe) {
        if (!entree.path("type").asText().equals("derived-from")) {
            return;
        }
        for (JsonNode origine : entree.path("sessions")) {
            JsonNode idOrigine = origine.path("id");
            if (idOrigine.isTextual() && !idOrigine.asText().equals(id)) {
                issueDe.add(idOrigine.asText());
            }
        }
    }

    /** Horodatage de l'entrée, s'il y en a un ; {@link DateTimeParseException} s'il est illisible. */
    private static Optional<Instant> horodatage(JsonNode entree) {
        JsonNode timestamp = entree.path("timestamp");
        return timestamp.isTextual() ? Optional.of(Instant.parse(timestamp.asText())) : Optional.empty();
    }

    /** Répertoire de travail de l'entrée, s'il y en a un ; {@link InvalidPathException} s'il est illisible. */
    private static Optional<Path> repertoire(JsonNode entree) {
        JsonNode cwd = entree.path("cwd");
        return cwd.isTextual() ? Optional.of(Path.of(cwd.asText())) : Optional.empty();
    }
}
