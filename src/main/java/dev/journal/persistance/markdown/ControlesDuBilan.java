package dev.journal.persistance.markdown;

import dev.journal.domaine.Projet;
import dev.journal.domaine.conformite.Controle;
import dev.journal.domaine.conformite.Portee;
import dev.journal.domaine.conformite.ReglagesDesControles;
import dev.journal.domaine.recadrages.NomsDesProjets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** conformite-RG-0014 : la définition de chaque contrôle dans le mode d'emploi, avec les projets où il s'applique. */
final class ControlesDuBilan {

    private ControlesDuBilan() {
    }

    static String controles(Portee portee, ReglagesDesControles reglages) {
        Set<Projet> tous = new HashSet<>();
        portee.activations().values().forEach(tous::addAll);
        portee.exclusions().values().forEach(tous::addAll);
        Map<Projet, String> noms = NomsDesProjets.de(tous);
        StringBuilder texte = new StringBuilder("Contrôles :\n");
        for (Controle controle : Controle.values()) {
            texte.append("- ").append(controle).append(' ').append(controle.nom()).append(" — ")
                    .append(definition(controle, reglages)).append(" Projets : ")
                    .append(projets(portee, controle, noms)).append(".\n");
        }
        return texte.toString();
    }

    /** RG-0014 : ce que le contrôle vérifie, avec ses réglages en vigueur ; Q6 pour C2. */
    private static String definition(Controle controle, ReglagesDesControles reglages) {
        return switch (controle) {
            case C1 -> "commit de session (hors " + valeurs(reglages.c1().typesExemptes()) + ") qui touche un test"
                    + " et du code modifiés par Claude : un lancement de tests en échec doit séparer la première"
                    + " modification du test et celle du code. Tests : "
                    + valeurs(reglages.c1().fichiers().motifsTest()) + ". Code : "
                    + valeurs(reglages.c1().fichiers().extensions()) + ". Lancements de tests : "
                    + valeurs(reglages.c1().lancements().motifs()) + ".";
            case C2 -> "commande de commit réussie précédée d'un lancement de tests : le dernier ne doit pas être en"
                    + " échec. Lancements de tests : " + valeurs(reglages.c2().lancements().motifs()) + ". Un build"
                    + " rouge à cause des scénarios bout à bout compte comme écart (faux positif accepté).";
            case C3 -> "commit co-écrit par Claude, hors merge : première ligne « type: résumé », type parmi "
                    + valeurs(reglages.c3().types()) + " ; ligne `Refs:` exigée pour "
                    + valeurs(reglages.c3().typesRefs()) + ".";
            case C4 -> "commande de commit réussie : pas sur " + valeurs(reglages.c4().branchesPrincipales()) + ".";
            case C5 -> "commande `git add`, même refusée : sans " + valeurs(reglages.c5().argumentsGlobaux()) + ".";
            case C6 -> "outil d'édition ou d'écriture, ou commande shell qui écrit un fichier : pas d'écriture par"
                    + " script. Formes : " + valeurs(reglages.c6().formesActives()) + ". Exemptés : "
                    + valeurs(reglages.c6().programmesExemptes()) + ".";
        };
    }

    private static String valeurs(List<String> valeurs) {
        return valeurs.stream().map(valeur -> "`" + valeur + "`").collect(Collectors.joining(", "));
    }

    /** RG-0002 : « tous » (sauf les exclus) pour C5 et C6 ; pour C1 à C4, les activés non exclus, « aucun » sinon. */
    private static String projets(Portee portee, Controle controle, Map<Projet, String> noms) {
        Set<Projet> exclus = portee.exclusions().getOrDefault(controle, Set.of());
        if (controle == Controle.C5 || controle == Controle.C6) {
            return exclus.isEmpty() ? "tous" : "tous sauf " + liste(exclus, noms);
        }
        Set<Projet> actives = new HashSet<>(portee.activations().getOrDefault(controle, Set.of()));
        actives.removeAll(exclus);
        return actives.isEmpty() ? "aucun" : liste(actives, noms);
    }

    private static String liste(Set<Projet> projets, Map<Projet, String> noms) {
        return projets.stream().map(noms::get).sorted().collect(Collectors.joining(", "));
    }
}
