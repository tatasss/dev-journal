package dev.journal.application;

import dev.journal.application.port.HistoriqueGit;
import dev.journal.application.port.LectureSessions;
import dev.journal.application.port.SourceSessions;
import dev.journal.domaine.EntreesReprises;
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
        return lectureDu(projet).sessions();
    }

    /**
     * Sessions rattachées au projet, avec le nombre de fichiers de session illisibles : on ne sait pas à quel projet
     * ils appartiennent, ils sont donc comptés tous projets confondus (RG-0009).
     */
    public LectureSessions lectureDu(Projet projet) {
        LectureSessions lecture = sources.sessions();
        // RG-0013 : sur toutes les sessions lues, avant le rattachement, car l'origine peut être dans un autre projet.
        return new LectureSessions(EntreesReprises.attribuer(lecture.sessions()).stream()
                .filter(session -> session.repertoireLancement().map(this::projetDe).filter(projet::equals).isPresent())
                .toList(), lecture.fichiersIllisibles());
    }

    /** RG-0012 : toutes les sessions, par projet ; une session sans répertoire de lancement n'en a aucun. */
    public Map<Projet, List<Session>> sessionsParProjet() {
        Map<Projet, List<Session>> parProjet = new LinkedHashMap<>();
        // RG-0013 : un projet dont les seuls prompts sont repris d'une autre session n'est pas actif.
        for (Session session : EntreesReprises.attribuer(sources.sessions().sessions())) {
            session.repertoireLancement().map(this::projetDe)
                    .ifPresent(projet -> parProjet.computeIfAbsent(projet, p -> new ArrayList<>()).add(session));
        }
        return parProjet;
    }

    private Projet projetDe(Path repertoireLancement) {
        return new Projet(git.racineDepot(repertoireLancement).orElse(repertoireLancement));
    }
}
