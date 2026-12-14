package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** RG-0006 : C1, rouge avant vert. */
public final class C1RougeAvantVert {

    /** Types de commit exemptés par défaut (liste modifiable). */
    public static final List<String> TYPES_EXEMPTES = List.of("refactor", "docs", "build", "chore", "test");

    public static final C1RougeAvantVert PAR_DEFAUT =
            new C1RougeAvantVert(FichiersClasses.PAR_DEFAUT, LancementTests.PAR_DEFAUT, TYPES_EXEMPTES);

    /** Type lu comme pour C3 : {@code <type>: <résumé>}. */
    private static final Pattern TYPE = Pattern.compile("^([a-z]+): .*\\S.*$");

    private final FichiersClasses fichiers;
    private final LancementTests lancements;
    private final List<String> typesExemptes;

    public C1RougeAvantVert(FichiersClasses fichiers, LancementTests lancements, List<String> typesExemptes) {
        this.fichiers = fichiers;
        this.lancements = lancements;
        this.typesExemptes = List.copyOf(typesExemptes);
    }

    /** RG-0014 : réglages en vigueur, pour le mode d'emploi. */
    public FichiersClasses fichiers() {
        return fichiers;
    }

    public LancementTests lancements() {
        return lancements;
    }

    public List<String> typesExemptes() {
        return typesExemptes;
    }

    /**
     * Les occasions des commits de session d'une session, d'après ses actions ; {@code racine} est la racine de sa
     * copie de travail, à laquelle les chemins modifiés sont rapportés.
     */
    public List<Occasion> occasions(List<Action> actions, List<CommitsDeSession.CommitDeSession> commits,
                                    Path racine) {
        return commits.stream().flatMap(commit -> occasion(actions, commit, racine).stream()).toList();
    }

    /**
     * Une occasion est datée de sa commande de commit ; un commit de session sans identifiant est une occasion
     * indéterminée.
     */
    private Optional<Occasion> occasion(List<Action> actions, CommitsDeSession.CommitDeSession commit,
                                        Path racine) {
        int rang = IntStream.range(0, actions.size())
                .filter(i -> actions.get(i).appel().id().equals(commit.idAppel())).findFirst().orElseThrow();
        Action commande = actions.get(rang);
        if (commit.commit().isEmpty()) {
            return Optional.of(new Occasion(Controle.C1, commande.date(), Verdict.INDETERMINEE));
        }
        CommitDuDepot duDepot = commit.commit().get();
        return exempte(duDepot) ? Optional.empty()
                : occasion(fenetre(actions, rang), commande, duDepot, racine);
    }

    /**
     * Fenêtre d'une commande de commit : les actions après la commande de commit réussie précédente (ou depuis le
     * début de la session) et avant elle (docs/tech/conformite.md, « Fenêtre d'une commande de commit »).
     */
    private static List<Action> fenetre(List<Action> actions, int fin) {
        int debut = IntStream.range(0, fin).filter(i -> commitReussi(actions.get(i))).map(i -> i + 1).max()
                .orElse(0);
        return actions.subList(debut, fin);
    }

    private static boolean commitReussi(Action action) {
        return CommandeShell.de(action.appel().cible().orElse("")).estUnCommit()
                && action.resultat().filter(Resultat.Reussi.class::isInstance).isPresent();
    }

    private boolean exempte(CommitDuDepot commit) {
        Matcher type = TYPE.matcher(commit.message().lines().findFirst().orElse(""));
        return type.matches() && typesExemptes.contains(type.group(1));
    }

    /**
     * T : première modification d'un test ; K : celle du premier code (docs/tech/conformite.md, « C1 ») ; sans
     * l'une ou l'autre, pas d'occasion.
     */
    private Optional<Occasion> occasion(List<Action> fenetre, Action commande, CommitDuDepot commit,
                                        Path racine) {
        Optional<Modification> test = premiere(fenetre, racine, commit, fichiers::estTest);
        Optional<Modification> code = premiere(fenetre, racine, commit, fichiers::estCode);
        if (test.isEmpty() || code.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(verdict(fenetre, new EnCause(commande, commit, test.get(), code.get())));
    }

    /** Ce que cite un écart : la commande de commit, son commit, et les premières modifications de test et de code. */
    private record EnCause(Action commande, CommitDuDepot commit, Modification test, Modification code) {

        Occasion ecart(String forme, List<Ecart.LancementCite> entre) {
            Ecart.CommitCite cite = new Ecart.CommitCite(Optional.of(commit.hashCourt()),
                    commit.message().lines().findFirst().orElse(""));
            return Occasion.ecart(Controle.C1, commande.date(), new Ecart(Optional.empty(), Optional.empty(),
                    Optional.of(commande.appel().position()), forme, Optional.empty(), Optional.of(cite),
                    List.of(test.fichier(), code.fichier()), entre,
                    List.of(new Ecart.FichierCite("test", test.fichier(), test.position()),
                            new Ecart.FichierCite("code", code.fichier(), code.position()))));
        }

        Occasion sans(Verdict verdict) {
            return new Occasion(Controle.C1, commande.date(), verdict);
        }
    }

    /**
     * La première modification d'un fichier du commit d'une sorte : son rang dans la fenêtre, le fichier, la position
     * de l'appel.
     */
    private record Modification(int rang, String fichier, Position position) {
    }

    private Occasion verdict(List<Action> fenetre, EnCause enCause) {
        if (enCause.code().rang() < enCause.test().rang()) {
            return enCause.ecart("code avant test", List.of());
        }
        List<Ecart.LancementCite> entre = fenetre.subList(enCause.test().rang(), enCause.code().rang()).stream()
                .filter(action -> lancements.reconnait(cible(action)))
                .flatMap(action -> Issue.de(action.resultat(), action.detail()).stream()
                        .map(issue -> new Ecart.LancementCite(cible(action), issue, action.appel().position())))
                .toList();
        List<Issue> issues = entre.stream().map(Ecart.LancementCite::issue).toList();
        if (issues.isEmpty()) {
            return enCause.ecart("aucun lancement entre test et code", entre);
        }
        if (issues.contains(Issue.EN_ECHEC)) {
            return enCause.sans(Verdict.RESPECT);
        }
        // Q-T5, RG-0016 : un lancement d'issue inconnue pourrait être l'échec.
        return issues.contains(Issue.INCONNUE) ? enCause.sans(Verdict.INDETERMINEE)
                : enCause.ecart("lancement sans échec entre test et code", entre);
    }

    private static String cible(Action action) {
        return action.appel().cible().orElse("");
    }

    /** La première action qui modifie un fichier du commit de cette sorte, chemins comparés casse ignorée. */
    private static Optional<Modification> premiere(List<Action> actions, Path racine, CommitDuDepot commit,
                                                   Predicate<String> sorte) {
        return IntStream.range(0, actions.size()).boxed()
                .flatMap(i -> modifies(actions.get(i), racine)
                        .flatMap(chemin -> commit.fichiers().stream().filter(chemin::equalsIgnoreCase))
                        .filter(sorte)
                        .map(fichier -> new Modification(i, fichier, actions.get(i).appel().position())))
                .findFirst();
    }

    /**
     * Les chemins, relatifs à la racine, des fichiers qu'une action modifie : par l'outil d'édition ou d'écriture
     * réussi, ou relevés par Claude Code pour une commande shell.
     */
    private static Stream<String> modifies(Action action, Path racine) {
        String outil = action.appel().nom();
        boolean reussi = action.resultat().filter(Resultat.Reussi.class::isInstance).isPresent();
        Stream<Path> parOutil = reussi && (outil.equals("Edit") || outil.equals("Write"))
                ? action.appel().cible().map(Path::of).stream() : Stream.empty();
        return Stream.concat(parOutil, action.detail().fichiersModifies().stream())
                .filter(chemin -> chemin.startsWith(racine))
                .map(chemin -> racine.relativize(chemin).toString().replace('\\', '/'));
    }
}
