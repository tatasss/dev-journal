package dev.journal.domaine.recadrages;

import dev.journal.domaine.Session;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Une session principale vue comme la suite de ses échanges. Le répertoire de lancement peut manquer si le format
 * change ; {@code issueDe} donne les sessions dont elle a été tirée (RG-0007) ; {@code lignesIgnorees} compte les
 * lignes illisibles de son fichier (RG-0012) ; les titres sont ceux de rapportHebdo-RG-0007.
 */
public record JournalSession(String id, Optional<Path> repertoireLancement, List<Echange> echanges,
                             Set<String> issueDe, int lignesIgnorees, Optional<String> titreDonne,
                             Optional<String> titreGenere) {

    public JournalSession {
        echanges = List.copyOf(echanges);
        issueDe = Set.copyOf(issueDe);
    }

    /** Une session sans titre. */
    public JournalSession(String id, Optional<Path> repertoireLancement, List<Echange> echanges, Set<String> issueDe,
                          int lignesIgnorees) {
        this(id, repertoireLancement, echanges, issueDe, lignesIgnorees, Optional.empty(), Optional.empty());
    }

    /** RG-0010 : titre affiché selon rapportHebdo-RG-0007. */
    public String titreAffiche() {
        return titreDonne.or(() -> titreGenere).map(titre -> titre.replaceAll("\\R", " "))
                .orElse(Session.idCourt(id));
    }

    /** Les prompts humains de la session, dans l'ordre du fichier. */
    public List<Echange.Prompt> prompts() {
        return echanges.stream()
                .filter(Echange.Prompt.class::isInstance)
                .map(Echange.Prompt.class::cast)
                .toList();
    }
}
