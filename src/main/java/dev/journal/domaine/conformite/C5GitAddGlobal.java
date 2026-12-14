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

    /** RG-0014 : réglage en vigueur, pour le mode d'emploi. */
    public List<String> argumentsGlobaux() {
        return argumentsGlobaux;
    }

    /** Une occasion par commande dont le texte actif contient un segment {@code git add}. */
    public List<Occasion> occasions(List<Action> actions) {
        return actions.stream()
                .filter(action -> action.appel().cible().isPresent())
                .filter(action -> segmentsGitAdd(action.appel().cible().orElseThrow()).findAny().isPresent())
                .map(this::occasion)
                .toList();
    }

    /** RG-0013 : un écart cite la commande, à la position de l'appel. */
    private Occasion occasion(Action action) {
        String commande = action.appel().cible().orElseThrow();
        return segmentsGitAdd(commande).anyMatch(this::global)
                ? Occasion.ecart(Controle.C5, action.date(),
                        Ecart.surCommande(action.appel().position(), "", commande))
                : new Occasion(Controle.C5, action.date(), Verdict.RESPECT);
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
