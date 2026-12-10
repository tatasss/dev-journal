package dev.journal.source.sessions;

import com.fasterxml.jackson.databind.JsonNode;
import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * La lecture d'un fichier de session, entrée par entrée, en suite d'échanges (format : docs/tech/recadrages.md,
 * « Lecture »).
 */
final class LectureJournal {

    /** RG-0003 : marqueur d'interruption, variante « for tool use » comprise (docs/session-format.md). */
    private static final String INTERRUPTION = "[Request interrupted by user";
    private static final String INTERRUPTION_OUTIL = "[Request interrupted by user for tool use]";
    /** RG-0003 : notification de tâche d'une commande arrêtée par l'utilisateur (docs/session-format.md). */
    private static final Pattern TACHE_ARRETEE =
            Pattern.compile("<tool-use-id>([^<]+)</tool-use-id>.*<status>killed</status>", Pattern.DOTALL);
    /** RG-0005 : paramètres qui donnent la cible d'un outil, dans l'ordre. */
    private static final List<String> CIBLES =
            List.of("command", "file_path", "notebook_path", "path", "pattern", "url", "query");

    /** Où et quand un échange a été écrit : commun à tous les échanges d'une même entrée. */
    private record Situation(Instant horodatage, Optional<String> idEntree, Position position) {
    }

    private final String id;
    private final Path fichier;
    private Optional<Path> repertoireLancement = Optional.empty();
    private Optional<String> titreDonne = Optional.empty();
    private Optional<String> titreGenere = Optional.empty();
    private final List<Echange> echanges = new ArrayList<>();
    private final Set<String> issueDe = new LinkedHashSet<>();
    /** RG-0003 : commandes arrêtées par l'utilisateur, d'après les notifications de tâche. */
    private final Set<String> arretees = new HashSet<>();
    /** RG-0003 : la dernière entrée user ou assistant est un refus de permission par l'utilisateur. */
    private boolean refusJusteAvant;

    LectureJournal(Path fichier) {
        this.fichier = fichier;
        this.id = LectureJsonl.idSession(fichier);
    }

    void lire(LectureJsonl.Entree lue) {
        if (repertoireLancement.isEmpty()) {
            repertoireLancement = lue.repertoire();
        }
        lue.horodatage().ifPresent(horodatage -> lireEchanges(lue, new Situation(horodatage,
                LectureJsonl.idEntree(lue.json()), new Position(fichier, lue.ligne()))));
        if (lue.type().equals("user") || lue.type().equals("assistant")) {
            refusJusteAvant = lue.json().path("toolDenialKind").asText().equals("user-rejected");
        }
        if (lue.type().equals("queue-operation")) {
            lireNotification(lue.json());
        }
        lireTitresEtOrigines(lue.json());
    }

    /** Le journal lu ; une commande arrêtée a un résultat « interrompu » (RG-0003, Q-T1). */
    JournalSession journal(int lignesIgnorees) {
        return new JournalSession(id, repertoireLancement, echanges.stream().map(this::siArretee).toList(), issueDe,
                lignesIgnorees, titreDonne, titreGenere);
    }

    private void lireEchanges(LectureJsonl.Entree lue, Situation situation) {
        JsonNode entree = lue.json();
        if (LectureJsonl.estPromptHumain(entree)) {
            echanges.add(new Echange.Prompt(situation.horodatage(), situation.idEntree(), situation.position(),
                    entree.path("message").path("content").asText()));
        }
        JsonNode blocs = entree.path("message").path("content");
        switch (lue.type()) {
            case "user" -> blocs.forEach(bloc -> lireBlocUser(entree, bloc, situation));
            case "assistant" -> blocs.forEach(bloc -> lireBlocAssistant(bloc, situation));
            default -> {
                // Les autres types ne portent pas d'échange.
            }
        }
    }

    private void lireBlocUser(JsonNode entree, JsonNode bloc, Situation situation) {
        if (estInterruption(bloc)) {
            interruption(bloc.path("text").asText(), situation);
        }
        if (bloc.path("type").asText().equals("tool_result")) {
            echanges.add(new Echange.ResultatOutil(situation.horodatage(), situation.idEntree(), situation.position(),
                    bloc.path("tool_use_id").asText(), LectureResultat.de(entree)));
        }
    }

    /** RG-0003 : un marqueur d'interruption qui ne fait pas qu'accompagner un refus par l'utilisateur. */
    private boolean estInterruption(JsonNode bloc) {
        return bloc.path("type").asText().equals("text") && bloc.path("text").asText().startsWith(INTERRUPTION)
                && !refusJusteAvant;
    }

    /** RG-0003 : l'interruption ; pendant un outil, le dernier appel sans résultat devient « interrompu ». */
    private void interruption(String texte, Situation situation) {
        if (texte.startsWith(INTERRUPTION_OUTIL)) {
            appelSansResultat().ifPresent(appel -> echanges.add(new Echange.ResultatOutil(situation.horodatage(),
                    situation.idEntree(), situation.position(), appel.id(), new Resultat.Interrompu())));
        }
        echanges.add(new Echange.Interruption(situation.horodatage(), situation.idEntree(), situation.position()));
    }

    private void lireBlocAssistant(JsonNode bloc, Situation situation) {
        switch (bloc.path("type").asText()) {
            case "text" -> echanges.add(new Echange.Reponse(situation.horodatage(), situation.idEntree(),
                    situation.position(), bloc.path("text").asText()));
            case "tool_use" -> echanges.add(new Echange.AppelOutil(situation.horodatage(), situation.idEntree(),
                    situation.position(), bloc.path("id").asText(), bloc.path("name").asText(),
                    cible(bloc.path("input"))));
            default -> {
                // thinking et autres blocs : sans effet sur le relevé.
            }
        }
    }

    private void lireNotification(JsonNode entree) {
        Matcher notification = TACHE_ARRETEE.matcher(entree.path("content").asText());
        if (notification.find()) {
            arretees.add(notification.group(1));
        }
    }

    /** rapportHebdo-RG-0007 : le dernier titre du fichier l'emporte ; un titre blanc est ignoré. */
    private void lireTitresEtOrigines(JsonNode entree) {
        titreDonne = LectureJsonl.titre(entree, "custom-title", "customTitle").or(() -> titreDonne);
        titreGenere = LectureJsonl.titre(entree, "ai-title", "aiTitle").or(() -> titreGenere);
        LectureJsonl.issueDe(entree, id, issueDe);
    }

    /** RG-0003 : le dernier appel d'outil qui n'a pas encore de résultat. */
    private Optional<Echange.AppelOutil> appelSansResultat() {
        Set<String> avecResultat = new HashSet<>();
        for (Echange echange : echanges.reversed()) {
            if (echange instanceof Echange.ResultatOutil resultat) {
                avecResultat.add(resultat.idAppel());
            } else if (echange instanceof Echange.AppelOutil appel && !avecResultat.contains(appel.id())) {
                return Optional.of(appel);
            }
        }
        return Optional.empty();
    }

    /** RG-0003 (Q-T1) : la notification arrive après le résultat, qu'elle change en « interrompu ». */
    private Echange siArretee(Echange echange) {
        if (echange instanceof Echange.ResultatOutil resultat && arretees.contains(resultat.idAppel())) {
            return new Echange.ResultatOutil(resultat.horodatage(), resultat.idEntree(), resultat.position(),
                    resultat.idAppel(), new Resultat.Interrompu());
        }
        return echange;
    }

    /** RG-0005 : la cible d'un appel d'outil ; vide si aucun paramètre connu ne la donne. */
    private static Optional<String> cible(JsonNode parametres) {
        return CIBLES.stream().map(parametres::path).filter(JsonNode::isTextual).map(JsonNode::asText).findFirst();
    }
}
