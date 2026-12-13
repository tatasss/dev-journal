package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Resultat;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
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

    /**
     * Les occasions des commits de session d'une session, d'après ses actions ; {@code racine} est la racine de sa
     * copie de travail, à laquelle les chemins modifiés sont rapportés.
     */
    public List<Occasion> occasions(List<Action> actions, List<CommitsDeSession.CommitDeSession> commits,
                                    Path racine) {
        return commits.stream().flatMap(commit -> occasion(actions, commit, racine).stream()).toList();
    }

    /** Un commit de session sans identifiant est une occasion indéterminée, datée de sa commande. */
    private Optional<Occasion> occasion(List<Action> actions, CommitsDeSession.CommitDeSession commit,
                                        Path racine) {
        if (commit.commit().isEmpty()) {
            Instant date = actions.stream().filter(action -> action.appel().id().equals(commit.idAppel()))
                    .findFirst().orElseThrow().date();
            return Optional.of(new Occasion(Controle.C1, date, Verdict.INDETERMINEE));
        }
        CommitDuDepot duDepot = commit.commit().get();
        return exempte(duDepot) ? Optional.empty()
                : occasion(fenetre(actions, commit.idAppel()), duDepot, racine);
    }

    /**
     * Fenêtre d'une commande de commit : les actions après la commande de commit réussie précédente (ou depuis le
     * début de la session) et avant elle (docs/tech/conformite.md, « Fenêtre d'une commande de commit »).
     */
    private static List<Action> fenetre(List<Action> actions, String idCommande) {
        int fin = IntStream.range(0, actions.size())
                .filter(i -> actions.get(i).appel().id().equals(idCommande)).findFirst().orElse(actions.size());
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
    private Optional<Occasion> occasion(List<Action> actions, CommitDuDepot commit, Path racine) {
        OptionalInt premierTest = premiere(actions, racine, duCommit(commit, fichiers::estTest));
        OptionalInt premierCode = premiere(actions, racine, duCommit(commit, fichiers::estCode));
        if (premierTest.isEmpty() || premierCode.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(verdict(actions, commit, premierTest.getAsInt(), premierCode.getAsInt()));
    }

    /** Un chemin modifié par Claude qui est, casse ignorée, un fichier du commit de cette sorte. */
    private static Predicate<String> duCommit(CommitDuDepot commit, Predicate<String> sorte) {
        return chemin -> commit.fichiers().stream()
                .anyMatch(fichier -> fichier.equalsIgnoreCase(chemin) && sorte.test(fichier));
    }

    private Occasion verdict(List<Action> actions, CommitDuDepot commit, int test, int code) {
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
                .filter(i -> modifies(actions.get(i), racine).anyMatch(sorte)).findFirst();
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

    private static Occasion ecart(CommitDuDepot commit, String forme) {
        return Occasion.ecart(Controle.C1, commit.dateCommit(), new Ecart(Optional.empty(), Optional.empty(),
                Optional.empty(), forme, Optional.empty(), Optional.empty(), List.of(), List.of()));
    }
}
