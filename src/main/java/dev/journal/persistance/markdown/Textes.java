package dev.journal.persistance.markdown;

import static dev.journal.persistance.markdown.Nombres.compte;

import dev.journal.domaine.Projet;
import dev.journal.domaine.recadrages.Citation;
import dev.journal.domaine.recadrages.Releve;
import dev.journal.domaine.recadrages.Signal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/** Les textes copiés dans un relevé : masqués, tronqués, et les éléments courts qui les situent. */
final class Textes {

    static final String INCONNU = "inconnu";
    static final String INCONNUE = "inconnue";
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm");

    private final Releve releve;

    Textes(Releve releve) {
        this.releve = releve;
    }

    /**
     * Un texte copié hors citation (titre de motif, ligne d'occurrence) : masqué, tronqué, et sur une seule ligne,
     * chaque saut de ligne remplacé par « ⏎ » (recadrages-TECH-07).
     */
    String masque(String texte) {
        return cite(texte).replaceAll("\\R", "⏎");
    }

    /** RG-0015, RG-0010 : un texte copié, masqué puis tronqué à la limite ; la troncature est signalée. */
    String cite(String texte) {
        Citation citation = Citation.de(texte, releve.regles().limites().caracteres());
        return citation.tronque()
                ? citation.extrait() + " … (tronqué, sur " + compte(citation.longueurOrigine(), "caractère") + ")"
                : citation.extrait();
    }

    /** Date et heure locales, à la minute. */
    static String moment(LocalDateTime moment) {
        return MOMENT.format(moment);
    }

    /** Un instant, à l'heure locale de la période. */
    String moment(Instant instant) {
        return MOMENT.format(instant.atZone(releve.periode().fin().getZone()));
    }

    /** Le nom affiché du projet, « inconnu » s'il manque. */
    String projet(Optional<Projet> projet) {
        return projet.map(releve.nomsDesProjets()::get).orElse(INCONNU);
    }

    /** {@code Bash `git status`} ; l'outil et sa cible « inconnue » s'ils manquent (RG-0012). */
    String outil(Optional<Signal.Outil> outil) {
        return outil.map(connu -> connu.nom() + " `" + connu.cible().map(this::masque).orElse(INCONNUE) + "`")
                .orElse("outil inconnu");
    }

    /** RG-0003 : l'outil en cours quand l'utilisateur a interrompu, ou « réponse en cours ». */
    String pendant(Signal.Interruption interruption) {
        return "pendant " + interruption.outil().map(outil -> outil(Optional.of(outil)))
                .orElse("« réponse en cours »");
    }
}
