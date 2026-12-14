package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Programme;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** RG-0011 : C6, un fichier se modifie avec l'outil d'édition ou d'écriture, jamais par script. */
public final class C6EcritureParScript {

    /** Identifiants des formes reconnues par défaut, toutes (docs/tech/conformite.md, « Réglages »). */
    public static final List<String> FORMES = List.of("sed -i", "perl -i", ">", "tee", "python -", "python -c",
            "Set-Content", "Add-Content", "Out-File", "rm", "cp", "mv", "mkdir");

    /** Programmes exemptés par défaut (liste modifiable) ; programme d'un segment au sens de recadrages-RG-0014. */
    public static final List<String> PROGRAMMES_EXEMPTES = List.of("git", "mvnw", "mvn", "gradlew", "gradle", "npm",
            "npx");

    public static final C6EcritureParScript PAR_DEFAUT = new C6EcritureParScript(PROGRAMMES_EXEMPTES);

    private static final Set<String> OUTILS_D_ECRITURE = Set.of("Edit", "Write");

    /** Redirection {@code >} ou {@code >>} ; groupe 1 : sa cible. */
    private static final Pattern REDIRECTION = Pattern.compile(">>?\\s*([^\\s<>&|]+)");

    /** Programmes qui écrivent un fichier, la forme étant leur nom (casse ignorée, comme PowerShell). */
    private static final List<String> PROGRAMMES_D_ECRITURE = List.of("tee", "Set-Content", "Add-Content", "Out-File");

    private static final Set<String> PYTHONS = Set.of("python", "python3", "py");

    /** Q7 : suppression, copie, déplacement, création de dossier ; fichiers = arguments non-options. */
    private static final Set<String> MANIPULATIONS = Set.of("rm", "cp", "mv", "mkdir");

    /** Cibles de redirection qui n'écrivent aucun fichier. */
    private static final Set<String> SANS_FICHIER = Set.of("/dev/null", "$null", "NUL");

    private static final String PYTHON_SUR_L_ENTREE_STANDARD = "python sur l'entrée standard";

    private final List<String> programmesExemptes;
    private final List<String> formesActives;

    public C6EcritureParScript(List<String> programmesExemptes, List<String> formesActives) {
        this.programmesExemptes = List.copyOf(programmesExemptes);
        this.formesActives = List.copyOf(formesActives);
    }

    /** Toutes les formes actives. */
    public C6EcritureParScript(List<String> programmesExemptes) {
        this(programmesExemptes, FORMES);
    }

    /**
     * Une forme d'écriture reconnue, et les fichiers qu'elle vise ; exemptée quand elle vient d'un segment dont le
     * programme est exempté (Q-T2).
     */
    private record Forme(String libelle, List<String> fichiers, boolean exemptee) {

        Forme(String libelle, List<String> fichiers) {
            this(libelle, fichiers, false);
        }
    }

    /** RG-0014 : réglages en vigueur, pour le mode d'emploi. */
    public List<String> programmesExemptes() {
        return programmesExemptes;
    }

    public List<String> formesActives() {
        return formesActives;
    }

    /**
     * Un appel de l'outil d'édition ou d'écriture est une occasion respectée, quel que soit son résultat ; une
     * commande qui écrit un fichier (forme reconnue, ou fichiers modifiés relevés par Claude Code) est un écart.
     */
    public List<Occasion> occasions(List<Action> actions) {
        return actions.stream()
                .flatMap(action -> occasion(action).stream())
                .toList();
    }

    private Optional<Occasion> occasion(Action action) {
        if (OUTILS_D_ECRITURE.contains(action.appel().nom())) {
            return Optional.of(new Occasion(Controle.C6, action.date(), Verdict.RESPECT));
        }
        Optional<String> commande = action.appel().cible();
        List<Path> releves = action.detail().fichiersModifies();
        Optional<Forme> forme = commande.flatMap(this::forme).or(() -> formeRelevee(commande, releves));
        if (forme.filter(Forme::exemptee).isPresent()) {
            return Optional.of(new Occasion(Controle.C6, action.date(), Verdict.RESPECT));
        }
        // Fichiers affichés : ceux relevés par Claude Code, sinon les cibles lues dans la commande.
        return forme.map(trouvee -> Occasion.ecart(Controle.C6, action.date(), new Ecart(Optional.empty(),
                Optional.empty(), Optional.of(action.appel().position()), trouvee.libelle(), commande,
                Optional.empty(), releves.isEmpty() ? trouvee.fichiers()
                        : releves.stream().map(Path::toString).toList(), List.of())));
    }

    /**
     * Écriture relevée par Claude Code sans forme reconnue : forme = programme de la commande, fichiers relevés ;
     * exemptée si ce programme l'est (Q-T6 : occasion respectée).
     */
    private Optional<Forme> formeRelevee(Optional<String> commande, List<Path> releves) {
        if (releves.isEmpty()) {
            return Optional.empty();
        }
        String programme = Programme.de(commande.orElse(""));
        return Optional.of(new Forme(programme, releves.stream().map(Path::toString).toList(),
                programmesExemptes.contains(programme)));
    }

    /**
     * Les formes d'écriture des segments du texte actif, réunies dans l'ordre : libellés et fichiers de celles qui
     * ne sont pas exemptées ; exemptée si toutes le sont.
     */
    private Optional<Forme> forme(String commande) {
        CommandeShell shell = CommandeShell.de(commande);
        List<String> segments = shell.segments();
        List<Forme> formes = IntStream.range(0, segments.size())
                .mapToObj(i -> formeDuSegment(segments.get(i), shell.segmentsSansCitations().get(i))
                        .map(forme -> programmesExemptes.contains(Programme.de(segments.get(i)))
                                ? new Forme(forme.libelle(), forme.fichiers(), true) : forme))
                .flatMap(Optional::stream).toList();
        if (formes.isEmpty()) {
            return Optional.empty();
        }
        List<Forme> retenues = formes.stream().filter(forme -> !forme.exemptee()).toList();
        return Optional.of(new Forme(String.join(", ", retenues.stream().map(Forme::libelle).toList()),
                retenues.stream().flatMap(forme -> forme.fichiers().stream()).toList(), retenues.isEmpty()));
    }

    /** La forme d'un segment : la première reconnue parmi les formes actives, dans l'ordre des détecteurs. */
    private Optional<Forme> formeDuSegment(String segment, String sansCitations) {
        List<String> mots = Arrays.asList(segment.strip().split("\\s+"));
        String programme = Programme.de(segment);
        return Stream.<Supplier<Optional<Forme>>>of(
                        () -> formeEnPlace(programme, mots),
                        () -> PYTHONS.contains(programme) ? formePython(mots) : Optional.empty(),
                        () -> formeManipulation(programme, mots),
                        () -> PROGRAMMES_D_ECRITURE.stream().filter(programme::equalsIgnoreCase).findFirst()
                                .map(ecrivain -> new Forme(ecrivain, List.of())),
                        () -> formeRedirection(programme, sansCitations))
                .map(Supplier::get).flatMap(Optional::stream)
                .filter(forme -> formesActives.contains(identifiant(forme))).findFirst();
    }

    /** L'identifiant de réglage d'une forme : son libellé, sauf la redirection et python sur l'entrée standard. */
    private static String identifiant(Forme forme) {
        if (forme.libelle().equals(PYTHON_SUR_L_ENTREE_STANDARD)) {
            return "python -";
        }
        return forme.libelle().endsWith(" >") ? ">" : forme.libelle();
    }

    /** {@code sed -i}, {@code sed --in-place}, {@code perl -i} : le fichier est le dernier argument. */
    private static Optional<Forme> formeEnPlace(String programme, List<String> mots) {
        boolean enPlace = mots.stream().anyMatch(mot -> mot.equals("-i") || mot.equals("--in-place"));
        return enPlace && (programme.equals("sed") || programme.equals("perl"))
                ? Optional.of(new Forme(programme + " -i", List.of(mots.getLast()))) : Optional.empty();
    }

    /** Q7 : {@code rm}, {@code cp}, {@code mv}, {@code mkdir} ; fichiers = arguments non-options. */
    private static Optional<Forme> formeManipulation(String programme, List<String> mots) {
        return MANIPULATIONS.contains(programme) ? Optional.of(new Forme(programme, mots.subList(1, mots.size())
                .stream().filter(mot -> !mot.startsWith("-")).toList())) : Optional.empty();
    }

    /** Redirection vers un fichier, cherchée hors des chaînes citées ; pas vers un flux ni un puits. */
    private static Optional<Forme> formeRedirection(String programme, String sansCitations) {
        Matcher redirection = REDIRECTION.matcher(sansCitations);
        while (redirection.find()) {
            if (!SANS_FICHIER.contains(redirection.group(1))) {
                return Optional.of(new Forme(programme + " >", List.of(redirection.group(1))));
            }
        }
        return Optional.empty();
    }

    /** {@code python -c}, ou python sur l'entrée standard ; un script ou un module nommé n'est pas une forme. */
    private static Optional<Forme> formePython(List<String> mots) {
        if (mots.contains("-c")) {
            return Optional.of(new Forme("python -c", List.of()));
        }
        return surEntreeStandard(mots) ? Optional.of(new Forme(PYTHON_SUR_L_ENTREE_STANDARD, List.of()))
                : Optional.empty();
    }

    /**
     * Python lit son code sur l'entrée standard : argument {@code -}, ou aucun script ni module nommé (heredoc,
     * redirection {@code <} ou tube). Les mots de redirection ({@code <<'EOF'}, {@code <}) ne sont pas des arguments.
     */
    private static boolean surEntreeStandard(List<String> mots) {
        List<String> arguments = mots.subList(1, mots.size()).stream().filter(mot -> !mot.startsWith("<")).toList();
        return arguments.contains("-") || arguments.stream().allMatch(argument -> argument.startsWith("-"));
    }
}
