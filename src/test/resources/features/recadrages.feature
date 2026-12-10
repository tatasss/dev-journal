# language: fr
# Statut : validée
# Fiche fonctionnelle : docs/features/recadrages.md

Fonctionnalité: Relevé des recadrages
  Sur plusieurs semaines et tous les projets, dev-journal relève où
  l'utilisateur a dû recadrer Claude, ce qui a été refusé ou a échoué, les
  consignes redonnées d'une session à l'autre et le travail annulé, regroupés
  en motifs, pour que Claude en tire des propositions à la demande.

  Les actions de Claude décrites sans heure suivent, dans la session, l'étape
  qui les précède.

  Contexte:
    Étant donné que l'heure locale de la machine est celle de Paris
    Et que la semaine se termine chaque dimanche à 11:00

  @recadrages-RG-0001
  Règle: Le relevé porte sur tous les projets, sur plusieurs semaines

    @recadrages-RG-0001-CA-01
    Scénario: Seules les sessions qui ont un prompt humain dans la période sont analysées
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute le relevé » le jeudi 10 décembre 2026 à 10:00
      Et une session "S2" lancée depuis "D:\dev\emploie"
      Et la session "S2" contient le prompt humain « corrige le formulaire » le vendredi 11 décembre 2026 à 10:00
      Et une session "S3" lancée depuis "D:\dev\emploie"
      Et la session "S3" contient le prompt humain « prépare la base » le mardi 10 novembre 2026 à 10:00
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le mode d'emploi du relevé indique 2 sessions et 2 projets analysés

    @recadrages-RG-0001-CA-02
    Scénario: Un nombre de semaines illisible donne 4 semaines et un avertissement
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute le relevé » le jeudi 10 décembre 2026 à 10:00
      Quand je lance le relevé avec le nombre de semaines « quatre », se terminant le 13 décembre 2026
      Alors le relevé couvre du dimanche 15 novembre 2026 à 11:00 au dimanche 13 décembre 2026 à 11:00
      Et un avertissement sur le nombre de semaines est affiché à l'écran

    @recadrages-RG-0001-CA-03
    Scénario: Le mode d'emploi indique le plus ancien prompt humain trouvé
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « reprends le cadrage » le jeudi 19 novembre 2026 à 09:30
      Et la session "S1" contient le prompt humain « ajoute le relevé » le jeudi 10 décembre 2026 à 10:00
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le mode d'emploi du relevé indique que le plus ancien prompt humain trouvé date du jeudi 19 novembre 2026 à 09:30

  @recadrages-RG-0002
  Règle: Un prompt humain qui contient un marqueur, hors premier prompt de la session, est un recadrage

    @recadrages-RG-0002-CA-01
    Scénario: Un prompt avec deux marqueurs est un recadrage
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « nettoie le dossier docs » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude répond « J'ai supprimé les anciens fichiers. »
      Et la session "S1" contient le prompt humain « non, pas ça : garde le fichier tel quel » le jeudi 10 décembre 2026 à 10:05
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste le recadrage « non, pas ça : garde le fichier tel quel » de la session "S1"
      Et ce recadrage indique les marqueurs « non » et « pas ça »

    @recadrages-RG-0002-CA-02
    Scénario: Le premier prompt d'une session n'est pas un recadrage
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « Non, on repart de zéro sur ce projet » le jeudi 10 décembre 2026 à 10:00
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé ne liste aucun recadrage par le texte

    @recadrages-RG-0002-CA-03
    Scénario: Les marqueurs sont trouvés sans tenir compte de la casse ni des accents
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « lance la migration » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude répond « La migration est lancée. »
      Et la session "S1" contient le prompt humain « ANNULE et arrete tout » le jeudi 10 décembre 2026 à 10:05
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste le recadrage « ANNULE et arrete tout » de la session "S1"
      Et ce recadrage indique les marqueurs « annule » et « arrête »

    @recadrages-RG-0002-CA-04
    Scénario: Un marqueur à l'infinitif est trouvé
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « commite le travail » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude répond « C'est commité. »
      Et la session "S1" contient le prompt humain « il faut annuler ce commit » le jeudi 10 décembre 2026 à 10:05
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste le recadrage « il faut annuler ce commit » de la session "S1"
      Et ce recadrage indique le marqueur « annuler »

    @recadrages-RG-0002-CA-05
    Scénario: Le premier prompt propre à une session reprise peut être un recadrage
      Étant donné une session "A" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "A" contient le prompt humain « commence le refactor » le mercredi 9 décembre 2026 à 10:00
      Et dans la session "A", Claude répond « Le refactor est commencé. »
      Et une session "B" reprise depuis la session "A", dont elle recopie les entrées
      Et la session "B" contient le prompt humain « non, reprends depuis le test rouge » le jeudi 10 décembre 2026 à 10:00
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste le recadrage « non, reprends depuis le test rouge » de la session "B"

  @recadrages-RG-0003
  Règle: Un arrêt de Claude par l'utilisateur est une interruption, rattachée au prompt qui suit

    @recadrages-RG-0003-CA-01
    Scénario: Une interruption pendant une commande, suivie d'un prompt
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « vérifie que tout passe » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « mvnw verify »
      Et l'utilisateur arrête cette commande
      Et la session "S1" contient le prompt humain « pas le build complet, juste les tests » le jeudi 10 décembre 2026 à 10:05
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste une interruption de la session "S1" pendant la commande « mvnw verify »
      Et le prompt « pas le build complet, juste les tests » est rattaché à cette interruption
      Et le relevé ne liste pas « pas le build complet, juste les tests » parmi les recadrages par le texte

    @recadrages-RG-0003-CA-01
    Scénario: Une commande arrêtée depuis la liste des tâches, suivie d'un prompt
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « vérifie que tout passe » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « mvnw verify »
      Et l'utilisateur arrête cette commande depuis la liste des tâches de l'application
      Et la session "S1" contient le prompt humain « pas le build complet, juste les tests » le jeudi 10 décembre 2026 à 10:05
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste une interruption de la session "S1" pendant la commande « mvnw verify »
      Et le prompt « pas le build complet, juste les tests » est rattaché à cette interruption
      Et le relevé ne liste pas « pas le build complet, juste les tests » parmi les recadrages par le texte

    @recadrages-RG-0003-CA-02
    Scénario: Une interruption pendant une réponse, sans prompt ensuite
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « explique le format des sessions » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude répond « Le format des sessions est »
      Et l'utilisateur interrompt Claude pendant sa réponse
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste une interruption de la session "S1" pendant « réponse en cours »
      Et aucun prompt n'est rattaché à cette interruption

  @recadrages-RG-0004
  Règle: Une action de Claude bloquée avant d'être exécutée est un refus

    @recadrages-RG-0004-CA-01
    Scénario: Un refus par un hook n'est pas une erreur d'outil
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « pousse la branche » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « git push --force »
      Et le hook « bloquer-git » refuse cette commande avec le message « push forcé interdit »
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste un refus d'origine « hook » par le hook « bloquer-git », sur la commande « git push --force », avec le message « push forcé interdit »
      Et le relevé ne liste aucune erreur d'outil

    @recadrages-RG-0004-CA-02
    Scénario: Un accord ponctuel n'est pas relevé
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « lance les tests » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « mvnw test »
      Et l'utilisateur accorde ponctuellement cette commande
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé ne liste aucun refus

  @recadrages-RG-0005
  Règle: Un appel d'outil que l'outil n'a pas pu exécuter est une erreur d'outil

    @recadrages-RG-0005-CA-01
    Scénario: Un texte à remplacer introuvable est une erreur d'outil
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « renomme la méthode » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude modifie le fichier « src/A.java »
      Et l'outil répond l'erreur « le texte à remplacer est introuvable dans le fichier »
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste une erreur d'outil de modification sur le fichier « src/A.java », avec le message « le texte à remplacer est introuvable dans le fichier »

    @recadrages-RG-0005-CA-02
    Scénario: Une commande arrêtée par l'utilisateur n'est ni une erreur ni une commande en échec
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « vérifie que tout passe » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « mvnw verify »
      Et l'utilisateur arrête cette commande
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste une interruption de la session "S1" pendant la commande « mvnw verify »
      Et le relevé ne liste aucune erreur d'outil
      Et le relevé ne liste aucune commande en échec

    @recadrages-RG-0005-CA-02
    Scénario: Une commande arrêtée depuis la liste des tâches n'est ni une erreur ni une commande en échec
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « vérifie que tout passe » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « mvnw verify »
      Et l'utilisateur arrête cette commande depuis la liste des tâches de l'application
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste une interruption de la session "S1" pendant la commande « mvnw verify »
      Et le relevé ne liste aucune erreur d'outil
      Et le relevé ne liste aucune commande en échec

  @recadrages-RG-0006
  Règle: Un prompt proche redonné dans plusieurs sessions est une instruction répétée

    @recadrages-RG-0006-CA-01
    Scénario: Deux prompts proches dans deux sessions forment une instruction répétée
      Étant donné les prompts humains suivants, dans des sessions lancées depuis "D:\dev\claude\dev-journal" :
        | session | date                           | prompt                                                       |
        | S1      | mardi 8 décembre 2026 à 10:00  | lance les tests avant de commiter et montre le résultat      |
        | S2      | jeudi 10 décembre 2026 à 10:00 | avant de commiter, lance les tests et montre-moi le résultat |
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste une instruction répétée sur 2 sessions, avec les prompts :
        | session | prompt                                                       |
        | S1      | lance les tests avant de commiter et montre le résultat      |
        | S2      | avant de commiter, lance les tests et montre-moi le résultat |

    @recadrages-RG-0006-CA-02
    Scénario: Un prompt redonné dans une seule session n'est pas une instruction répétée
      Étant donné les prompts humains suivants, dans des sessions lancées depuis "D:\dev\claude\dev-journal" :
        | session | date                          | prompt                                                  |
        | S1      | mardi 8 décembre 2026 à 10:00 | lance les tests avant de commiter et montre le résultat |
        | S1      | mardi 8 décembre 2026 à 14:00 | lance les tests avant de commiter et montre le résultat |
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé ne liste aucune instruction répétée

    @recadrages-RG-0006-CA-03
    Scénario: Un prompt trop court n'est pas comparé
      Étant donné les prompts humains suivants, dans des sessions lancées depuis "D:\dev\claude\dev-journal" :
        | session | date                             | prompt     |
        | S1      | mardi 8 décembre 2026 à 10:00    | oui, vas-y |
        | S2      | mercredi 9 décembre 2026 à 10:00 | oui, vas-y |
        | S3      | jeudi 10 décembre 2026 à 10:00   | oui, vas-y |
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé ne liste aucune instruction répétée

    @recadrages-RG-0006-CA-04
    Scénario: Les groupes se forment autour d'un même prompt, pas de proche en proche
      Étant donné les prompts humains suivants, dans des sessions lancées depuis "D:\dev\claude\dev-journal" :
        | session | date                             | prompt                                                     |
        | A       | mardi 8 décembre 2026 à 10:00    | lance les tests unitaires du domaine et montre le résultat |
        | B       | mercredi 9 décembre 2026 à 10:00 | lance les tests unitaires du domaine et montre le rapport  |
        | C       | jeudi 10 décembre 2026 à 10:00   | lance les tests unitaires du domaine et envoie le rapport  |
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste une instruction répétée sur 2 sessions, avec les prompts :
        | session | prompt                                                     |
        | A       | lance les tests unitaires du domaine et montre le résultat |
        | B       | lance les tests unitaires du domaine et montre le rapport  |
      Et le prompt de la session "C" ne fait partie d'aucune instruction répétée

  @recadrages-RG-0007
  Règle: Une entrée recopiée dans plusieurs sessions ne compte qu'une fois, dans sa session d'origine

    @recadrages-RG-0007-CA-01
    Scénario: Un recadrage recopié par une session reprise n'est relevé qu'une fois
      Étant donné une session "A" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "A" contient le prompt humain « ajoute un cache aux sessions » le mercredi 9 décembre 2026 à 10:00
      Et dans la session "A", Claude répond « Le cache est en place. »
      Et la session "A" contient le prompt humain « non, pas ça » le mercredi 9 décembre 2026 à 10:05
      Et une session "B" reprise depuis la session "A", dont elle recopie les entrées
      Et la session "B" contient le prompt humain « reprends le cadrage » le jeudi 10 décembre 2026 à 10:00
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste une seule fois le recadrage « non, pas ça », de la session "A"
      Et le relevé ne liste aucune instruction répétée

    @recadrages-RG-0007-CA-01
    Scénario: Un prompt recopié par une session reprise ne forme pas une instruction répétée
      Étant donné une session "A" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "A" contient le prompt humain « lance les tests avant de commiter et montre le résultat » le mercredi 9 décembre 2026 à 10:00
      Et dans la session "A", Claude répond « Les tests passent. »
      Et une session "B" reprise depuis la session "A", dont elle recopie les entrées
      Et la session "B" contient le prompt humain « reprends le cadrage » le jeudi 10 décembre 2026 à 10:00
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé ne liste aucune instruction répétée

  @recadrages-RG-0008
  Règle: Un commit d'annulation produit par git est un revert

    @recadrages-RG-0008-CA-01
    Scénario: Un revert d'un commit co-écrit par Claude
      Étant donné que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute un cache aux sessions » le mardi 1 décembre 2026 à 10:00
      Et le dépôt contient le commit « feat: cache des sessions », co-écrit par Claude, du mardi 1 décembre 2026 à 10:30
      Et le dépôt contient le revert de ce commit, « Revert "feat: cache des sessions" », du jeudi 10 décembre 2026 à 10:00
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste un revert du projet "dev-journal", qui annule le commit « feat: cache des sessions »
      Et ce revert est signalé comme annulant un travail co-écrit par Claude

    @recadrages-RG-0008-CA-02
    Scénario: Un commit de correction sans mention d'annulation n'est pas un revert
      Étant donné que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « retire le cache » le jeudi 10 décembre 2026 à 09:00
      Et le dépôt contient le commit « fix: retire le cache des sessions » du jeudi 10 décembre 2026 à 10:00
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé ne liste aucun revert

  @recadrages-RG-0009
  Règle: Les occurrences sont regroupées en motifs, triés par sessions touchées

    @recadrages-RG-0009-CA-01
    Scénario: Les refus d'un même hook forment un seul motif, sur plusieurs projets
      Étant donné les refus suivants par le hook « bloquer-git », chacun le jeudi 10 décembre 2026 à 10:00 :
        | session | lancée depuis             | commande            |
        | S1      | D:\dev\claude\dev-journal | git push --force    |
        | S2      | D:\dev\claude\dev-journal | git reset --hard    |
        | S3      | D:\dev\emploie            | git branch -D essai |
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste un seul motif de refus « hook bloquer-git »
      Et ce motif compte 3 occurrences et 3 sessions, sur « plusieurs projets » : "dev-journal" et "emploie"

    @recadrages-RG-0009-CA-02
    Scénario: Deux erreurs de même message sur deux fichiers forment un seul motif
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « renomme la méthode partout » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude modifie le fichier « src/A.java »
      Et l'outil répond l'erreur « le texte à remplacer est introuvable dans le fichier »
      Et dans la session "S1", Claude modifie le fichier « src/B.java »
      Et l'outil répond l'erreur « le texte à remplacer est introuvable dans le fichier »
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste un seul motif d'erreur d'outil « le texte à remplacer est introuvable dans le fichier », avec 2 occurrences

    @recadrages-RG-0009-CA-03
    Scénario: Un motif présent dans plus de sessions passe devant un motif plus fréquent
      Étant donné les erreurs d'outil de modification suivantes, dans des sessions lancées depuis "D:\dev\claude\dev-journal", le jeudi 10 décembre 2026 :
        | session | message                                              | fois |
        | S1      | le fichier n'a pas été lu avant d'être modifié       | 5    |
        | S2      | le texte à remplacer est introuvable dans le fichier | 1    |
        | S3      | le texte à remplacer est introuvable dans le fichier | 1    |
        | S4      | le texte à remplacer est introuvable dans le fichier | 1    |
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors parmi les erreurs d'outils, le motif « le texte à remplacer est introuvable dans le fichier » est listé avant le motif « le fichier n'a pas été lu avant d'être modifié »

  @recadrages-RG-0010
  Règle: Chaque occurrence donne de quoi la comprendre sans rouvrir la session

    @recadrages-RG-0010-CA-01
    Scénario: Un recadrage est relevé avec la réponse et les outils qui le précèdent
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal", intitulée « Renommage de Semaine »
      Et la session "S1" contient le prompt humain « renomme la classe Semaine » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude modifie le fichier « src/Semaine.java »
      Et dans la session "S1", Claude lance la commande « mvnw test »
      Et dans la session "S1", Claude répond « J'ai renommé la classe en SemaineForfait. »
      Et la session "S1" contient le prompt humain « non, garde le nom Semaine » le jeudi 10 décembre 2026 à 10:05
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste le recadrage « non, garde le nom Semaine » de la session "S1"
      Et ce recadrage cite la réponse « J'ai renommé la classe en SemaineForfait. »
      Et ce recadrage cite les outils appelés :
        | outil        | cible             |
        | modification | src/Semaine.java  |
        | commande     | mvnw test         |
      Et ce recadrage indique le projet "dev-journal", l'identifiant et le titre « Renommage de Semaine » de la session "S1", le jeudi 10 décembre 2026 à 10:05, le chemin du fichier de la session "S1" et le numéro de ligne du prompt

    @recadrages-RG-0010-CA-02
    Scénario: Un prompt trop long est tronqué, et la troncature signalée
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « relis la fiche » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude répond « J'ai relu la fiche. »
      Et la session "S1" contient un prompt humain de 2 500 caractères commençant par « non, » le jeudi 10 décembre 2026 à 10:05
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors l'extrait de ce recadrage contient les 1 000 premiers caractères du prompt
      Et il signale que le prompt est tronqué, sur 2 500 caractères

  @recadrages-RG-0011
  Règle: Le relevé est un fichier du sous-dossier « _recadrages », qui commence par un mode d'emploi

    @recadrages-RG-0011-CA-01
    Scénario: Le relevé est nommé d'après sa date de fin et son nombre de semaines
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute le relevé » le jeudi 10 décembre 2026 à 10:00
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le fichier "_recadrages/2026-12-13-4s.md" existe dans le dossier central
      Et son chemin est affiché à l'écran

    @recadrages-RG-0011-CA-02
    Scénario: Sans signal, chaque catégorie est présente avec la mention « aucun »
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute le relevé » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude répond « Le relevé est ajouté. »
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé présente les catégories suivantes, chacune avec la mention « aucun » :
        | catégorie                |
        | recadrages par le texte  |
        | interruptions            |
        | refus                    |
        | erreurs d'outils         |
        | commandes en échec       |
        | instructions répétées    |
        | reverts                  |

    @recadrages-RG-0011-CA-03
    Scénario: Le fichier commence par le mode d'emploi
      Étant donné les sessions suivantes, chacune avec un prompt humain le jeudi 10 décembre 2026 à 10:00 :
        | session | lancée depuis               |
        | S1      | D:\dev\claude\dev-journal   |
        | S2      | D:\dev\claude\dev-journal   |
        | S3      | D:\dev\claude\dev-journal   |
        | S4      | D:\dev\claude\dev-journal   |
        | S5      | D:\dev\claude\dev-journal   |
        | S6      | D:\dev\emploie              |
        | S7      | D:\dev\emploie              |
        | S8      | D:\dev\emploie              |
        | S9      | D:\dev\emploie              |
        | S10     | D:\dev\claude\loldle        |
        | S11     | D:\dev\claude\loldle        |
        | S12     | D:\dev\claude\loldle        |
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé commence par le mode d'emploi
      Et le mode d'emploi du relevé indique la période du dimanche 15 novembre 2026 à 11:00 au dimanche 13 décembre 2026 à 11:00
      Et le mode d'emploi du relevé indique 12 sessions et 3 projets analysés

    @recadrages-RG-0011-CA-04
    Scénario: Deux relevés de durées différentes ne s'écrasent pas
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute le relevé » le jeudi 10 décembre 2026 à 10:00
      Et que le fichier "_recadrages/2026-12-13-4s.md" existe déjà dans le dossier central
      Quand je lance le relevé des 8 semaines se terminant le 13 décembre 2026
      Alors le fichier "_recadrages/2026-12-13-8s.md" existe dans le dossier central
      Et le fichier "_recadrages/2026-12-13-4s.md" existe dans le dossier central

    @recadrages-RG-0011-CA-05
    Scénario: Les relevés plus anciens que la durée de conservation sont supprimés
      Étant donné que la durée de conservation est de 3 mois
      Et que nous sommes le mercredi 16 décembre 2026 à 15:00
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute le relevé » le jeudi 10 décembre 2026 à 10:00
      Et que le fichier "_recadrages/2026-08-30-4s.md" existe déjà dans le dossier central
      Et que le fichier "_recadrages/2026-11-29-4s.md" existe déjà dans le dossier central
      Quand je lance le relevé sans préciser de semaine
      Alors le fichier "_recadrages/2026-08-30-4s.md" n'existe pas dans le dossier central
      Et le fichier "_recadrages/2026-11-29-4s.md" existe dans le dossier central
      Et l'écran indique 1 relevé supprimé

    @recadrages-RG-0011-CA-06
    Scénario: La synthèse donne le tableau par catégorie et les 10 motifs qui touchent le plus de sessions
      Étant donné 12 sessions "S1" à "S12" lancées depuis "D:\dev\claude\dev-journal"
      Et les motifs suivants, le jeudi 10 décembre 2026, un motif touchant N sessions apparaissant une fois dans chacune des sessions "S1" à "SN" :
        | catégorie         | motif                                                | sessions |
        | erreur d'outil    | le texte à remplacer est introuvable dans le fichier | 12       |
        | commande en échec | mvnw                                                 | 11       |
        | refus             | hook bloquer-git                                     | 10       |
        | commande en échec | git                                                  | 9        |
        | erreur d'outil    | le fichier n'a pas été lu avant d'être modifié       | 8        |
        | commande en échec | npx                                                  | 7        |
        | refus             | hook proteger-features                               | 6        |
        | commande en échec | python                                               | 5        |
        | erreur d'outil    | le fichier est introuvable                           | 4        |
        | commande en échec | node                                                 | 3        |
        | commande en échec | gh                                                   | 2        |
        | refus             | hook bloquer-push                                    | 1        |
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors la synthèse du relevé donne le tableau suivant :
        | catégorie               | motifs | occurrences | sessions | projets |
        | recadrages par le texte | 0      | 0           | 0        | 0       |
        | interruptions           | 0      | 0           | 0        | 0       |
        | refus                   | 3      | 17          | 10       | 1       |
        | erreurs d'outils        | 3      | 24          | 12       | 1       |
        | commandes en échec      | 6      | 37          | 11       | 1       |
        | instructions répétées   | 0      | 0           | 0        | 0       |
        | reverts                 | 0      | 0           | 0        | 0       |
      Et la synthèse liste, dans cet ordre, les 10 motifs qui touchent le plus de sessions :
        | motif                                                | sessions |
        | le texte à remplacer est introuvable dans le fichier | 12       |
        | mvnw                                                 | 11       |
        | hook bloquer-git                                     | 10       |
        | git                                                  | 9        |
        | le fichier n'a pas été lu avant d'être modifié       | 8        |
        | npx                                                  | 7        |
        | hook proteger-features                               | 6        |
        | python                                               | 5        |
        | le fichier est introuvable                           | 4        |
        | node                                                 | 3        |

  @recadrages-RG-0012
  Règle: Le relevé tolère un format inattendu et le signale

    @recadrages-RG-0012-CA-01
    Scénario: Des lignes illisibles n'empêchent pas de relever un recadrage
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « nettoie le dossier docs » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude répond « J'ai supprimé les anciens fichiers. »
      Et la session "S1" contient le prompt humain « non, pas ça » le jeudi 10 décembre 2026 à 10:05
      Et la session "S1" contient 2 lignes illisibles
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste le recadrage « non, pas ça » de la session "S1"
      Et le mode d'emploi du relevé signale 2 lignes ignorées

    @recadrages-RG-0012-CA-02
    Scénario: Un refus par hook sans raison est relevé avec la raison « inconnue »
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « pousse la branche » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « git push »
      Et le hook « bloquer-git » refuse cette commande sans donner de raison
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste un refus par le hook « bloquer-git », sur la commande « git push », avec la raison « inconnue »

  @recadrages-RG-0013
  Règle: Le relevé n'est produit qu'à la demande

    @recadrages-RG-0013-CA-01
    Scénario: Sans précision, le relevé couvre les 4 semaines se terminant par la dernière semaine complète
      Étant donné que nous sommes le mercredi 16 décembre 2026 à 15:00
      Et qu'aucun relevé n'existe dans le dossier central
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute le relevé » le jeudi 10 décembre 2026 à 10:00
      Quand je lance le relevé sans préciser de semaine
      Alors le fichier "_recadrages/2026-12-13-4s.md" existe dans le dossier central
      Et le relevé couvre du dimanche 15 novembre 2026 à 11:00 au dimanche 13 décembre 2026 à 11:00

    @recadrages-RG-0013-CA-02
    Scénario: Le lancement programmé ne produit pas de relevé
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 10 décembre 2026 à 10:00
      Quand le lancement programmé s'exécute le dimanche 13 décembre 2026 à 11:01
      Alors le fichier "dev-journal/2026-12-13.md" existe dans le dossier central
      Et aucun relevé n'existe dans le dossier central

  @recadrages-RG-0014
  Règle: Une commande qui se termine avec un code de sortie non nul est une commande en échec

    @recadrages-RG-0014-CA-01
    Scénario: Des tests rouges sont des commandes en échec, pas des erreurs d'outils
      Étant donné les commandes en échec suivantes, dans des sessions lancées depuis "D:\dev\claude\dev-journal", le jeudi 10 décembre 2026 :
        | session | commande   | code de sortie |
        | S1      | mvnw test  | 1              |
        | S2      | mvnw test  | 1              |
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste un motif de commande en échec « mvnw », avec 2 occurrences et 2 sessions
      Et le relevé ne liste aucune erreur d'outil

    @recadrages-RG-0014-CA-02
    Scénario: Un changement de répertoire devant la commande est sauté
      Étant donné les commandes en échec suivantes, dans des sessions lancées depuis "D:\dev\claude\dev-journal", le jeudi 10 décembre 2026 :
        | session | commande                | code de sortie |
        | S1      | cd src && git status    | 128            |
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste un motif de commande en échec « git », avec 1 occurrence et 1 session

    @recadrages-RG-0014-CA-03
    Scénario: Le programme est ramené au nom du fichier, sans chemin ni extension
      Étant donné les commandes en échec suivantes, dans des sessions lancées depuis "D:\dev\claude\dev-journal", le jeudi 10 décembre 2026 :
        | session | commande          | code de sortie |
        | S1      | .\mvnw.cmd test   | 1              |
        | S2      | ./mvnw verify     | 1              |
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors le relevé liste un seul motif de commande en échec « mvnw », avec 2 occurrences et 2 sessions

    @recadrages-RG-0014-CA-04
    Scénario: Les affectations PowerShell sont sautées ou mènent à la commande affectée
      Étant donné les commandes en échec suivantes, dans des sessions lancées depuis "D:\dev\claude\dev-journal", le jeudi 10 décembre 2026 :
        | session | commande                                              | code de sortie |
        | S1      | $env:PYTHONIOENCODING="utf-8"; python verifier.py     | 1              |
        | S2      | $p = Start-Process notepad -PassThru                  | 1              |
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors la commande en échec de la session "S1" est rattachée au programme « python »
      Et la commande en échec de la session "S2" est rattachée au programme « Start-Process »

  @recadrages-RG-0015
  Règle: Ce qui ressemble à un secret est masqué dans les extraits

    @recadrages-RG-0015-CA-01
    Scénario: Un jeton de forme connue est masqué dans un recadrage
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « branche l'API de paiement » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude répond « C'est branché avec la clé de démonstration. »
      Et la session "S1" contient le prompt humain « non, utilise la clé sk-test-0000aaaa1111bbbb à la place » le jeudi 10 décembre 2026 à 10:05
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors l'extrait de ce recadrage montre « non, utilise la clé [secret masqué] à la place »

    @recadrages-RG-0015-CA-02
    Scénario: Un mot de passe dans la sortie d'une commande est masqué et compté
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « connecte-toi à la base de test » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « psql -f init.sql », qui se termine avec le code de sortie 2 et la sortie « échec de connexion avec password=azerty123 »
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors l'extrait de cette commande en échec montre « échec de connexion avec password=[secret masqué] »
      Et le mode d'emploi du relevé indique 1 masquage

    @recadrages-RG-0015-CA-03
    Scénario: Une valeur de secret entre guillemets est masquée en entier
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « connecte-toi à la base de test » le jeudi 10 décembre 2026 à 10:00
      Et dans la session "S1", Claude répond « Connecté avec le mot de passe par défaut. »
      Et la session "S1" contient le prompt humain « non, prends password="ma phrase secrète" à la place » le jeudi 10 décembre 2026 à 10:05
      Quand je lance le relevé des 4 semaines se terminant le 13 décembre 2026
      Alors l'extrait de ce recadrage montre « non, prends password=[secret masqué] à la place »
