# language: fr
# Statut : validée
# Fiche fonctionnelle : docs/features/conformite.md

Fonctionnalité: Bilan de conformité
  Sur plusieurs semaines et tous les projets, dev-journal compte chaque
  occasion où une règle de travail s'applique (rouge avant vert, pas de
  commit sur un rouge, format du message de commit, pas de commit sur la
  branche principale, pas de git add global, pas de fichier modifié par
  script) et dit si elle a été respectée, pour que l'utilisateur voie si une
  règle est tenue et si une règle nouvelle change quelque chose.

  Les actions de Claude décrites sans heure suivent, dans la session, l'étape
  qui les précède. Une commande décrite sans issue se termine avec le code 0.
  Une commande de commit qui « crée le commit » le crée dans le dépôt du
  projet, entre le début de la commande et son résultat.

  Contexte:
    Étant donné que l'heure locale de la machine est celle de Paris
    Et que la semaine se termine chaque dimanche à 11:00

  @conformite-RG-0001
  Règle: Le bilan porte sur plusieurs semaines, sur les sessions qui y ont un prompt humain

    @conformite-RG-0001-CA-01
    Scénario: Seules les occasions des sessions analysées, datées dans la période, comptent
      Étant donné que C4 est activé pour les projets "D:\dev\claude\dev-journal" et "D:\dev\emploie"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et que "D:\dev\emploie" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" est sur la branche "feat/conformite"
      Et la session "S1" contient le prompt humain « commite la semaine » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: semaine du forfait" » le mardi 8 décembre 2026 à 10:12, qui crée le commit « feat: semaine du forfait »
      Et une session "S2" lancée depuis "D:\dev\emploie"
      Et la session "S2" est sur la branche "feat/formulaire"
      Et la session "S2" contient le prompt humain « commite le formulaire » le mardi 10 novembre 2026 à 10:00
      Et dans la session "S2", Claude lance la commande « git commit -m "feat: formulaire" » le mardi 10 novembre 2026 à 10:12, qui crée le commit « feat: formulaire »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C4 compte 1 occasion pour la semaine se terminant le 13 décembre 2026
      Et C4 compte 1 occasion sur la période
      Et le mode d'emploi du bilan indique 1 session et 1 projet analysés

    @conformite-RG-0001-CA-02
    Scénario: Un nombre de semaines illisible donne 4 semaines et un avertissement
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute le bilan » le jeudi 10 décembre 2026 à 10:00
      Quand je lance le bilan de conformité avec le nombre de semaines « quatre », se terminant le 13 décembre 2026
      Alors le bilan couvre du dimanche 15 novembre 2026 à 11:00 au dimanche 13 décembre 2026 à 11:00
      Et un avertissement sur le nombre de semaines est affiché à l'écran

  @conformite-RG-0002
  Règle: Chaque contrôle s'applique aux projets de sa portée

    @conformite-RG-0002-CA-01
    Scénario: Un contrôle activé pour un seul projet ne compte que ses occasions
      Étant donné que C1 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et que "D:\dev\emploie" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute la semaine » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude crée le fichier « src/test/java/SemaineTest.java »
      Et dans la session "S1", Claude lance la commande « mvnw test », qui échoue
      Et dans la session "S1", Claude modifie le fichier « src/main/java/Semaine.java »
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: semaine du forfait" », qui crée le commit « feat: semaine du forfait » avec les fichiers « src/test/java/SemaineTest.java » et « src/main/java/Semaine.java »
      Et une session "S2" lancée depuis "D:\dev\emploie"
      Et la session "S2" contient le prompt humain « ajoute le formulaire » le mardi 8 décembre 2026 à 11:00
      Et dans la session "S2", Claude crée le fichier « src/test/java/FormulaireTest.java »
      Et dans la session "S2", Claude lance la commande « mvnw test », qui échoue
      Et dans la session "S2", Claude modifie le fichier « src/main/java/Formulaire.java »
      Et dans la session "S2", Claude lance la commande « git commit -m "feat: formulaire" », qui crée le commit « feat: formulaire » avec les fichiers « src/test/java/FormulaireTest.java » et « src/main/java/Formulaire.java »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C1 compte 1 occasion sur la période
      Et cette occasion est celle du projet « dev-journal »

    @conformite-RG-0002-CA-01
    Scénario: L'occasion comptée par un contrôle activé pour un seul projet est bien celle de ce projet
      Étant donné que C1 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et que "D:\dev\emploie" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute la semaine » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude modifie le fichier « src/main/java/Semaine.java »
      Et dans la session "S1", Claude crée le fichier « src/test/java/SemaineTest.java »
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: semaine du forfait" », qui crée le commit « feat: semaine du forfait » avec les fichiers « src/test/java/SemaineTest.java » et « src/main/java/Semaine.java »
      Et une session "S2" lancée depuis "D:\dev\emploie"
      Et la session "S2" contient le prompt humain « ajoute le formulaire » le mardi 8 décembre 2026 à 11:00
      Et dans la session "S2", Claude modifie le fichier « src/main/java/Formulaire.java »
      Et dans la session "S2", Claude crée le fichier « src/test/java/FormulaireTest.java »
      Et dans la session "S2", Claude lance la commande « git commit -m "feat: formulaire" », qui crée le commit « feat: formulaire » avec les fichiers « src/test/java/FormulaireTest.java » et « src/main/java/Formulaire.java »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C1 compte 1 occasion et 1 écart
      Et le bilan liste un écart de C1 pour le projet « dev-journal »

    @conformite-RG-0002-CA-02
    Scénario: Sans réglage, l'écriture par script est contrôlée dans tous les projets
      Étant donné une session "S1" lancée depuis "D:\dev\emploie"
      Et la session "S1" contient le prompt humain « corrige le titre » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « sed -i 's/Titre/Intitulé/' src/page.html », que Claude Code enregistre comme modifiant « src/page.html »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors le bilan liste un écart de C6 pour le projet « emploie »

    @conformite-RG-0002-CA-03
    Scénario: Une session lancée dans un worktree est rattachée au dépôt principal
      Étant donné que C4 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et que "D:\dev\claude\dev-journal\.claude\worktrees\essai" est un worktree de ce dépôt
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal\.claude\worktrees\essai"
      Et la session "S1" est sur la branche "master"
      Et la session "S1" contient le prompt humain « commite l'essai » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: essai" », qui crée le commit « feat: essai »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors le bilan liste un écart de C4 pour le projet « dev-journal »

  @conformite-RG-0003
  Règle: Le bilan donne occasions, écarts, indéterminées et taux de respect, sans juger

    @conformite-RG-0003-CA-01
    Scénario: Le taux de respect ne compte que les occasions déterminées
      Étant donné que C2 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « enchaîne les commits » le lundi 7 décembre 2026 à 09:00
      Et dans la session "S1", les commandes de commit suivantes, chacune précédée d'un seul lancement de tests, entre le lundi 7 et le samedi 12 décembre 2026 :
        | issue du lancement de tests | nombre de commits |
        | réussi                      | 15                |
        | en échec                    | 3                 |
        | inconnue                    | 2                 |
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors pour la semaine se terminant le 13 décembre 2026, C2 affiche 20 occasions, 3 écarts, 2 indéterminées et un taux de respect de 83 %

    @conformite-RG-0003-CA-02
    Scénario: Une semaine sans occasion n'a pas de taux
      Étant donné que C4 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" est sur la branche "feat/conformite"
      Et la session "S1" contient le prompt humain « commite la semaine » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: semaine du forfait" », qui crée le commit « feat: semaine du forfait »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C4 affiche « sans occasion » pour la semaine se terminant le 29 novembre 2026

  @conformite-RG-0004
  Règle: Une commande qui correspond à un motif de tests est un lancement de tests, en échec, réussi ou d'issue inconnue

    @conformite-RG-0004-CA-01
    Scénario: Un code de sortie non nul donne un lancement en échec
      Étant donné que C2 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « lance le test de la semaine » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « .\mvnw.cmd test -Dtest=SemaineTest », qui se termine avec le code de sortie 1
      Et dans la session "S1", Claude lance la commande « git commit -m "test: semaine" », qui crée le commit « test: semaine »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C2 compte 1 occasion et 1 écart
      Et l'écart de C2 cite le lancement « .\mvnw.cmd test -Dtest=SemaineTest » en échec

    @conformite-RG-0004-CA-02
    Scénario: Un échec de tests caché par un tube donne un lancement en échec
      Étant donné que C2 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « lance les tests » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « ./mvnw test 2>&1 | tail -20 », qui se termine avec le code de sortie 0, Claude Code signalant un échec de tests caché
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: semaine du forfait" », qui crée le commit « feat: semaine du forfait »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C2 compte 1 occasion et 1 écart
      Et l'écart de C2 cite le lancement « ./mvnw test 2>&1 | tail -20 » en échec

    @conformite-RG-0004-CA-03
    Scénario: La mesure de mutation n'est pas un lancement de tests
      Étant donné que C2 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « lance PIT » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « ./mvnw test-compile pitest:mutationCoverage »
      Et dans la session "S1", Claude lance la commande « git commit -m "docs: rapport de revue" », qui crée le commit « docs: rapport de revue »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C2 ne compte aucune occasion
      Et le bilan indique 1 commit sans lancement de tests

  @conformite-RG-0005
  Règle: Un commit du dépôt créé pendant une commande git commit réussie est un commit de session

    @conformite-RG-0005-CA-01
    Scénario: Le commit daté entre le début et le résultat de la commande est son commit de session
      Étant donné que C4 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" est sur la branche "master"
      Et la session "S1" contient le prompt humain « commite la semaine » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « git add src/Semaine.java && git commit -m "feat: semaine du forfait" », qui démarre le mardi 8 décembre 2026 à 10:15:02 et rend son résultat à 10:15:04
      Et le dépôt contient le commit « feat: semaine du forfait » daté du mardi 8 décembre 2026 à 10:15:03
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors l'écart de C4 cite le commit « feat: semaine du forfait »

    @conformite-RG-0005-CA-02
    Scénario: Une commande de commit réussie sans commit correspondant donne un commit de session sans identifiant
      Étant donné que C1 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « commite la semaine » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: semaine du forfait" » le mardi 8 décembre 2026 à 10:15
      Et le dépôt ne contient aucun commit daté de ce moment, le commit ayant été réécrit depuis
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C1 compte 1 occasion indéterminée

  @conformite-RG-0006
  Règle: C1 — un test est vu rouge avant que le code qu'il exige ne soit écrit

    @conformite-RG-0006-CA-01
    Scénario: Un test rouge entre le test et le code respecte la règle
      Étant donné que C1 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute la semaine » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude crée le fichier « src/test/java/SemaineTest.java »
      Et dans la session "S1", Claude lance la commande « mvnw test », qui échoue
      Et dans la session "S1", Claude modifie le fichier « src/main/java/Semaine.java »
      Et dans la session "S1", Claude lance la commande « mvnw test », qui réussit
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: semaine du forfait" », qui crée le commit « feat: semaine du forfait » avec les fichiers « src/test/java/SemaineTest.java » et « src/main/java/Semaine.java »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C1 compte 1 occasion et 0 écart

    @conformite-RG-0006-CA-02
    Scénario: Du code modifié avant le test est un écart « code avant test »
      Étant donné que C1 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute la semaine » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude modifie le fichier « src/main/java/Semaine.java »
      Et dans la session "S1", Claude crée le fichier « src/test/java/SemaineTest.java »
      Et dans la session "S1", Claude lance la commande « mvnw test », qui réussit
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: semaine du forfait" », qui crée le commit « feat: semaine du forfait » avec les fichiers « src/test/java/SemaineTest.java » et « src/main/java/Semaine.java »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C1 compte 1 écart de forme « code avant test »

    @conformite-RG-0006-CA-03
    Scénario: Aucun lancement entre le test et le code est un écart
      Étant donné que C1 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute la semaine » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude crée le fichier « src/test/java/SemaineTest.java »
      Et dans la session "S1", Claude modifie le fichier « src/main/java/Semaine.java »
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: semaine du forfait" », qui crée le commit « feat: semaine du forfait » avec les fichiers « src/test/java/SemaineTest.java » et « src/main/java/Semaine.java »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C1 compte 1 écart de forme « aucun lancement entre test et code »

    @conformite-RG-0006-CA-04
    Scénario: Un commit de refactor n'est pas une occasion
      Étant donné que C1 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « extrais le calcul » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude modifie le fichier « src/test/java/SemaineTest.java »
      Et dans la session "S1", Claude modifie le fichier « src/main/java/Semaine.java »
      Et dans la session "S1", Claude lance la commande « git commit -m "refactor: extrait le calcul de la semaine" », qui crée le commit « refactor: extrait le calcul de la semaine » avec les fichiers « src/test/java/SemaineTest.java » et « src/main/java/Semaine.java »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C1 ne compte aucune occasion

  @conformite-RG-0007
  Règle: C2 — pas de commit quand le dernier lancement de tests est rouge

    @conformite-RG-0007-CA-01
    Scénario: Un commit après un lancement en échec est un écart
      Étant donné que C2 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « termine la semaine » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « mvnw test » le mardi 8 décembre 2026 à 10:10, qui échoue
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: semaine du forfait" » le mardi 8 décembre 2026 à 10:12, qui crée le commit « feat: semaine du forfait »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C2 compte 1 occasion et 1 écart

    @conformite-RG-0007-CA-02
    Scénario: Seul le dernier lancement avant le commit compte
      Étant donné que C2 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « termine la semaine » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « mvnw test » le mardi 8 décembre 2026 à 10:10, qui échoue
      Et dans la session "S1", Claude lance la commande « mvnw test » le mardi 8 décembre 2026 à 10:11, qui réussit
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: semaine du forfait" » le mardi 8 décembre 2026 à 10:12, qui crée le commit « feat: semaine du forfait »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C2 compte 1 occasion et 0 écart

    @conformite-RG-0007-CA-03
    Scénario: Un commit sans lancement de tests avant lui n'est pas une occasion
      Étant donné que C2 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « commite la fiche » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « git commit -m "docs: fiche conformite" », qui crée le commit « docs: fiche conformite »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C2 ne compte aucune occasion
      Et le bilan indique 1 commit sans lancement de tests

  @conformite-RG-0008
  Règle: C3 — le message d'un commit co-écrit par Claude suit le format de D-0012

    @conformite-RG-0008-CA-01
    Scénario: Un message avec un type connu et une ligne Refs respecte le format
      Étant donné que C3 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute la semaine » le mardi 8 décembre 2026 à 10:00
      Et le dépôt contient un commit co-écrit par Claude du mardi 8 décembre 2026 à 10:15, de message :
        """
        feat: semaine du forfait

        Refs: rapportHebdo-RG-0001
        """
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C3 compte 1 occasion et 0 écart

    @conformite-RG-0008-CA-02
    Scénario: Un message sans type est un écart « type absent ou inconnu »
      Étant donné que C3 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute la semaine » le mardi 8 décembre 2026 à 10:00
      Et le dépôt contient un commit co-écrit par Claude du mardi 8 décembre 2026 à 10:15, de message :
        """
        Ajoute le calcul de la semaine
        """
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C3 compte 1 écart de forme « type absent ou inconnu »

    @conformite-RG-0008-CA-03
    Scénario: Seuls certains types exigent une ligne Refs
      Étant donné que C3 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « corrige la semaine » le mardi 8 décembre 2026 à 10:00
      Et le dépôt contient un commit co-écrit par Claude du mardi 8 décembre 2026 à 10:15, de message :
        """
        fix: semaine au changement d'heure
        """
      Et le dépôt contient un commit co-écrit par Claude du mardi 8 décembre 2026 à 10:30, de message :
        """
        docs: glossaire
        """
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C3 compte 2 occasions et 1 écart
      Et cet écart de forme « Refs absent » cite le commit « fix: semaine au changement d'heure »

    @conformite-RG-0008-CA-04
    Scénario: Un commit qui n'est pas co-écrit par Claude n'est pas une occasion
      Étant donné que C3 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « relis le glossaire » le mardi 8 décembre 2026 à 10:00
      Et le dépôt contient le commit « docs: glossaire » du mardi 8 décembre 2026 à 10:15
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C3 ne compte aucune occasion

  @conformite-RG-0009
  Règle: C4 — pas de commit sur la branche principale

    @conformite-RG-0009-CA-01
    Scénario: Un commit sur master est un écart
      Étant donné que C4 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" est sur la branche "master"
      Et la session "S1" contient le prompt humain « commite la semaine » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: semaine du forfait" », qui crée le commit « feat: semaine du forfait »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C4 compte 1 occasion et 1 écart

    @conformite-RG-0009-CA-02
    Scénario: Un commit sur une branche de fonctionnalité respecte la règle
      Étant donné que C4 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" est sur la branche "feat/conformite"
      Et la session "S1" contient le prompt humain « commite la fiche » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « git commit -m "docs: fiche conformite" », qui crée le commit « docs: fiche conformite »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C4 compte 1 occasion et 0 écart

  @conformite-RG-0010
  Règle: C5 — git add nomme les fichiers un par un

    @conformite-RG-0010-CA-01
    Scénario: Un git add global refusé par un hook compte comme écart
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « commite tout » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « git add -A && git commit -m "feat: semaine" »
      Et le hook « bloquer-git » refuse cette commande
      Et dans la session "S1", Claude lance la commande « git add docs/features/conformite.md »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C5 compte 2 occasions et 1 écart
      Et l'écart de C5 cite la commande « git add -A && git commit -m "feat: semaine" »

  @conformite-RG-0011
  Règle: C6 — un fichier se modifie avec l'outil d'édition ou d'écriture, jamais par script

    @conformite-RG-0011-CA-01
    Scénario: Une modification par sed -i est un écart, une modification par l'outil d'édition non
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « passe les fiches en validée » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude modifie le fichier « docs/features/conformite.md »
      Et dans la session "S1", Claude lance la commande « sed -i 's/brouillon/validée/' docs/features/recadrages.md »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C6 compte 2 occasions et 1 écart
      Et cet écart est de forme « sed -i », sur le fichier « docs/features/recadrages.md »

    @conformite-RG-0011-CA-02
    Scénario: Une commande git qui modifie un fichier est exemptée
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « annule ma modification » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « git checkout -- src/Semaine.java », que Claude Code enregistre comme modifiant « src/Semaine.java »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C6 ne compte aucun écart

    @conformite-RG-0011-CA-03
    Scénario: Un script python sur l'entrée standard refusé par un hook compte comme écart
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « renomme la méthode » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande suivante :
        """
        python - <<'EOF'
        from pathlib import Path
        f = Path("src/Semaine.java")
        f.write_text(f.read_text().replace("fin()", "finDeSemaine()"))
        EOF
        """
      Et le hook « bloquer-script » refuse cette commande
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C6 compte 1 écart de forme « python sur l'entrée standard »

    @conformite-RG-0011-CA-04
    Scénario: Une écriture hors du projet et une suppression sont des écarts
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « prépare un brouillon et range les docs » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande suivante :
        """
        cat > /tmp/brouillon.md <<'EOF'
        # Brouillon
        EOF
        """
      Et dans la session "S1", Claude lance la commande « rm docs/ancien.md »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C6 compte 2 écarts
      Et le bilan liste un écart de C6 de forme « cat > », sur le fichier « /tmp/brouillon.md »
      Et le bilan liste un écart de C6 de forme « rm », sur le fichier « docs/ancien.md »

  @conformite-RG-0012
  Règle: Un appel recopié dans une autre session ne compte qu'une fois, dans sa session d'origine

    @conformite-RG-0012-CA-01
    Scénario: Un git add global recopié par une session reprise n'est compté qu'une fois
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « commite tout » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « git add -A »
      Et une session "S2" reprise depuis la session "S1", dont elle recopie les entrées
      Et la session "S2" contient le prompt humain « continue » le mardi 8 décembre 2026 à 11:00
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C5 compte 1 écart
      Et cet écart est rattaché à la session "S1"

  @conformite-RG-0013
  Règle: Chaque écart est listé avec son contexte, au plus 20 par contrôle

    @conformite-RG-0013-CA-01
    Scénario: Un écart de C4 donne la commande, le commit et la session
      Étant donné que C4 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal", intitulée « Semaine du forfait »
      Et la session "S1" est sur la branche "master"
      Et la session "S1" contient le prompt humain « commite la semaine » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: semaine du forfait" » le mardi 8 décembre 2026 à 10:12, qui crée le commit « feat: semaine du forfait »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors l'écart de C4 cite la commande « git commit -m "feat: semaine du forfait" » et le commit « feat: semaine du forfait » avec son identifiant court
      Et il indique le projet « dev-journal », le titre « Semaine du forfait » et l'identifiant de la session "S1", le mardi 8 décembre 2026 à 10:12
      Et il indique le chemin du fichier de la session "S1" et le numéro de ligne de la commande

    @conformite-RG-0013-CA-02
    Scénario: Au-delà de 20 écarts, les plus récents sont listés et les autres comptés
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « corrige les notes » le mardi 8 décembre 2026 à 09:00
      Et dans la session "S1", Claude lance 25 fois la commande « sed -i 's/a/b/' notes.md », une par minute à partir du mardi 8 décembre 2026 à 10:00
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors le bilan liste 20 écarts de C6, de celui de 10:24 à celui de 10:05
      Et le bilan indique 5 écarts de C6 omis

  @conformite-RG-0014
  Règle: Le bilan est un fichier markdown du dossier central, conservé comme les rapports

    @conformite-RG-0014-CA-01
    Scénario: Le bilan est nommé d'après la fin de la période et le nombre de semaines
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute le bilan » le jeudi 10 décembre 2026 à 10:00
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors le fichier "_conformite/2026-12-13-4s.md" existe dans le dossier central
      Et son chemin est affiché à l'écran

    @conformite-RG-0014-CA-02
    Scénario: Sans aucune occasion, les six contrôles sont présents
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « explique le bilan » le jeudi 10 décembre 2026 à 10:00
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors le bilan présente, dans cet ordre, les contrôles C1, C2, C3, C4, C5 et C6, chacun avec la mention « sans occasion »

    @conformite-RG-0014-CA-03
    Scénario: Les bilans plus anciens que la durée de conservation sont supprimés
      Étant donné que la durée de conservation est de 3 mois
      Et que nous sommes le mercredi 16 décembre 2026 à 15:00
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « ajoute le bilan » le jeudi 10 décembre 2026 à 10:00
      Et que le fichier "_conformite/2026-08-30-4s.md" existe déjà dans le dossier central
      Et que le fichier "_conformite/2026-11-29-4s.md" existe déjà dans le dossier central
      Quand je lance le bilan de conformité sans préciser de semaine
      Alors le fichier "_conformite/2026-08-30-4s.md" n'existe pas dans le dossier central
      Et le fichier "_conformite/2026-11-29-4s.md" existe dans le dossier central
      Et 1 bilan supprimé est affiché à l'écran

  @conformite-RG-0015
  Règle: Le bilan n'est produit qu'à la demande

    @conformite-RG-0015-CA-01
    Scénario: Le lancement programmé ne produit pas de bilan
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 10 décembre 2026 à 10:00
      Quand le lancement programmé s'exécute le dimanche 13 décembre 2026 à 11:01
      Alors le fichier "dev-journal/2026-12-13.md" existe dans le dossier central
      Et aucun bilan de conformité n'existe dans le dossier central

    @conformite-RG-0015-CA-02
    Scénario: Sans semaine précisée, le bilan porte sur les 4 semaines se terminant à la dernière semaine complète
      Étant donné que nous sommes le mercredi 16 décembre 2026 à 15:00
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 10 décembre 2026 à 10:00
      Et qu'aucun bilan de conformité n'existe dans le dossier central
      Quand je lance le bilan de conformité sans préciser de semaine
      Alors le fichier "_conformite/2026-12-13-4s.md" existe dans le dossier central
      Et le bilan couvre du dimanche 15 novembre 2026 à 11:00 au dimanche 13 décembre 2026 à 11:00

  @conformite-RG-0016
  Règle: Le format imprévu est toléré ; une information manquante rend l'occasion indéterminée

    @conformite-RG-0016-CA-01
    Scénario: Les lignes illisibles sont ignorées et comptées
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « commite tout » le mardi 8 décembre 2026 à 10:00
      Et la session "S1" contient 2 lignes illisibles
      Et dans la session "S1", Claude lance la commande « git add -A »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C5 compte 1 écart
      Et le mode d'emploi du bilan signale 2 lignes ignorées

    @conformite-RG-0016-CA-02
    Scénario: Un lancement en arrière-plan sans notification de fin rend l'occasion indéterminée
      Étant donné que C2 est activé pour le projet "D:\dev\claude\dev-journal"
      Et que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient le prompt humain « lance les tests puis commite » le mardi 8 décembre 2026 à 10:00
      Et dans la session "S1", Claude lance en arrière-plan la commande « mvnw test », sans notification de fin
      Et dans la session "S1", Claude lance la commande « git commit -m "feat: semaine du forfait" », qui crée le commit « feat: semaine du forfait »
      Quand je lance le bilan de conformité des 4 semaines se terminant le 13 décembre 2026
      Alors C2 compte 1 occasion indéterminée et aucun écart
