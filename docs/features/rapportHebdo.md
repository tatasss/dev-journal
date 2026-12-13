# rapportHebdo — Rapport hebdomadaire v0

**Statut :** validée

## Objectif

Produire chaque semaine un rapport markdown qui résume le travail fait avec
Claude Code sur un projet donné : les sessions de la semaine, ce qu'elles ont
coûté en tokens, et les commits livrés. C'est la base factuelle sur laquelle
les versions suivantes détecteront les recadrages et proposeront des règles.
Tout est calculé de façon déterministe, sans appel à un modèle.

## Périmètre

- Lecture des sessions principales Claude Code d'un projet (format décrit dans
  `docs/session-format.md`).
- Lecture du `git log` du même projet.
- Un rapport markdown : liste des sessions, totaux, liste des commits.

## Hors périmètre

- Détection des recadrages, refus, interruptions et reverts (v1).
- Proposition de règles CLAUDE.md ou de skills.
- Transcripts des sous-agents.
- Recalcul du coût quand la session n'en fournit pas.
- Tout appel API, toute analyse par un modèle.
- Rapport multi-projets.
- Page (IHM) listant tous les rapports avec leurs liens : fonctionnalité
  séparée, à cadrer (nom provisoire `indexRapports`).

## Règles de gestion

### rapportHebdo-RG-0001 — Semaine couverte

**Statut :** vérifiée

Une semaine est alignée sur le reset hebdomadaire du forfait Claude : elle
commence le dimanche à 11:00:00 (inclus) et se termine le dimanche suivant à
11:00:00 (exclu), en heure locale de la machine. Le jour et l'heure du reset
sont modifiables par paramètre. Une semaine est désignée par la date de son
dimanche de fin. L'utilisateur choisit la semaine ; sans choix, c'est la
dernière semaine complète, pour que relancer le rapport donne toujours le même
résultat. Une date qui n'est pas le jour du reset désigne la semaine qui la
contient, c'est-à-dire celle qui se termine au jour de reset suivant (Q7). Si
le jour ou l'heure du reset donnés en paramètre sont illisibles, la valeur par
défaut est utilisée et un avertissement est affiché à l'écran (Q8).

#### rapportHebdo-RG-0001-CA-01

- **Étant donné** la date du jour mercredi 9 décembre 2026
- **Quand** l'utilisateur lance le rapport sans préciser de semaine
- **Alors** le rapport couvre du dimanche 29 novembre 11:00 au dimanche 6 décembre 2026 11:00

#### rapportHebdo-RG-0001-CA-02

- **Étant donné** l'utilisateur demande la semaine se terminant le 13 décembre 2026
- **Quand** il lance le rapport
- **Alors** le rapport couvre du dimanche 6 décembre 11:00 au dimanche 13 décembre 2026 11:00

#### rapportHebdo-RG-0001-CA-03

- **Étant donné** un prompt humain le dimanche 6 décembre 2026 à 11:00:00 précises
- **Quand** les rapports sont produits
- **Alors** il compte dans la semaine se terminant le 13 décembre, pas dans celle se terminant le 6

### rapportHebdo-RG-0002 — Projet ciblé

**Statut :** implémentée

Un rapport porte sur un seul projet. Le projet d'une session est le répertoire
depuis lequel elle a été lancée, ramené à la racine du dépôt git qui le
contient s'il y en a un. Quand cette racine est un worktree supplémentaire
d'un dépôt (copie de travail créée par `git worktree`, par exemple sous
`<dépôt>/.claude/worktrees/<nom>`), le projet est la racine du dépôt
principal. Les répertoires dans lesquels la session se déplace
ensuite ne comptent pas. Un projet désigné par l'utilisateur est ramené à sa
racine git de la même façon. Le nom du dossier de stockage des sessions ne sert
pas à décider, car il ne permet pas de retrouver le chemin.

#### rapportHebdo-RG-0002-CA-01

- **Étant donné** une session lancée depuis `D:\dev\claude\dev-journal`
- **Et** qui travaille ensuite dans `D:\dev\claude\dev-journal\src`
- **Quand** le rapport du projet `D:\dev\claude\dev-journal` est produit
- **Alors** la session est incluse

#### rapportHebdo-RG-0002-CA-02

- **Étant donné** une session lancée depuis `D:\dev\claude`, qui n'est dans aucun dépôt git
- **Et** qui travaille ensuite dans `D:\dev\claude\dev-journal`
- **Quand** les rapports sont produits
- **Alors** la session appartient au projet `D:\dev\claude`
- **Et** elle n'apparaît pas dans le rapport du projet `D:\dev\claude\dev-journal`

#### rapportHebdo-RG-0002-CA-03

- **Étant donné** un dépôt git dont la racine est `D:\dev\claude\satisfactory-copilot`
- **Et** une session lancée depuis `D:\dev\claude\satisfactory-copilot\copilot-web`
- **Quand** les rapports sont produits
- **Alors** la session appartient au projet `D:\dev\claude\satisfactory-copilot`

#### rapportHebdo-RG-0002-CA-04

- **Étant donné** un dépôt git dont la racine est `D:\dev\claude\dev-journal`
- **Et** un worktree de ce dépôt dans `D:\dev\claude\dev-journal\.claude\worktrees\essai`
- **Et** une session lancée depuis `D:\dev\claude\dev-journal\.claude\worktrees\essai`
- **Quand** les rapports sont produits
- **Alors** la session appartient au projet `D:\dev\claude\dev-journal`

### rapportHebdo-RG-0003 — Session de la semaine

**Statut :** vérifiée

Une session principale du projet fait partie de la semaine si au moins un de
ses prompts humains (RG-0004) est horodaté dans la semaine. Les transcripts de
sous-agents ne sont pas des sessions. Une session à cheval sur plusieurs
semaines apparaît dans chacune ; ses chiffres y sont limités à ce qui s'est
passé pendant la semaine (prompts, tokens), et elle est signalée comme
« à cheval ». Une session est à cheval si elle a au moins un prompt humain
hors de la semaine (Q11).

#### rapportHebdo-RG-0003-CA-01

- **Étant donné** une session avec des messages dans la semaine mais aucun prompt humain
- **Quand** le rapport est produit
- **Alors** la session n'apparaît pas

#### rapportHebdo-RG-0003-CA-02

- **Étant donné** un transcript de sous-agent horodaté dans la semaine
- **Quand** le rapport est produit
- **Alors** il n'apparaît pas comme une session

#### rapportHebdo-RG-0003-CA-03

- **Étant donné** une session avec 2 prompts humains le dimanche 6 décembre 2026 à 10:00 et 3 le même jour à 14:00
- **Quand** le rapport de la semaine se terminant le 6 décembre est produit
- **Alors** la session apparaît avec 2 prompts humains, signalée « à cheval »
- **Et** le rapport de la semaine se terminant le 13 décembre la montre avec 3 prompts humains, signalée « à cheval »

### rapportHebdo-RG-0004 — Prompt humain

**Statut :** vérifiée

Un prompt humain est un message tapé par l'utilisateur. Une suggestion de
prompt acceptée par l'utilisateur en est un (Q9). Ne sont pas des prompts
humains : résultats d'outils, messages techniques internes, notifications de
tâches, messages entre agents, relances automatiques, commandes de Claude Code
(`/…`) et commandes shell (`!…`) tapées par l'utilisateur (Q10).

#### rapportHebdo-RG-0004-CA-01

- **Étant donné** une session avec 3 messages de l'utilisateur et 40 résultats d'outils
- **Quand** le rapport est produit
- **Alors** la session affiche 3 prompts humains

### rapportHebdo-RG-0005 — Consommation de tokens

**Statut :** vérifiée

Pour chaque session, le rapport affiche quatre totaux : tokens en entrée, en
sortie, lus depuis le cache, écrits dans le cache. Seuls les appels au modèle
horodatés dans la semaine comptent. Chaque appel est compté une seule fois,
même s'il apparaît en plusieurs morceaux. Les messages d'erreur générés
localement ne comptent pas. Le rapport affiche aussi le total de la semaine.

#### rapportHebdo-RG-0005-CA-01

- **Étant donné** un appel au modèle enregistré en 3 morceaux, chacun annonçant 500 tokens en sortie
- **Quand** le rapport est produit
- **Alors** cet appel compte pour 500 tokens en sortie, pas 1500

#### rapportHebdo-RG-0005-CA-02

- **Étant donné** une session à cheval avec 10 000 tokens en sortie le dimanche 6 décembre 2026 avant 11:00 et 4 000 après 11:00
- **Quand** le rapport de la semaine se terminant le 6 décembre est produit
- **Alors** la session compte 10 000 tokens en sortie

### rapportHebdo-RG-0006 — Coût indicatif

**Statut :** vérifiée

Le coût d'une session est le dernier coût cumulé enregistré par Claude Code.
Il est présenté comme un équivalent tarif API, pas comme une dépense réelle
(forfait). Ce cumul ne peut pas être réparti entre semaines : pour une session
à cheval, le rapport affiche « non répartissable ». Si la session n'enregistre
aucun coût, il affiche « non disponible ». Dans les deux cas, la session est
exclue du total de la semaine, qui précise sur combien de sessions il porte.
Si aucune session de la semaine n'a de coût utilisable, le total affiche
« non disponible » plutôt qu'un montant nul.

#### rapportHebdo-RG-0006-CA-01

- **Étant donné** une session qui enregistre successivement 0,40 $, 1,10 $ puis 1,63 $
- **Quand** le rapport est produit
- **Alors** le coût affiché est 1,63 $

#### rapportHebdo-RG-0006-CA-02

- **Étant donné** 5 sessions dont 1 sans coût enregistré
- **Quand** le rapport est produit
- **Alors** cette session affiche « non disponible »
- **Et** le total indique qu'il porte sur 4 sessions sur 5

#### rapportHebdo-RG-0006-CA-03

- **Étant donné** une session à cheval sur deux semaines avec un coût enregistré de 2,10 $
- **Quand** le rapport de l'une de ces semaines est produit
- **Alors** son coût affiché est « non répartissable »
- **Et** elle est exclue du total de coût de la semaine
- **Et** si c'est la seule session de la semaine, le total affiche « non disponible »

### rapportHebdo-RG-0007 — Titre de session

**Statut :** vérifiée

Le titre affiché est, par priorité : le dernier titre donné par l'utilisateur,
sinon le dernier titre généré automatiquement, sinon les 8 premiers caractères
de l'identifiant de session. Un titre vide ou fait seulement d'espaces est
ignoré, comme s'il n'avait pas été enregistré (observé le 2026-12-09 : un
titre donné vide dans une vraie session). Chaque saut de ligne d'un titre est
remplacé par une espace, pour que la session tienne sur une ligne du rapport
(ajout issu de la revue technique, rapportHebdo-TECH-13).

#### rapportHebdo-RG-0007-CA-01

- **Étant donné** une session avec un titre généré puis un titre donné par l'utilisateur
- **Quand** le rapport est produit
- **Alors** le titre donné par l'utilisateur est affiché

#### rapportHebdo-RG-0007-CA-02

- **Étant donné** une session dont le titre donné par l'utilisateur est « Format », un saut de ligne, puis « des sessions »
- **Quand** le rapport est produit
- **Alors** la session est affichée sous le titre « Format des sessions »

### rapportHebdo-RG-0008 — Commits de la semaine

**Statut :** vérifiée

Le rapport liste les commits du projet dont la date d'auteur est dans la
semaine, du plus ancien au plus récent, avec : hash court, date d'auteur,
première ligne du message. La date d'auteur ne change pas lors d'un rebase ou
d'un cherry-pick : un commit ancien réécrit pendant la semaine n'y figure pas.
La référence est la vue « Git Log » d'IntelliJ sur toutes les branches : tout
l'historique connu du dépôt est pris en compte (branches locales et distantes,
quelle que soit la branche active). Un commit présent sur plusieurs branches
n'apparaît qu'une fois ; deux commits distincts au même message (rebase,
cherry-pick) apparaissent tous les deux. Les commits de merge sont listés et
marqués comme tels. Si le projet n'est pas un dépôt git, la section l'indique
au lieu d'échouer.

#### rapportHebdo-RG-0008-CA-01

- **Étant donné** un projet qui n'est pas un dépôt git
- **Quand** le rapport est produit
- **Alors** la section commits affiche « pas de dépôt git »
- **Et** le reste du rapport est produit normalement

#### rapportHebdo-RG-0008-CA-02

- **Étant donné** un commit de la semaine présent sur `main` et sur `feature/x`
- **Et** la branche active est `feature/y`, qui ne le contient pas
- **Quand** le rapport est produit
- **Alors** le commit apparaît une seule fois

#### rapportHebdo-RG-0008-CA-03

- **Étant donné** le commit « Merge pull request #60 from tatasss/docs/ojalgo-presolve-corrige » dans la semaine
- **Quand** le rapport est produit
- **Alors** il apparaît dans la liste, marqué comme merge

### rapportHebdo-RG-0009 — Tolérance au format

**Statut :** vérifiée

Le format des sessions n'est pas documenté et évolue. Les types d'entrées et
champs inconnus sont ignorés sans erreur. Une ligne illisible est ignorée ; le
rapport indique le nombre de lignes ignorées dans les sessions qu'il liste
(celles des autres projets ou des autres semaines ne comptent pas).

Un fichier de session qui ne peut pas être lu du tout (verrouillé par un autre
programme, droits insuffisants) est ignoré sans faire échouer le rapport ni le
lancement programmé. Comme on ne sait pas à quel projet ni à quelle semaine il
appartient, le rapport indique, dans la même section, le nombre de fichiers de
session illisibles rencontrés, tous projets confondus : « 1 fichier de session
illisible » ou « N fichiers de session illisibles » ; rien si aucun.
(Ajout issu de la revue technique, rapportHebdo-TECH-05.)

#### rapportHebdo-RG-0009-CA-01

- **Étant donné** une session contenant un type d'entrée jamais vu et 2 lignes JSON invalides
- **Quand** le rapport est produit
- **Alors** la session est traitée normalement
- **Et** le rapport signale 2 lignes ignorées

#### rapportHebdo-RG-0009-CA-02

- **Étant donné** une session de la semaine et un autre fichier de session verrouillé par un autre programme
- **Quand** le rapport est produit
- **Alors** la session est traitée normalement
- **Et** le rapport signale 1 fichier de session illisible

### rapportHebdo-RG-0010 — Fichier de rapport

**Statut :** vérifiée

Chaque rapport est écrit dans un fichier markdown, un par projet et par
semaine, nommé d'après la date de fin de la semaine (`AAAA-MM-JJ.md`). Tous les rapports sont
rangés dans un dossier central, hors des projets, avec un sous-dossier par
projet portant le nom du répertoire du projet. Si ce nom est déjà attribué à
un autre projet, le nouveau projet reçoit le nom préfixé par son répertoire
parent (`a-api`) ; si ce nom-là est pris aussi, on remonte d'un parent de plus
(`y-a-api`), et ainsi de suite, la lettre du lecteur comptant comme dernier
parent (`d-api`). Une fois attribué, le nom d'un projet ne change plus, pour ne
pas séparer ses rapports. Le dossier central a un
emplacement par défaut dans le répertoire de l'utilisateur, modifiable par
paramètre. Relancer le rapport d'une semaine remplace le fichier existant. Le
chemin du fichier produit est affiché à l'écran.

Un projet qui est la racine d'un lecteur (`D:\`) n'a pas de nom de répertoire :
son sous-dossier porte la lettre du lecteur en minuscule (`d`), selon les mêmes
règles de collision. (Ajout issu de la revue technique, rapportHebdo-TECH-04.)

Si tous les noms préfixés jusqu'à la lettre du lecteur sont déjà attribués, le
dernier reçoit en dernier recours un suffixe numérique, le plus petit libre à
partir de 2 (`d-api-2`) : deux projets ne partagent jamais un sous-dossier.
(Ajout issu de la revue technique, rapportHebdo-TECH-14.)

Les noms de sous-dossiers commençant par `_` sont réservés à dev-journal
(ex. `_recadrages`) : aucun projet n'en reçoit. Un nom qui commence par `_`
est traité comme un nom déjà attribué : le projet reçoit le nom préfixé par
son répertoire parent, selon les mêmes règles. (Ajout issu de
recadrages-RG-0011, Q11.)

#### rapportHebdo-RG-0010-CA-01

- **Étant donné** le projet `D:\dev\claude\dev-journal` et la semaine se terminant le 6 décembre 2026
- **Quand** le rapport est produit
- **Alors** il est écrit dans `<dossier central>/dev-journal/2026-12-06.md`
- **Et** son chemin est affiché à l'écran

#### rapportHebdo-RG-0010-CA-02

- **Étant donné** un fichier `2026-12-06.md` déjà existant
- **Quand** le rapport de cette semaine est relancé
- **Alors** le fichier est remplacé par le nouveau rapport

#### rapportHebdo-RG-0010-CA-03

- **Étant donné** le projet `D:\a\api` dont les rapports sont déjà dans le sous-dossier `api`
- **Quand** un rapport est produit pour la première fois pour le projet `D:\b\api`
- **Alors** ses rapports sont rangés dans le sous-dossier `b-api`
- **Et** les rapports de `D:\a\api` restent dans `api`

#### rapportHebdo-RG-0010-CA-04

- **Étant donné** une session de la semaine se terminant le 6 décembre 2026, lancée depuis `D:\`, hors de tout dépôt git
- **Quand** le rapport du projet `D:\` est produit
- **Alors** il est écrit dans `<dossier central>/d/2026-12-06.md`

#### rapportHebdo-RG-0010-CA-05

- **Étant donné** les sous-dossiers `api` et `d-api` déjà attribués à d'autres projets
- **Quand** un rapport est produit pour la première fois pour le projet `D:\api`
- **Alors** ses rapports sont rangés dans le sous-dossier `d-api-2`

#### rapportHebdo-RG-0010-CA-06

- **Étant donné** le projet `D:\dev\_outils`, dont aucun rapport n'a encore été produit
- **Quand** son premier rapport est produit
- **Alors** ses rapports sont rangés dans le sous-dossier `dev-_outils`

### rapportHebdo-RG-0011 — Durée de conservation

**Statut :** vérifiée

Les rapports sont conservés 3 mois par défaut ; la durée est modifiable par
paramètre. Lorsqu'un rapport est produit, les rapports du même projet dont la
semaine s'est terminée il y a plus longtemps que cette durée sont supprimés, et
leur nombre est affiché à l'écran.

Précisions :
- la durée se compte à partir de la date du jour, que le rapport soit lancé à
  la main ou par la tâche programmée ;
- un rapport dont la semaine s'est terminée il y a exactement la durée est
  conservé ;
- la durée est un nombre entier de mois, au moins 1 ; une valeur illisible,
  nulle ou négative donne la durée par défaut et un avertissement à l'écran
  (comme Q8) ;
- seuls les rapports du projet (fichiers `AAAA-MM-JJ.md` de son sous-dossier)
  sont concernés ; aucun autre fichier n'est supprimé ;
- le rapport qui vient d'être produit n'est jamais supprimé, même si sa
  semaine est plus ancienne que la durée ;
- l'écran indique « 1 ancien rapport supprimé » ou « N anciens rapports
  supprimés » ; rien n'est affiché si aucun rapport n'est supprimé ;
- un ancien rapport qui ne peut pas être supprimé (ouvert par un autre
  programme) est laissé en place sans faire échouer la production ; l'écran
  indique « 1 ancien rapport n'a pas pu être supprimé » ou « N anciens
  rapports n'ont pas pu être supprimés », avant le chemin ; la suppression est
  retentée à la production suivante du projet (ajout issu de la revue
  technique, rapportHebdo-TECH-06).

Contexte : Claude Code purge ses propres sessions au bout de 30 jours par
défaut (la plus ancienne session présente le 2026-12-09 date du 2026-11-13). Un
rapport non produit à temps ne pourra plus être reconstitué ; les rapports sont
donc la seule mémoire au-delà de 30 jours.

#### rapportHebdo-RG-0011-CA-01

- **Étant donné** une durée de conservation de 3 mois et un rapport `2026-07-26.md` pour le projet
- **Quand** le rapport de la semaine se terminant le 6 décembre 2026 est produit
- **Alors** `2026-07-26.md` est supprimé
- **Et** l'écran indique « 1 ancien rapport supprimé »

#### rapportHebdo-RG-0011-CA-02

- **Étant donné** une durée de conservation de 3 mois et un rapport `2026-10-04.md` pour le projet
- **Quand** le rapport de la semaine se terminant le 6 décembre 2026 est produit
- **Alors** `2026-10-04.md` est conservé

#### rapportHebdo-RG-0011-CA-03

- **Étant donné** une durée de conservation de 3 mois et un rapport `2026-07-26.md` ouvert par un autre programme qui en interdit la suppression
- **Quand** le rapport de la semaine se terminant le 6 décembre 2026 est produit
- **Alors** le rapport de la semaine est écrit
- **Et** l'écran indique « 1 ancien rapport n'a pas pu être supprimé »

### rapportHebdo-RG-0012 — Lancement programmé

**Statut :** vérifiée

Les rapports sont produits automatiquement chaque semaine, une minute après le
reset du forfait (dimanche 11:01 par défaut). Si la machine était éteinte à ce
moment, ils sont produits dès qu'elle redémarre. Chaque lancement produit un
rapport pour chaque projet ayant au moins une session dans la semaine
(RG-0003), et rattrape toutes les semaines complètes dont le rapport n'existe
pas encore, tant que leurs sessions sont encore disponibles. Un rapport déjà
existant n'est pas reproduit par le lancement programmé. Aucun rapport n'est
produit pour un projet sans session dans la semaine.

Si la production d'un rapport échoue (dossier central inaccessible, disque
plein…), le lancement programmé passe aux rapports suivants au lieu de
s'arrêter. Chaque échec est affiché à l'écran et ajouté au journal
`<dossier central>/journal.txt`, une ligne par échec :
`<date et heure> · <projet> · semaine se terminant le <date> · <cause>`. Le
journal est conservé d'un lancement à l'autre. Le rapport en échec n'existant
pas, il est retenté au lancement suivant. (Ajout issu de la revue technique,
rapportHebdo-TECH-15.)

#### rapportHebdo-RG-0012-CA-01

- **Étant donné** la machine allumée le dimanche 13 décembre 2026 à 11:01
- **Et** des sessions sur les projets `dev-journal` et `emploie` dans la semaine se terminant le 13 décembre
- **Quand** le lancement programmé s'exécute
- **Alors** `dev-journal/2026-12-13.md` et `emploie/2026-12-13.md` sont produits
- **Et** aucun rapport n'est produit pour les projets sans session cette semaine-là

#### rapportHebdo-RG-0012-CA-02

- **Étant donné** la machine éteinte du samedi 12 au mardi 22 décembre 2026
- **Quand** elle est allumée le mardi 22 décembre
- **Alors** les rapports des semaines se terminant le 13 et le 20 décembre sont produits

#### rapportHebdo-RG-0012-CA-03

- **Étant donné** un rapport `dev-journal/2026-12-13.md` déjà existant
- **Quand** le lancement programmé s'exécute à nouveau pour cette semaine
- **Alors** le fichier existant n'est pas modifié

#### rapportHebdo-RG-0012-CA-04

- **Étant donné** des sessions sur les projets `dev-journal` et `emploie` dans la semaine se terminant le 13 décembre 2026
- **Et** le rapport de `dev-journal` impossible à écrire
- **Quand** le lancement programmé s'exécute le dimanche 13 décembre 2026 à 11:01
- **Alors** `emploie/2026-12-13.md` est produit
- **Et** le journal du dossier central contient l'échec du rapport de `dev-journal` pour la semaine se terminant le 13 décembre 2026

### rapportHebdo-RG-0013 — Entrée reprise d'une autre session

**Statut :** vérifiée

Une session dupliquée, vidée ou lancée depuis une autre peut reprendre des
entrées de sa session d'origine ; la copie garde le même identifiant d'entrée
et le même horodatage (`docs/session-format.md`). Une entrée présente dans
plusieurs sessions ne compte que dans celle où elle est apparue en premier :
la session d'origine, dont les autres sont issues. Cela vaut pour les prompts
humains (RG-0004), donc pour l'appartenance à la semaine et le statut
« à cheval » (RG-0003), et pour les appels au modèle (RG-0005). Le coût
(RG-0006) n'est pas concerné : chaque session enregistre son propre cumul,
sans celui de sa session d'origine (observé le 2026-12-09).

Seules les sessions encore disponibles comptent : si la session d'origine a
été purgée par Claude Code, l'entrée reprise compte dans la session issue
d'elle. Si plusieurs sessions disponibles contiennent l'entrée sans qu'aucune
soit issue d'une autre, elle compte dans la session dont la première entrée
est la plus ancienne. (Ajout issu de la revue fonctionnelle,
rapportHebdo-FONC-02.)

#### rapportHebdo-RG-0013-CA-01

- **Étant donné** une session « A » avec 2 prompts humains le jeudi 3 décembre 2026
- **Et** une session « B » dupliquée depuis A, qui reprend ces 2 prompts et en ajoute 1 le même jour
- **Quand** le rapport de la semaine se terminant le 6 décembre est produit
- **Alors** A apparaît avec 2 prompts humains et B avec 1

#### rapportHebdo-RG-0013-CA-02

- **Étant donné** une session « A » avec un appel au modèle de 500 tokens en sortie le jeudi 3 décembre 2026
- **Et** une session « B » dupliquée depuis A, qui reprend cet appel et en ajoute un de 40 tokens en sortie
- **Quand** le rapport de la semaine se terminant le 6 décembre est produit
- **Alors** A compte 500 tokens en sortie, B 40
- **Et** le total de la semaine est de 540 tokens en sortie

#### rapportHebdo-RG-0013-CA-03

- **Étant donné** une session « A » avec 2 prompts humains le jeudi 3 décembre 2026
- **Et** une session « B » vidée depuis A le jeudi 10 décembre, qui reprend ces 2 prompts et en ajoute 1 le 10 décembre
- **Quand** les rapports des semaines se terminant le 6 et le 13 décembre sont produits
- **Alors** B n'apparaît pas dans la semaine se terminant le 6 décembre
- **Et** elle apparaît dans la semaine se terminant le 13 décembre avec 1 prompt humain, sans être signalée « à cheval »

#### rapportHebdo-RG-0013-CA-04

- **Étant donné** une session « B » dupliquée depuis une session « A » qui n'est plus disponible
- **Et** B reprend 2 prompts humains de A du jeudi 3 décembre 2026 et en ajoute 1 le même jour
- **Quand** le rapport de la semaine se terminant le 6 décembre est produit
- **Alors** B apparaît avec 3 prompts humains

## Questions ouvertes

- [x] **Q1** (RG-0001) : semaine par défaut → la dernière semaine complète.
- [x] **Q2** (RG-0003, RG-0005, RG-0006) : session à cheval → présente dans
  chaque semaine, chiffres limités à la semaine, coût « non répartissable ».
- [x] **Q3** (RG-0008) : commits → tout l'historique du dépôt, pas seulement
  la branche courante.
- [x] **Q4** (RG-0010) : sortie → un fichier par semaine ; une page listant
  tous les rapports fera l'objet d'une fonctionnalité séparée.
- [x] **Q5** (RG-0010) : emplacement → un dossier central hors des projets
  (l'objectif est de façonner Claude, pas les projets).
- [x] **Q6** (RG-0001, RG-0012) : un lancement le dimanche 11:01 contredisait
  une semaine lundi→dimanche → semaine alignée sur le reset du forfait
  (dimanche 11:00 → dimanche 11:00), lancement programmé pour tous les projets
  actifs.
- [x] **Q7** (RG-0001) : l'utilisateur demande une semaine par une date qui
  n'est pas le jour du reset (ex. `--semaine 2026-12-09`, un mercredi) →
  la semaine qui contient cette date (celle se terminant le 13 décembre).
- [x] **Q8** (RG-0001 ; à étendre à RG-0011) : un paramètre illisible dans la
  configuration (ex. `semaine.reset.heure=11h`) → valeur par défaut et
  avertissement à l'écran, pour que le lancement programmé, sans personne
  devant l'écran, produise quand même les rapports.
- [x] **Q9** (RG-0004) : une suggestion de prompt acceptée par l'utilisateur
  (non tapée) → c'est un prompt humain : il décide de l'envoyer.
- [x] **Q10** (RG-0004) : commandes `/…` et `!…` tapées par l'utilisateur →
  ce ne sont pas des prompts humains : elles ne sont pas envoyées au modèle.
- [x] **Q11** (RG-0003) : qu'est-ce qu'une session « à cheval » ? → une
  session qui a au moins un prompt humain hors de la semaine (pas une simple
  activité, comme des résultats d'outils).

## Historique

- 2026-12-09 : création.
- 2026-12-09 : Q1 à Q4 tranchées ; ajout RG-0010 ; Q5 ouverte.
- 2026-12-09 : Q5 tranchée ; RG-0008 alignée sur le Git Log d'IntelliJ
  (merges inclus) ; ajout RG-0011 (conservation).
- 2026-12-09 : semaine alignée sur le reset du forfait (RG-0001), fichiers
  nommés par date de fin, ajout RG-0012 (lancement programmé) ; fiche validée
  par l'utilisateur.
- 2026-12-09 : RG-0002 réécrite suite au cadrage technique (Q-T1 : une session
  change de répertoire en cours de route) ; repassée en brouillon, puis
  revalidée par l'utilisateur.
- 2026-12-09 : RG-0010 complétée (collisions de noms de projets, Q-T2) ;
  repassée en brouillon, puis revalidée par l'utilisateur.
- 2026-12-09 : correction de RG-0010-CA-03, dont les chemins de projet
  avaient été corrompus à l'écriture (caractères de contrôle). Le sens est
  inchangé.
- 2026-12-09 : RG-0006 complétée (total « non disponible » quand aucune
  session n'a de coût utilisable), relevé en rédigeant les scénarios ;
  repassée en brouillon, puis revalidée par l'utilisateur.
- 2026-12-09 : scénarios bout à bout (rapportHebdo.feature) validés par
  l'utilisateur.
- 2026-12-09 : Q7 ouverte (date de semaine qui n'est pas le jour du reset),
  relevée au début de l'implémentation.
- 2026-12-09 : Q7 et Q8 tranchées par l'utilisateur ; RG-0001 complétée et
  repassée en brouillon.
- 2026-12-09 : RG-0001 revalidée par l'utilisateur, puis implémentée. Son
  scénario CA-03 restera rouge jusqu'à RG-0003 (lecture et liste des
  sessions) ; la règle qu'il vérifie est couverte par les tests unitaires.
- 2026-12-09 : RG-0002 implémentée. Le projet désigné est ramené à sa racine
  git ; le rattachement des sessions est prêt et servira à leur liste
  (RG-0003). Ses scénarios resteront rouges jusqu'à RG-0003 et RG-0004.
- 2026-12-09 : Q9 et Q10 tranchées par l'utilisateur ; RG-0004 complétée et
  repassée en brouillon.
- 2026-12-09 : RG-0002 remise en validée à la demande de l'utilisateur : une
  RG n'est implémentée que lorsque ses scénarios passent.
- 2026-12-09 : Q11 tranchée par l'utilisateur ; RG-0003 complétée et
  repassée en brouillon.
- 2026-12-09 : le rapport liste les sessions de la semaine. Scénarios verts :
  RG-0001 (3/3), RG-0002 (3/3), RG-0003 (3/3), RG-0004 (1/1). RG-0002
  implémentée ; RG-0003 et RG-0004 attendent leur revalidation.
- 2026-12-09 : RG-0003 et RG-0004 revalidées par l'utilisateur, puis
  implémentées. La limitation des tokens à la semaine (RG-0003) sera
  vérifiée avec RG-0005.
- 2026-12-09 : RG-0010 complétée (noms de sous-dossiers commençant par `_`
  réservés à dev-journal, demandé par recadrages-RG-0011, Q11) ; ajout de
  CA-06 ; repassée de vérifiée en brouillon avec l'accord de l'utilisateur.
- 2026-12-09 : ajout de RG-0013 (entrée reprise d'une autre session), en
  brouillon, suite à rapportHebdo-FONC-02 : une entrée recopiée comptait dans
  chaque session qui la contient. L'utilisateur a choisi de la compter dans la
  session où elle est apparue en premier. Le texte de RG-0003, RG-0004 et
  RG-0005 n'est pas modifié.
- 2026-12-10 : RG-0013 validée par l'utilisateur, puis implémentée sur
  `feat/recadrages` (scénarios CA-01 à CA-04 verts, 36/36).
- 2026-12-10 : RG-0010 revalidée par l'utilisateur (réservation des noms en
  `_`, CA-06) ; réimplémentée sur `feat/recadrages`, fonctionnalité
  demandeuse (scénario CA-06 vert, 38/38).
- 2026-12-10 : RG-0010 vérifiée par l'utilisateur après les revues technique
  (TECH-20 accepté) et fonctionnelle (aucun constat).
- 2026-12-13 : RG-0002 complétée, demandée par conformite (Q4) : une session
  lancée dans un worktree supplémentaire appartient au dépôt principal ; ajout
  de CA-04. Repassée de vérifiée en brouillon avec l'accord de l'utilisateur ;
  sera réimplémentée sur `feat/conformite`, fonctionnalité demandeuse.
- 2026-12-13 : RG-0002 revalidée par l'utilisateur (worktree, CA-04).
