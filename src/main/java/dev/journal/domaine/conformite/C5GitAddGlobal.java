package dev.journal.domaine.conformite;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** RG-0010 : C5, git add nomme les fichiers un par un. */
public final class C5GitAddGlobal {

    /** Arguments qui ajoutent tout, par défaut (liste modifiable). */
    public static final C5GitAddGlobal PAR_DEFAUT = new C5GitAddGlobal(List.of("-A", "--all", "."));

    /** {@code git add} (ou {@code git.exe add}) au début d'un segment ; groupe 3 : les arguments. */
    private static final Pattern GIT_ADD = Pattern.compile("(^|[\\s/\\\\])git(\\.exe)?\\s+add(\\s.*|$)");

    private final List<String> argumentsGlobaux;

    public C5GitAddGlobal(List<String> argumentsGlobaux) {
        this.argumentsGlobaux = List.copyOf(argumentsGlobaux);
    }

    /** Une occasion par commande dont le texte actif contient un segment {@code git add}. */
    public List<Occasion> occasions(List<Action> actions) {
        return actions.stream()
                .filter(action -> action.appel().cible().isPresent())
                .filter(action -> segmentsGitAdd(action.appel().cible().orElseThrow()).findAny().isPresent())
                .map(action -> new Occasion(Controle.C5, action.date(),
                        segmentsGitAdd(action.appel().cible().orElseThrow()).anyMatch(this::global)
                                ? Verdict.ECART : Verdict.RESPECT))
                .toList();
    }

    private static Stream<String> segmentsGitAdd(String commande) {
        return CommandeShell.de(commande).segments().stream()
                .map(GIT_ADD::matcher).filter(Matcher::find).map(gitAdd -> gitAdd.group(3));
    }

    /** Un argument est exactement dans la liste : {@code -Av} ou {@code ./} n'y sont pas. */
    private boolean global(String arguments) {
        return Arrays.stream(arguments.strip().split("\\s+")).anyMatch(argumentsGlobaux::contains);
    }
}
