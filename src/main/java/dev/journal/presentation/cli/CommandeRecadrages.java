package dev.journal.presentation.cli;

import dev.journal.application.recadrages.NombreDeSemaines;
import dev.journal.application.recadrages.ProduireReleve;
import java.time.LocalDate;
import java.util.concurrent.Callable;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

/** {@code dev-journal recadrages [--semaines <N>] [--semaine <AAAA-MM-JJ>]} : relevé des recadrages, tous projets. */
@Command(name = "recadrages", description = "Produit le relevé des recadrages de plusieurs semaines, tous projets.")
final class CommandeRecadrages implements Callable<Integer> {

    private final Environnement environnement;

    // Lu comme du texte : une valeur illisible donne la valeur par défaut et un avertissement (RG-0001).
    @Option(names = "--semaines", paramLabel = "N", description = "Nombre de semaines. Par défaut : 4.")
    private String semaines;

    @Option(names = "--semaine", paramLabel = "AAAA-MM-JJ",
            description = "Date de fin de la dernière semaine. Par défaut : la dernière semaine complète.")
    private LocalDate semaine;

    CommandeRecadrages(Environnement environnement) {
        this.environnement = environnement;
    }

    @Override
    public Integer call() {
        Assemblage assemblage = new Assemblage(environnement);
        NombreDeSemaines nombre = NombreDeSemaines.lire(semaines);
        nombre.avertissement().ifPresent(environnement.sortie()::println);
        ProduireReleve produireReleve = assemblage.produireReleve();
        assemblage.afficher(semaine == null ? produireReleve.produire(nombre) : produireReleve.produire(nombre, semaine));
        return 0;
    }
}
