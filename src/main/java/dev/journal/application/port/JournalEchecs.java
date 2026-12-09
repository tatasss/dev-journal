package dev.journal.application.port;

import dev.journal.application.EchecProduction;
import java.time.Instant;

/** Journal des rapports que le lancement programmé n'a pas pu produire (RG-0012, D-0018). */
public interface JournalEchecs {

    /** Ajoute l'échec au journal, à l'instant donné. */
    void consigner(Instant instant, EchecProduction echec);
}
