package dev.journal.application;

import dev.journal.application.port.HistoriqueGit;
import dev.journal.application.port.SourceSessions;
import dev.journal.domaine.Projet;
import dev.journal.domaine.Session;
import java.nio.file.Path;
import java.util.List;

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
        return sources.sessions().stream()
                .filter(session -> session.repertoireLancement().map(this::projetDe).filter(projet::equals).isPresent())
                .toList();
    }

    private Projet projetDe(Path repertoireLancement) {
        return new Projet(git.racineDepot(repertoireLancement).orElse(repertoireLancement));
    }
}
