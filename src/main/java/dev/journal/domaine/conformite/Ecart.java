package dev.journal.domaine.conformite;

import dev.journal.domaine.Projet;
import dev.journal.domaine.recadrages.Position;
import java.util.List;
import java.util.Optional;

/**
 * RG-0013 : le contexte d'un écart. Projet et session sont donnés par la production du bilan ; le reste par le
 * contrôle. Un écart de C3 n'a pas de session.
 */
public record Ecart(Optional<Projet> projet, Optional<SessionCitee> session, Optional<Position> position,
                    String forme, Optional<String> commande, Optional<CommitCite> commit, List<String> fichiers,
                    List<LancementCite> lancements) {

    /** La session d'un écart : son identifiant et son titre affiché. */
    public record SessionCitee(String id, String titre) {
    }

    /** Un commit cité : identifiant court, absent pour un commit de session sans identifiant, et première ligne. */
    public record CommitCite(Optional<String> hashCourt, String premiereLigne) {
    }

    /** Un lancement de tests cité, avec son issue et sa position. */
    public record LancementCite(String commande, Issue issue, Position position) {
    }

    public Ecart {
        fichiers = List.copyOf(fichiers);
        lancements = List.copyOf(lancements);
    }

    /** Un écart sur une commande, à une position, avec sa forme. */
    public static Ecart surCommande(Position position, String forme, String commande) {
        return new Ecart(Optional.empty(), Optional.empty(), Optional.of(position), forme, Optional.of(commande),
                Optional.empty(), List.of(), List.of());
    }

    /** Le même écart, dans le projet et la session donnés. */
    public Ecart dans(Optional<Projet> leProjet, SessionCitee laSession) {
        return new Ecart(leProjet, Optional.of(laSession), position, forme, commande, commit, fichiers, lancements);
    }

    /** RG-0013 : un écart sans session (C3) reçoit seulement son projet. */
    public Ecart duProjet(Projet leProjet) {
        return new Ecart(Optional.of(leProjet), session, position, forme, commande, commit, fichiers, lancements);
    }
}
