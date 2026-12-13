package dev.journal.application.conformite;

import dev.journal.application.RattachementProjet;
import dev.journal.application.conformite.port.LectureConformite;
import dev.journal.application.conformite.port.MiseEnFormeBilan;
import dev.journal.application.conformite.port.SourceConformite;
import dev.journal.application.recadrages.NombreDeSemaines;
import dev.journal.application.recadrages.port.DepotReleves;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import dev.journal.domaine.conformite.Bilan;
import dev.journal.domaine.conformite.C5GitAddGlobal;
import dev.journal.domaine.conformite.JournalConformite;
import dev.journal.domaine.conformite.Occasion;
import dev.journal.domaine.recadrages.Periode;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** Produit le bilan de conformité, tous projets, sur plusieurs semaines. */
public final class ProduireBilan {

    private final Clock horloge;
    private final ReglageReset reglage;
    private final SourceConformite source;
    private final RattachementProjet rattachement;
    private final MiseEnFormeBilan miseEnForme;
    private final DepotReleves depot;

    public ProduireBilan(Clock horloge, ReglageReset reglage, SourceConformite source, RattachementProjet rattachement,
                         MiseEnFormeBilan miseEnForme, DepotReleves depot) {
        this.horloge = horloge;
        this.reglage = reglage;
        this.source = source;
        this.rattachement = rattachement;
        this.miseEnForme = miseEnForme;
        this.depot = depot;
    }

    /** Produit le bilan dont la dernière semaine est la dernière semaine complète selon l'horloge. */
    public BilanProduit produire(NombreDeSemaines semaines) {
        return produire(semaines,
                Semaine.derniereComplete(horloge.instant(), reglage, horloge.getZone()).fin().toLocalDate());
    }

    /**
     * Produit le bilan dont la dernière semaine est celle désignée par {@code date} (une date quelconque est ramenée
     * à la fin de sa semaine), et renvoie l'emplacement du fichier.
     */
    public BilanProduit produire(NombreDeSemaines semaines, LocalDate date) {
        LocalDate dateFin = Semaine.designeePar(date, reglage, horloge.getZone()).fin().toLocalDate();
        Periode periode = Periode.seTerminantLe(dateFin, semaines.valeur(), reglage, horloge.getZone());
        Path fichier = depot.ecrire(dateFin, semaines.valeur(), miseEnForme.mettreEnForme(bilan(periode)));
        return new BilanProduit(fichier);
    }

    /** RG-0001 : seules les occasions datées dans la période, dans les sessions analysées, comptent. */
    private Bilan bilan(Periode periode) {
        LectureConformite lecture = source.lire();
        SessionsDeLaPeriode sessions = new SessionsDeLaPeriode(
                lecture.journaux().stream().map(JournalConformite::journal).toList(), periode, rattachement);
        List<Occasion> occasions = sessions.journaux().stream()
                .flatMap(journal -> C5GitAddGlobal.occasions(journal).stream())
                .filter(occasion -> periode.contient(occasion.date()))
                .toList();
        return new Bilan(periode, occasions);
    }
}
