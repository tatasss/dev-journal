package dev.journal.source.sessions;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.cfg.JsonNodeFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import dev.journal.application.port.LectureSessions;
import dev.journal.application.port.SourceSessions;
import dev.journal.domaine.AppelModele;
import dev.journal.domaine.PromptHumain;
import dev.journal.domaine.Session;
import dev.journal.domaine.Tokens;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Sessions principales lues dans {@code ~/.claude/projects/<dossier>/<id>.jsonl}.
 * Toute la traduction du format (docs/session-format.md) reste ici.
 */
public final class JsonlSourceSessions implements SourceSessions {

    private static final String EXTENSION = ".jsonl";
    /** Décimaux lus exactement (RG-0006 : {@code totalCostUSD}), sans passer par un double. */
    private static final ObjectMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .disable(JsonNodeFeature.STRIP_TRAILING_BIGDECIMAL_ZEROES)
            .build();

    private final Path dossierSessions;

    public JsonlSourceSessions(Path dossierSessions) {
        this.dossierSessions = dossierSessions;
    }

    @Override
    public LectureSessions sessions() {
        if (!Files.isDirectory(dossierSessions)) {
            return new LectureSessions(List.of(), 0);
        }
        try (Stream<Path> fichiers = Files.find(dossierSessions, 2,
                (chemin, attributs) -> attributs.isRegularFile() && chemin.getFileName().toString().endsWith(EXTENSION))) {
            List<Optional<Session>> lues = fichiers.map(JsonlSourceSessions::lire).toList();
            int illisibles = (int) lues.stream().filter(Optional::isEmpty).count();
            return new LectureSessions(lues.stream().flatMap(Optional::stream).toList(), illisibles);
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture des sessions impossible : " + dossierSessions, e);
        }
    }

    /**
     * RG-0004, liste blanche : seule une origine humaine désigne un message envoyé par l'utilisateur.
     * Format courant : {@code origin.kind} ; format plus ancien, sans {@code origin} : {@code turnOrigin}.
     */
    private static boolean estPromptHumain(JsonNode entree) {
        JsonNode origine = entree.path("origin");
        String humaine = origine.isMissingNode()
                ? entree.path("turnOrigin").asText()
                : origine.path("kind").asText();
        return entree.path("type").asText().equals("user")
                && humaine.equals("human")
                && !entree.path("isMeta").asBoolean();
    }

    /** RG-0005 : le modèle {@code <synthetic>} désigne un message d'erreur généré localement, pas un appel. */
    private static boolean estAppelModele(JsonNode entree) {
        return entree.path("type").asText().equals("assistant")
                && !entree.path("message").path("model").asText().equals("<synthetic>");
    }

    /** RG-0007 : titre porté par l'entrée, s'il est de ce type ; un titre vide ou blanc est ignoré. */
    private static Optional<String> titre(JsonNode entree, String type, String champ) {
        JsonNode titre = entree.path(champ);
        if (!entree.path("type").asText().equals(type) || !titre.isTextual() || titre.asText().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(titre.asText());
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

    /** RG-0013 : identifiant de l'entrée ({@code uuid}), gardé quand Claude Code la reprend dans une autre session. */
    private static Optional<String> idEntree(JsonNode entree) {
        return identifiant(entree.path("uuid"));
    }

    /** RG-0013 : un identifiant vide n'en est pas un (rapportHebdo-TECH-18). */
    private static Optional<String> identifiant(JsonNode valeur) {
        return valeur.isTextual() && !valeur.asText().isEmpty() ? Optional.of(valeur.asText()) : Optional.empty();
    }

    /** RG-0005 : les quatre totaux d'un {@code message.usage}. */
    private static Tokens tokens(JsonNode usage) {
        return new Tokens(usage.path("input_tokens").asLong(), usage.path("output_tokens").asLong(),
                usage.path("cache_read_input_tokens").asLong(), usage.path("cache_creation_input_tokens").asLong());
    }

    /** La session du fichier ; vide si le fichier ne peut pas être lu du tout (RG-0009). */
    private static Optional<Session> lire(Path fichier) {
        String nom = fichier.getFileName().toString();
        String id = nom.substring(0, nom.length() - EXTENSION.length());
        Optional<Path> repertoireLancement = Optional.empty();
        List<PromptHumain> prompts = new ArrayList<>();
        // RG-0005 : un appel par requestId, à son premier morceau.
        Map<Object, AppelModele> appels = new LinkedHashMap<>();
        Optional<BigDecimal> dernierCout = Optional.empty();
        Optional<String> titreDonne = Optional.empty();
        Optional<String> titreGenere = Optional.empty();
        int lignesIgnorees = 0;
        Set<String> issueDe = new LinkedHashSet<>();
        // RG-0009 : un octet qui n'est pas de l'UTF-8 valide est remplacé par U+FFFD, sans faire échouer la lecture.
        CharsetDecoder utf8Tolerant = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE);
        try (BufferedReader lecteur = new BufferedReader(
                new InputStreamReader(Files.newInputStream(fichier), utf8Tolerant))) {
            for (String ligne = lecteur.readLine(); ligne != null; ligne = lecteur.readLine()) {
                if (ligne.isBlank()) {
                    continue;
                }
                JsonNode entree;
                try {
                    entree = JSON.readTree(ligne);
                } catch (JsonProcessingException e) {
                    // RG-0009 : ligne illisible, ignorée et comptée.
                    lignesIgnorees++;
                    continue;
                }
                if (!entree.isObject()) {
                    // RG-0009 : du JSON, mais pas une entrée.
                    lignesIgnorees++;
                    continue;
                }
                // RG-0009 : un horodatage ou un répertoire illisible rend toute l'entrée illisible ; elle n'a aucun effet.
                Optional<Instant> horodatage;
                Optional<Path> repertoire;
                try {
                    horodatage = horodatage(entree);
                    repertoire = repertoire(entree);
                } catch (DateTimeParseException | InvalidPathException e) {
                    lignesIgnorees++;
                    continue;
                }
                if (repertoireLancement.isEmpty()) {
                    repertoireLancement = repertoire;
                }
                if (estPromptHumain(entree) && horodatage.isPresent()) {
                    prompts.add(new PromptHumain(horodatage.get(), idEntree(entree)));
                }
                JsonNode usage = entree.path("message").path("usage");
                if (estAppelModele(entree) && usage.isObject() && horodatage.isPresent()) {
                    JsonNode requestId = entree.path("requestId");
                    // Sans requestId, rien ne relie l'entrée à d'autres morceaux : c'est un appel à elle seule.
                    Object cle = requestId.isTextual() ? requestId.asText() : new Object();
                    // RG-0013 : la copie d'un appel garde son requestId et l'uuid de chaque morceau.
                    Optional<String> idAppel = identifiant(requestId).or(() -> idEntree(entree));
                    appels.putIfAbsent(cle, new AppelModele(horodatage.get(), tokens(usage), idAppel));
                }
                // RG-0006 : coût cumulé, sans horodatage ; le dernier du fichier l'emporte.
                JsonNode totalCostUSD = entree.path("totalCostUSD");
                if (entree.path("type").asText().equals("cost-state") && totalCostUSD.isNumber()) {
                    dernierCout = Optional.of(totalCostUSD.decimalValue());
                }
                // RG-0013 : sessions dont celle-ci est issue, sans horodatage ; compact désigne la session elle-même.
                if (entree.path("type").asText().equals("derived-from")) {
                    for (JsonNode origine : entree.path("sessions")) {
                        if (origine.path("id").isTextual() && !origine.path("id").asText().equals(id)) {
                            issueDe.add(origine.path("id").asText());
                        }
                    }
                }
                // RG-0007 : titres répétés, sans horodatage ; le dernier du fichier l'emporte.
                Optional<String> donne = titre(entree, "custom-title", "customTitle");
                if (donne.isPresent()) {
                    titreDonne = donne;
                }
                Optional<String> genere = titre(entree, "ai-title", "aiTitle");
                if (genere.isPresent()) {
                    titreGenere = genere;
                }
            }
            return Optional.of(new Session(id, repertoireLancement, prompts, List.copyOf(appels.values()), dernierCout,
                    titreDonne, titreGenere, lignesIgnorees, issueDe));
        } catch (IOException e) {
            // RG-0009 : fichier verrouillé ou interdit, sauté sans faire échouer la lecture des autres.
            return Optional.empty();
        }
    }
}
