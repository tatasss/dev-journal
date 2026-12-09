package dev.journal.application;

import dev.journal.application.port.HistoriqueGit;
import dev.journal.application.port.SourceSessions;
import dev.journal.domaine.Projet;
import dev.journal.domaine.Session;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Le projet d'une session est son répertoire de lancement, ramené à la racine git (RG-0002). */
public final class RattachementProjet {

    private final SourceSessions sources;
    private final HistoriqueGit git;

    public RattachementProjet(SourceSessions sources, HistoriqueGit git) {
        this.sources = sources;
        this.git = git;
    }

    /** Projet désigné par l'utilisateur. */
    public Projet projetDesigne(Path repertoire) {
        return projetDe(repertoire);
    }

    /** Sessions rattachées au projet. */
    public List<Session> sessionsDu(Projet projet) {
        return sources.sessions().sessions().stream()
                .filter(session -> session.repertoireLancement().map(this::projetDe).filter(projet::equals).isPresent())
                .toList();
    }

    /** RG-0012 : toutes les sessions, par projet ; une session sans répertoire de lancement n'en a aucun. */
    public Map<Projet, List<Session>> sessionsParProjet() {
        Map<Projet, List<Session>> parProjet = new LinkedHashMap<>();
        for (Session session : sources.sessions().sessions()) {
            session.repertoireLancement().map(this::projetDe)
                    .ifPresent(projet -> parProjet.computeIfAbsent(projet, p -> new ArrayList<>()).add(session));
        }
        return parProjet;
    }

    private Projet projetDe(Path repertoireLancement) {
        return new Projet(git.racineDepot(repertoireLancement).orElse(repertoireLancement));
    }
}
