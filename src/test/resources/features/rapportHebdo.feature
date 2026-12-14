# language: fr
# Statut : validée
# Fiche fonctionnelle : docs/features/rapportHebdo.md

Fonctionnalité: Rapport hebdomadaire
  Chaque semaine, dev-journal résume le travail fait avec Claude Code sur un
  projet : les sessions de la semaine, leur consommation de tokens, leur coût
  indicatif et les commits livrés.

  Contexte:
    Étant donné que l'heure locale de la machine est celle de Paris
    Et que la semaine se termine chaque dimanche à 11:00

  @rapportHebdo-RG-0001
  Règle: Une semaine va du dimanche 11:00 au dimanche suivant 11:00

    @rapportHebdo-RG-0001-CA-01
    Scénario: Sans semaine précisée, le rapport couvre la dernière semaine complète
      Étant donné que nous sommes le mercredi 9 décembre 2026 à 15:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" sans préciser de semaine
      Alors le rapport couvre du dimanche 29 novembre 2026 à 11:00 au dimanche 6 décembre 2026 à 11:00

    @rapportHebdo-RG-0001-CA-02
    Scénario: Le rapport couvre la semaine demandée
      Étant donné que nous sommes le mercredi 16 décembre 2026 à 15:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 13 décembre 2026
      Alors le rapport couvre du dimanche 6 décembre 2026 à 11:00 au dimanche 13 décembre 2026 à 11:00

    @rapportHebdo-RG-0001-CA-03
    Scénario: Un prompt à 11:00 pile compte dans la semaine qui commence
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le dimanche 6 décembre 2026 à 11:00:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Et je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 13 décembre 2026
      Alors le rapport de la semaine se terminant le 6 décembre 2026 ne liste pas la session "S1"
      Et le rapport de la semaine se terminant le 13 décembre 2026 liste la session "S1" avec 1 prompt humain

  @rapportHebdo-RG-0002
  Règle: Le projet d'une session est son répertoire de lancement, ramené à la racine git

    @rapportHebdo-RG-0002-CA-01
    Scénario: Une session qui se déplace dans un sous-répertoire reste dans son projet
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" travaille ensuite dans "D:\dev\claude\dev-journal\src"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le rapport liste la session "S1"

    @rapportHebdo-RG-0002-CA-02
    Scénario: Une session lancée depuis un dossier parent n'appartient pas au sous-projet
      Étant donné que "D:\dev\claude" n'est dans aucun dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude"
      Et la session "S1" travaille ensuite dans "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\dev\claude" pour la semaine se terminant le 6 décembre 2026
      Et je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le rapport du projet "D:\dev\claude" liste la session "S1"
      Et le rapport du projet "D:\dev\claude\dev-journal" ne liste pas la session "S1"

    @rapportHebdo-RG-0002-CA-03
    Scénario: Une session lancée depuis un sous-dossier d'un dépôt appartient à la racine du dépôt
      Étant donné que "D:\dev\claude\satisfactory-copilot" est la racine d'un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\satisfactory-copilot\copilot-web"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\dev\claude\satisfactory-copilot" pour la semaine se terminant le 6 décembre 2026
      Alors le rapport liste la session "S1"

    @rapportHebdo-RG-0002-CA-04
    Scénario: Une session lancée dans un worktree appartient au dépôt principal
      Étant donné que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et que "D:\dev\claude\dev-journal\.claude\worktrees\essai" est un worktree de ce dépôt
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal\.claude\worktrees\essai"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le rapport liste la session "S1"

  @rapportHebdo-RG-0003
  Règle: Une session fait partie de la semaine si elle y a au moins un prompt humain

    @rapportHebdo-RG-0003-CA-01
    Scénario: Une session sans prompt humain dans la semaine n'apparaît pas
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient 12 résultats d'outils le jeudi 3 décembre 2026 entre 10:00 et 11:00
      Mais la session "S1" ne contient aucun prompt humain
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le rapport ne liste pas la session "S1"

    @rapportHebdo-RG-0003-CA-02
    Scénario: Un transcript de sous-agent n'est pas une session
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Et la session "S1" a un sous-agent "A1" actif le jeudi 3 décembre 2026 à 10:05
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le rapport liste 1 session
      Et le rapport ne liste pas "A1" comme une session

    @rapportHebdo-RG-0003-CA-03
    Scénario: Une session à cheval apparaît dans chaque semaine avec ses chiffres de la semaine
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient les prompts humains suivants :
        | quand                              | nombre |
        | dimanche 6 décembre 2026 à 10:00   | 2      |
        | dimanche 6 décembre 2026 à 14:00   | 3      |
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Et je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 13 décembre 2026
      Alors le rapport de la semaine se terminant le 6 décembre 2026 liste la session "S1" avec 2 prompts humains, signalée « à cheval »
      Et le rapport de la semaine se terminant le 13 décembre 2026 liste la session "S1" avec 3 prompts humains, signalée « à cheval »

  @rapportHebdo-RG-0004
  Règle: Seuls les messages tapés par l'utilisateur sont des prompts humains

    @rapportHebdo-RG-0004-CA-01
    Scénario: Les résultats d'outils ne comptent pas comme des prompts
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient 3 prompts humains le jeudi 3 décembre 2026 entre 10:00 et 11:00
      Et la session "S1" contient 40 résultats d'outils le jeudi 3 décembre 2026 entre 10:00 et 11:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le rapport liste la session "S1" avec 3 prompts humains

  @rapportHebdo-RG-0005
  Règle: Chaque appel au modèle est compté une seule fois, dans la semaine où il a eu lieu

    @rapportHebdo-RG-0005-CA-01
    Scénario: Un appel enregistré en plusieurs morceaux compte une seule fois
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Et la session "S1" contient un appel au modèle le jeudi 3 décembre 2026 à 10:01, enregistré en 3 morceaux annonçant chacun 500 tokens en sortie
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors la session "S1" compte 500 tokens en sortie

    @rapportHebdo-RG-0005-CA-02
    Scénario: Pour une session à cheval, seuls les tokens de la semaine comptent
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le dimanche 6 décembre 2026 à 10:00
      Et la session "S1" contient un appel au modèle le dimanche 6 décembre 2026 à 10:30 avec 10 000 tokens en sortie
      Et la session "S1" contient un prompt humain le dimanche 6 décembre 2026 à 14:00
      Et la session "S1" contient un appel au modèle le dimanche 6 décembre 2026 à 14:30 avec 4 000 tokens en sortie
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors la session "S1" compte 10 000 tokens en sortie

  @rapportHebdo-RG-0006
  Règle: Le coût affiché est le dernier coût cumulé, quand il est attribuable à la semaine

    @rapportHebdo-RG-0006-CA-01
    Scénario: Le dernier coût enregistré est retenu
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Et la session "S1" enregistre successivement les coûts 0,40 $, 1,10 $ puis 1,63 $
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le coût affiché pour la session "S1" est « 1,63 $ »

    @rapportHebdo-RG-0006-CA-02
    Scénario: Une session sans coût enregistré est exclue du total
      Étant donné les sessions suivantes lancées depuis "D:\dev\claude\dev-journal", chacune avec un prompt humain le jeudi 3 décembre 2026 à 10:00 :
        | session | coût enregistré |
        | S1      | 1,00 $          |
        | S2      | 2,00 $          |
        | S3      | 0,50 $          |
        | S4      | 0,50 $          |
        | S5      | aucun           |
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le coût affiché pour la session "S5" est « non disponible »
      Et le coût total de la semaine est « 4,00 $ », calculé sur 4 sessions sur 5

    @rapportHebdo-RG-0006-CA-03
    Scénario: Le coût d'une session à cheval n'est pas réparti
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le dimanche 6 décembre 2026 à 10:00
      Et la session "S1" contient un prompt humain le dimanche 6 décembre 2026 à 14:00
      Et la session "S1" enregistre successivement les coûts 2,10 $
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le coût affiché pour la session "S1" est « non répartissable »
      Et le coût total de la semaine est « non disponible », calculé sur 0 session sur 1

  @rapportHebdo-RG-0007
  Règle: Le titre affiché privilégie le titre donné par l'utilisateur

    @rapportHebdo-RG-0007-CA-01
    Scénario: Le titre donné par l'utilisateur l'emporte sur le titre généré
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Et la session "S1" reçoit le titre généré « Analyse des sessions »
      Et la session "S1" reçoit ensuite le titre donné par l'utilisateur « Format des sessions »
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors la session "S1" est affichée sous le titre « Format des sessions »

    @rapportHebdo-RG-0007-CA-02
    Scénario: Un titre sur plusieurs lignes est affiché sur une seule
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Et la session "S1" reçoit le titre donné par l'utilisateur :
        """
        Format
        des sessions
        """
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors la session "S1" est affichée sous le titre « Format des sessions »

  @rapportHebdo-RG-0008
  Règle: Les commits de la semaine viennent de tout l'historique du dépôt

    @rapportHebdo-RG-0008-CA-01
    Scénario: Un projet sans dépôt git produit quand même son rapport
      Étant donné que "D:\dev\claude\dev-journal" n'est pas un dépôt git
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors la section des commits indique « pas de dépôt git »
      Et le rapport liste la session "S1"

    @rapportHebdo-RG-0008-CA-02
    Scénario: Un commit présent sur plusieurs branches apparaît une seule fois
      Étant donné que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et le dépôt contient le commit « Ajoute le calcul de semaine » du jeudi 3 décembre 2026 à 10:00, présent sur les branches "main" et "feature/x"
      Et la branche active est "feature/y", qui ne contient pas ce commit
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors la section des commits liste « Ajoute le calcul de semaine » une seule fois

    @rapportHebdo-RG-0008-CA-03
    Scénario: Un commit de merge est listé et marqué comme tel
      Étant donné que "D:\dev\claude\dev-journal" est la racine d'un dépôt git
      Et le dépôt contient le commit de merge « Merge pull request #60 from tatasss/docs/ojalgo-presolve-corrige » du jeudi 3 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors la section des commits liste « Merge pull request #60 from tatasss/docs/ojalgo-presolve-corrige », marqué comme merge

  @rapportHebdo-RG-0009
  Règle: Le contenu inconnu ou illisible est ignoré sans faire échouer le rapport

    @rapportHebdo-RG-0009-CA-01
    Scénario: Une session au format partiellement inconnu est traitée normalement
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Et la session "S1" contient une entrée d'un type jamais vu
      Et la session "S1" contient 2 lignes illisibles
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le rapport liste la session "S1" avec 1 prompt humain
      Et le rapport signale 2 lignes ignorées

    @rapportHebdo-RG-0009-CA-02
    Scénario: Un fichier de session verrouillé n'empêche pas le rapport
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Et une session "S2" lancée depuis "D:\dev\claude\dev-journal"
      Et le fichier de la session "S2" est verrouillé par un autre programme
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le rapport liste la session "S1" avec 1 prompt humain
      Et le rapport signale 1 fichier de session illisible

  @rapportHebdo-RG-0010
  Règle: Chaque rapport est un fichier daté, rangé par projet dans le dossier central

    @rapportHebdo-RG-0010-CA-01
    Scénario: Le rapport est écrit au bon endroit et son chemin est affiché
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le fichier "dev-journal/2026-12-06.md" existe dans le dossier central
      Et l'écran affiche le chemin de ce fichier

    @rapportHebdo-RG-0010-CA-02
    Scénario: Relancer le rapport d'une semaine remplace le fichier
      Étant donné que le fichier "dev-journal/2026-12-06.md" existe déjà dans le dossier central avec le contenu « ancien rapport »
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le fichier "dev-journal/2026-12-06.md" ne contient plus « ancien rapport »
      Et il liste la session "S1"

    @rapportHebdo-RG-0010-CA-03
    Scénario: Deux projets de même nom ne partagent pas leur sous-dossier
      Étant donné que le projet "D:\a\api" a déjà ses rapports dans le sous-dossier "api"
      Et une session "S1" lancée depuis "D:\b\api"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\b\api" pour la semaine se terminant le 6 décembre 2026
      Alors le fichier "b-api/2026-12-06.md" existe dans le dossier central
      Et les rapports du projet "D:\a\api" sont toujours dans le sous-dossier "api"

    @rapportHebdo-RG-0010-CA-06
    Scénario: Un projet dont le nom commence par « _ » ne reçoit pas un nom réservé
      Étant donné une session "S1" lancée depuis "D:\dev\_outils"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\dev\_outils" pour la semaine se terminant le 6 décembre 2026
      Alors le fichier "dev-_outils/2026-12-06.md" existe dans le dossier central

  @rapportHebdo-RG-0011
  Règle: Les rapports plus anciens que la durée de conservation sont supprimés

    @rapportHebdo-RG-0011-CA-01
    Scénario: Un rapport trop ancien est supprimé
      Étant donné que la durée de conservation est de 3 mois
      Et que le fichier "dev-journal/2026-07-26.md" existe déjà dans le dossier central
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le fichier "dev-journal/2026-07-26.md" n'existe plus dans le dossier central
      Et l'écran affiche « 1 ancien rapport supprimé »

    @rapportHebdo-RG-0011-CA-02
    Scénario: Un rapport encore dans la durée de conservation est gardé
      Étant donné que la durée de conservation est de 3 mois
      Et que le fichier "dev-journal/2026-10-04.md" existe déjà dans le dossier central
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le fichier "dev-journal/2026-10-04.md" existe toujours dans le dossier central

    @rapportHebdo-RG-0011-CA-03
    Scénario: Un ancien rapport impossible à supprimer est laissé en place
      Étant donné que la durée de conservation est de 3 mois
      Et que le fichier "dev-journal/2026-07-26.md" existe déjà dans le dossier central
      Et que ce fichier est ouvert par un autre programme qui en interdit la suppression
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le fichier "dev-journal/2026-12-06.md" existe dans le dossier central
      Et l'écran affiche « 1 ancien rapport n'a pas pu être supprimé »
      Et le fichier "dev-journal/2026-07-26.md" existe toujours dans le dossier central

  @rapportHebdo-RG-0012
  Règle: Le lancement programmé produit et rattrape les rapports de tous les projets actifs

    @rapportHebdo-RG-0012-CA-01
    Scénario: Le lancement du dimanche produit un rapport par projet actif
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 10 décembre 2026 à 10:00
      Et une session "S2" lancée depuis "D:\dev\emploie"
      Et la session "S2" contient un prompt humain le vendredi 11 décembre 2026 à 10:00
      Et une session "S3" lancée depuis "D:\dev\claude\loldle"
      Et la session "S3" contient un prompt humain le mercredi 2 décembre 2026 à 10:00
      Quand le lancement programmé s'exécute le dimanche 13 décembre 2026 à 11:01
      Alors le fichier "dev-journal/2026-12-13.md" existe dans le dossier central
      Et le fichier "emploie/2026-12-13.md" existe dans le dossier central
      Et le fichier "loldle/2026-12-13.md" n'existe pas dans le dossier central

    @rapportHebdo-RG-0012-CA-02
    Scénario: Au redémarrage, les semaines manquées sont rattrapées
      Étant donné qu'aucun rapport du projet "D:\dev\claude\dev-journal" n'existe dans le dossier central
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 10 décembre 2026 à 10:00
      Et la session "S1" contient un prompt humain le jeudi 17 décembre 2026 à 10:00
      Quand le lancement programmé s'exécute le mardi 22 décembre 2026 à 09:00
      Alors le fichier "dev-journal/2026-12-13.md" existe dans le dossier central
      Et le fichier "dev-journal/2026-12-20.md" existe dans le dossier central

    @rapportHebdo-RG-0012-CA-03
    Scénario: Le lancement programmé ne reproduit pas un rapport existant
      Étant donné que le fichier "dev-journal/2026-12-13.md" existe déjà dans le dossier central avec le contenu « rapport déjà produit »
      Et une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 10 décembre 2026 à 10:00
      Quand le lancement programmé s'exécute le dimanche 13 décembre 2026 à 11:01
      Alors le fichier "dev-journal/2026-12-13.md" contient toujours « rapport déjà produit »

    @rapportHebdo-RG-0012-CA-04
    Scénario: Un rapport impossible à écrire n'empêche pas les suivants
      Étant donné une session "S1" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "S1" contient un prompt humain le jeudi 10 décembre 2026 à 10:00
      Et une session "S2" lancée depuis "D:\dev\emploie"
      Et la session "S2" contient un prompt humain le vendredi 11 décembre 2026 à 10:00
      Et le rapport du projet "D:\dev\claude\dev-journal" ne peut pas être écrit
      Quand le lancement programmé s'exécute le dimanche 13 décembre 2026 à 11:01
      Alors le fichier "emploie/2026-12-13.md" existe dans le dossier central
      Et le journal du dossier central signale l'échec du rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 13 décembre 2026

  @rapportHebdo-RG-0013
  Règle: Une entrée reprise d'une autre session ne compte que dans sa session d'origine

    @rapportHebdo-RG-0013-CA-01
    Scénario: Les prompts repris par une session dupliquée restent à la session d'origine
      Étant donné une session "A" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "A" contient 2 prompts humains le jeudi 3 décembre 2026 entre 10:00 et 11:00
      Et une session "B" dupliquée depuis la session "A", dont elle reprend les entrées
      Et la session "B" contient un prompt humain le jeudi 3 décembre 2026 à 14:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le rapport liste la session "A" avec 2 prompts humains
      Et le rapport liste la session "B" avec 1 prompt humain

    @rapportHebdo-RG-0013-CA-02
    Scénario: Un appel repris par une session dupliquée ne compte qu'une fois dans la semaine
      Étant donné une session "A" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "A" contient un prompt humain le jeudi 3 décembre 2026 à 10:00
      Et la session "A" contient un appel au modèle le jeudi 3 décembre 2026 à 10:01 avec 500 tokens en sortie
      Et une session "B" dupliquée depuis la session "A", dont elle reprend les entrées
      Et la session "B" contient un prompt humain le jeudi 3 décembre 2026 à 14:00
      Et la session "B" contient un appel au modèle le jeudi 3 décembre 2026 à 14:01 avec 40 tokens en sortie
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors la session "A" compte 500 tokens en sortie
      Et la session "B" compte 40 tokens en sortie
      Et le total de la semaine est de 540 tokens en sortie

    @rapportHebdo-RG-0013-CA-03
    Scénario: Une session vidée n'apparaît que dans la semaine de ses propres prompts
      Étant donné une session "A" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "A" contient 2 prompts humains le jeudi 3 décembre 2026 entre 10:00 et 11:00
      Et une session "B" vidée depuis la session "A", dont elle reprend les entrées
      Et la session "B" contient un prompt humain le jeudi 10 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Et je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 13 décembre 2026
      Alors le rapport de la semaine se terminant le 6 décembre 2026 ne liste pas la session "B"
      Et le rapport de la semaine se terminant le 13 décembre 2026 liste la session "B" avec 1 prompt humain

    @rapportHebdo-RG-0013-CA-03
    Scénario: Une session vidée n'est pas signalée « à cheval » à cause des prompts repris
      Étant donné une session "A" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "A" contient 2 prompts humains le jeudi 3 décembre 2026 entre 10:00 et 11:00
      Et une session "B" vidée depuis la session "A", dont elle reprend les entrées
      Et la session "B" contient un prompt humain le jeudi 10 décembre 2026 à 10:00
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 13 décembre 2026
      Alors le rapport de la semaine se terminant le 13 décembre 2026 ne signale pas la session "B" « à cheval »

    @rapportHebdo-RG-0013-CA-04
    Scénario: Si la session d'origine n'est plus disponible, les entrées reprises comptent dans la session dupliquée
      Étant donné une session "A" lancée depuis "D:\dev\claude\dev-journal"
      Et la session "A" contient 2 prompts humains le jeudi 3 décembre 2026 entre 10:00 et 11:00
      Et une session "B" dupliquée depuis la session "A", dont elle reprend les entrées
      Et la session "B" contient un prompt humain le jeudi 3 décembre 2026 à 14:00
      Mais la session "A" n'est plus disponible
      Quand je lance le rapport du projet "D:\dev\claude\dev-journal" pour la semaine se terminant le 6 décembre 2026
      Alors le rapport liste la session "B" avec 3 prompts humains
