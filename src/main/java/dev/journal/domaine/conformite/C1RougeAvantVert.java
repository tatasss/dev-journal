package dev.journal.domaine.conformite;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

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

    /**
     * Les occasions des commits de session d'une session, d'après ses actions ; {@code racine} est la racine de sa
     * copie de travail, à laquelle les chemins modifiés sont rapportés.
     */
    public List<Occasion> occasions(List<Action> actions, List<CommitsDeSession.CommitDeSession> commits,
                                    Path racine) {
        return commits.stream().map(commit -> commit.commit().orElseThrow()).filter(commit -> !exempte(commit))
                .map(commit -> occasion(actions, commit, racine)).toList();
    }

    private boolean exempte(CommitDuDepot commit) {
        Matcher type = TYPE.matcher(commit.message().lines().findFirst().orElse(""));
        return type.matches() && typesExemptes.contains(type.group(1));
    }

    /** T : première modification d'un test ; K : celle du premier code (docs/tech/conformite.md, « C1 »). */
    private Occasion occasion(List<Action> actions, CommitDuDepot commit, Path racine) {
        int test = premiere(actions, racine, fichiers::estTest).orElseThrow();
        int code = premiere(actions, racine, fichiers::estCode).orElseThrow();
        if (code < test) {
            return ecart(commit, "code avant test");
        }
        List<Issue> issues = IntStream.range(test, code).mapToObj(actions::get)
                .filter(action -> lancements.reconnait(action.appel().cible().orElse("")))
                .flatMap(action -> Issue.de(action.resultat(), action.detail()).stream()).toList();
        if (issues.isEmpty()) {
            return ecart(commit, "aucun lancement entre test et code");
        }
        if (issues.contains(Issue.EN_ECHEC)) {
            return new Occasion(Controle.C1, commit.dateCommit(), Verdict.RESPECT);
        }
        // Q-T5, RG-0016 : un lancement d'issue inconnue pourrait être l'échec.
        return issues.contains(Issue.INCONNUE)
                ? new Occasion(Controle.C1, commit.dateCommit(), Verdict.INDETERMINEE)
                : ecart(commit, "lancement sans échec entre test et code");
    }

    /** Le rang de la première action qui modifie un fichier de cette sorte. */
    private static OptionalInt premiere(List<Action> actions, Path racine, Predicate<String> sorte) {
        return IntStream.range(0, actions.size())
                .filter(i -> modifie(actions.get(i), racine).filter(sorte).isPresent()).findFirst();
    }

    /** Le chemin, relatif à la racine, du fichier qu'une action modifie par l'outil d'édition ou d'écriture. */
    private static Optional<String> modifie(Action action, Path racine) {
        String outil = action.appel().nom();
        if (!outil.equals("Edit") && !outil.equals("Write")) {
            return Optional.empty();
        }
        return action.appel().cible()
                .map(cible -> racine.relativize(Path.of(cible)).toString().replace('\\', '/'));
    }

    private static Occasion ecart(CommitDuDepot commit, String forme) {
        return Occasion.ecart(Controle.C1, commit.dateCommit(), new Ecart(Optional.empty(), Optional.empty(),
                Optional.empty(), forme, Optional.empty(), Optional.empty(), List.of(), List.of()));
    }
}
