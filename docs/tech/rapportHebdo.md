# rapportHebdo — Cadrage technique

**Statut :** validée
**Fiche fonctionnelle :** [features/rapportHebdo.md](../features/rapportHebdo.md) (validée)
**Décisions appliquées :** D-0001 à D-0009 ([decisions.md](../decisions.md))

## Architecture

Package racine `dev.journal` (nom à confirmer). Le domaine ne dépend de rien ;
l'application ne dépend que du domaine et des ports ; les adaptateurs
implémentent les ports, rangés en trois packages (D-0019) : `presentation`
(les entrées), `persistance` (ce que l'application écrit et sa mise en forme)
et `source` (ce qu'elle lit sans le posséder). Vérifié par ArchUnit (D-0001,
D-0019).

```
domaine/          modèle pur, aucune I/O, aucun now()
  Semaine, ReglageReset              calcul des bornes de semaine
  Projet                             identité + nom de sous-dossier
  Session, PromptHumain, AppelModele, Tokens
  Cout (Connu | NonDisponible | NonRepartissable)
  Commit
  RapportHebdo                       contenu calculé, indépendant du format
application/      cas d'usage + ports
  ProduireRapport                    une semaine, un projet, puis conservation
  LancementProgramme                 rattrapage
  port/SourceSessions                LectureSessions : sessions lisibles (avec nb de lignes ignorées) + nb de fichiers illisibles
  port/HistoriqueGit                 commits d'un projet sur une période
  port/DepotRapports                 existe / écrire / lister / supprimer
  port/MiseEnForme                   RapportHebdo → texte
  port/JournalEchecs                 échecs du lancement programmé (D-0018)
presentation/     les entrées
  cli/                               commandes picocli, Environnement, Assemblage
persistance/      ce que l'application écrit
  fichiers/FichiersDepotRapports     ~/.dev-journal/rapports/
  fichiers/FichierJournalEchecs      ~/.dev-journal/journal.txt
  markdown/MarkdownMiseEnForme
source/           ce que l'application lit sans le posséder
  sessions/JsonlSourceSessions       lecture ~/.claude/projects (Jackson)
  git/GitCliHistorique               git log --all
  config/ConfigurationProperties     ~/.dev-journal/config.properties
```

Commandes prévues :
- `dev-journal rapport [--projet <chemin>] [--semaine <AAAA-MM-JJ>]` :
  production manuelle (RG-0001, RG-0002, RG-0010).
- `dev-journal programme` : ce que lance la tâche planifiée (RG-0012, RG-0011).
- `dev-journal planification` : affiche la commande Windows qui installe la
  tâche (D-0006) ; ne modifie rien elle-même.

**Lancement programmé (RG-0012).** `LancementProgramme` part de la dernière
semaine complète et remonte tant que la semaine peut contenir le plus ancien
prompt et que sa fin n'est pas avant la limite de conservation ; puis, de la
plus ancienne à la plus récente, il produit (via `ProduireRapport`, donc avec
la conservation) le rapport de chaque projet ayant une session dans la semaine
et pas encore de fichier. `programme` affiche, par rapport produit, les
anciens supprimés puis le chemin ; rien si rien n'est produit.
Échec d'une production (RG-0012, complétée après la revue technique,
rapportHebdo-TECH-15) : le lancement passe au rapport suivant ; l'échec est
affiché et ajouté à `<dossier central>/journal.txt` (UTF-8, ajout en fin de
fichier), une ligne par échec :
`<date et heure> · <chemin complet du projet> · semaine se terminant le <AAAA-MM-JJ> · <cause>`.
La date et l'heure sont locales, au format `AAAA-MM-JJ HH:MM`.
Le projet est désigné par son chemin complet (jamais ambigu, contrairement au
nom de sous-dossier) et la date de fin au format ISO, comme les noms des
rapports (formats validés par l'utilisateur le 2026-12-09). Conception
(D-0018) : `LancementProgramme` isole chaque production et rend un
`Lancement(produits, echecs)` ; chaque `EchecProduction` est consigné par le
port `JournalEchecs` (adaptateur `persistance/fichiers/FichierJournalEchecs`,
qui crée le dossier au besoin et met la cause sur une ligne) ; `programme`
affiche « Échec du rapport de <projet>, semaine se terminant le <date> :
<cause> » après les rapports produits, et rend 0.
`planification` (D-0017) affiche un script `Register-ScheduledTask` (tâche
`dev-journal`, `-Force`) : hebdomadaire au jour du reset, une minute après son
heure (jour suivant si 23:59), à l'ouverture de session, `StartWhenAvailable` ;
action `<dossier du jar>\dev-journal.cmd programme`, apostrophes doublées. Les
avertissements de configuration y sont affichés en tête, en lignes de
commentaire PowerShell (`# …`) que le script ignore, leurs sauts de ligne
remplacés par une espace (`Properties` traduit `\n` dans une valeur)
(rapportHebdo-TECH-10, choix de l'utilisateur du 2026-12-09). Livraison (D-0007) : `target/dev-journal.jar` (Shade) et
`target/dev-journal.cmd`, vérifiés par `LivraisonIT` dans `verify`.
Points pour la revue technique : chaque production relit toutes les sessions
(rattrapage de N semaines × P projets) ; la console Windows n'affiche pas les
accents, ce qui casserait un chemin de lanceur accentué copié depuis l'écran.
Revue technique : relecture à mesurer en recette (rapportHebdo-TECH-08) ; pour
les accents, seuls les textes de picocli étaient en UTF-8, ils suivent
maintenant l'encodage de l'écran comme le reste (rapportHebdo-TECH-11).

## Matrice de couverture

| RG | Composants |
|---|---|
| RG-0001 Semaine | `Semaine`, `ReglageReset` (domaine) ; `ConfigurationProperties` |
| RG-0002 Projet ciblé | `Projet` ; `JsonlSourceSessions` (`cwd` de la 1re entrée qui en porte un) ; `HistoriqueGit` (racine du dépôt) |
| RG-0003 Session de la semaine | `ProduireRapport` (filtrage) ; `Session` |
| RG-0004 Prompt humain | `JsonlSourceSessions` (reconnaissance) → `PromptHumain` |
| RG-0005 Tokens | `JsonlSourceSessions` (dédoublonnage) ; `Tokens` |
| RG-0006 Coût | `JsonlSourceSessions` (dernier coût) ; `Cout` ; `ProduireRapport` |
| RG-0007 Titre | `JsonlSourceSessions` → `Session.titre` |
| RG-0008 Commits | `GitCliHistorique` ; `Commit` |
| RG-0009 Tolérance | `JsonlSourceSessions` (Jackson arbre, compteur de lignes ignorées, fichiers illisibles sautés et comptés) ; `RattachementProjet.lectureDu` ; `RapportHebdo` ; `MarkdownMiseEnForme` |
| RG-0010 Fichier | `FichiersDepotRapports` (dont registre des noms de projets) ; `MarkdownMiseEnForme` |
| RG-0011 Conservation | `ProduireRapport` ; `DepotRapports.lister/supprimer` (rend `false` si empêchée) ; `RapportProduit` ; `Assemblage.afficher` |
| RG-0012 Programmé | `LancementProgramme` ; tâche Windows (D-0006) ; `JournalEchecs` / `FichierJournalEchecs` (D-0018) |
| RG-0013 Entrée reprise | `JsonlSourceSessions` (identifiants d'entrées, sessions d'origine) ; `PromptHumain`, `AppelModele`, `Session` ; `EntreesReprises` (domaine) ; `RattachementProjet` (application)  |

La traduction du format JSONL (décrit dans `docs/session-format.md`) reste
entièrement dans `JsonlSourceSessions` : si Claude Code change de format, seul
cet adaptateur bouge.

## Algorithmes et cas limites

**Bornes de semaine (RG-0001).** Fin = dernier dimanche 11:00 local ≤ instant
de référence ; début = fin − 1 semaine, calculés en `ZonedDateTime` dans le
fuseau local. Les changements d'heure tombent un dimanche à 2h/3h : une
semaine peut durer 167 h ou 169 h. Ne jamais calculer « fin − 7×24 h ». Les
horodatages des sessions sont en UTC (`…Z`) et sont convertis avant
comparaison. CA dédié à ajouter aux tests : semaine contenant un changement
d'heure.

**Dédoublonnage des tokens (RG-0005).** Regroupement par `requestId` ;
l'horodatage d'un appel est celui de sa première entrée. Modèle `<synthetic>`
exclu. Choix de l'utilisateur le 2026-12-09 : une entrée `assistant` sans
`requestId` (non observée) compte comme un appel distinct ; un champ de
`usage` absent compte pour zéro.

**Affichage des tokens (RG-0005).** Format choisi par l'utilisateur le
2026-12-09 : à la suite de la ligne de la session,
` — tokens : N en entrée, N en sortie, N lus du cache, N écrits dans le cache` ;
puis une section `## Tokens de la semaine` avec les quatre totaux, une ligne
chacun. Nombres groupés à la française (`10 000`).

**Coût (RG-0006).** Les entrées de coût n'ont pas d'horodatage : on prend la
dernière dans l'ordre du fichier. Session « à cheval » → `NonRepartissable`,
quel que soit le coût lu. Montant lu en décimal exact (`totalCostUSD`). Pas de
recalcul depuis `usage` quand aucun `cost-state` n'existe : RG-0006 dit
« non disponible ». Le champ `hasUnknownModelCost` n'est pas exploité.

**Affichage du coût (RG-0006).** Format choisi par l'utilisateur le
2026-12-09 : à la fin de la ligne de la session, ` — coût : 1,63 $` (ou
`non disponible`, `non répartissable`) ; puis une section
`## Coût indicatif de la semaine` :
`4,00 $, calculé sur 4 sessions sur 5 (équivalent tarif API, pas une dépense réelle)`
ou `non disponible, calculé sur 0 session sur 1`. Deux décimales, virgule,
arrondi au centime (moitié vers le haut), appliqué à l'affichage seulement.

**Performance.** ~345 Mo de sessions aujourd'hui, purgées à 30 jours. Lecture
ligne à ligne (jamais un fichier entier en mémoire). Chaque rapport relit
tous les fichiers de session : mesuré en recette, environ 3,2 s par rapport
pour 381 Mo, durée acceptée par l'utilisateur (rapportHebdo-TECH-08). Le saut
des fichiers modifiés avant le début de la semaine, d'abord prévu ici, a été
retiré (rapportHebdo-TECH-09).

**Session en cours d'écriture.** Si la tâche tourne pendant une session
active, la dernière ligne peut être coupée : elle compte comme ligne ignorée
(RG-0009), sans erreur.

**Lignes ignorées (RG-0009).** Comptée : JSON invalide (dont la ligne coupée),
JSON qui n'est pas un objet, horodatage ou `cwd` illisible (l'entrée entière
est alors sans effet). Ni lue ni comptée : ligne vide. Lue sans être comptée :
type ou champ inconnu. Un octet qui n'est pas de l'UTF-8 valide est remplacé
par U+FFFD et la ligne est lue. Le compteur est porté par chaque session ; le
rapport additionne celles qu'il liste. Format choisi par l'utilisateur le
2026-12-09, section `## Lecture des sessions` en fin de rapport :
« N lignes ignorées (illisibles ou d'un format inconnu) », « 1 ligne ignorée
(illisible ou d'un format inconnu) », « aucune ligne ignorée ». Un fichier
entier illisible ou verrouillé est sauté (RG-0009 complétée après la revue
technique, rapportHebdo-TECH-05) : le port rend un `LectureSessions`
(sessions lues, nombre de fichiers illisibles) ; ce nombre, tous projets
confondus, suit le rapport et s'affiche dans la même section, après les
lignes ignorées : « 1 fichier de session illisible », « N fichiers de session
illisibles », rien si aucun.

**Rattrapage (RG-0012).** Semaines candidates = de la semaine de la plus
ancienne session disponible jusqu'à la dernière semaine complète. Pour chaque
semaine et chaque projet actif : produire si le fichier n'existe pas ; chaque
production applique la conservation (RG-0011). Une semaine plus ancienne que la
durée de conservation n'est pas produite (elle serait supprimée au rapport
suivant).

**Conservation (RG-0011).** Dans `ProduireRapport`, après l'écriture, à chaque
production (manuelle ou programmée) : limite = date du jour (horloge) moins la
durée ; supprimés : les rapports du projet (racine du dépôt) dont la date de
fin est strictement antérieure, sauf celui qui vient d'être produit. Durée :
`rapports.conservation.mois` dans `config.properties`, entier ≥ 1, défaut 3
(illisible → défaut + avertissement, Q8). `produire` rend un `RapportProduit`
(fichier, anciens supprimés) ; l'écran affiche le message avant le chemin, qui
reste la dernière ligne. Seuls les fichiers `AAAA-MM-JJ.md` formant une vraie
date sont des rapports. Un ancien rapport qu'un autre programme empêche de
supprimer reste en place (RG-0011 complétée après la revue technique,
rapportHebdo-TECH-06) : `DepotRapports.supprimer` rend `false`,
`RapportProduit.anciensNonSupprimes` le compte, l'écran l'indique avant le
chemin, et la suppression est retentée à la production suivante.

**Répertoire de lancement (RG-0002).** C'est le `cwd` de la première entrée
qui en porte un. Observé le 2026-12-09 sur 63 sessions : la 1re ligne n'en
porte jamais (`queue-operation`, `api-request-route`, `mode`…), le premier
`cwd` arrive entre la 3e et la 6e ligne, le plus souvent sur un `attachment`.
Une session sans aucun `cwd` n'est rattachée à aucun projet. À vérifier en
recette : les sessions `derived-from` / `relocated` (reprises ou déplacées).

**Liste des sessions (RG-0003).** Format choisi par l'utilisateur le
2026-12-09 : une section `## Sessions (N)`, une ligne par session
`- <8 premiers caractères de l'id> : N prompts humains[, à cheval]`
(« 1 prompt humain » au singulier), triées par premier prompt de la semaine ;
sans session : « Aucune session cette semaine. ». Depuis RG-0007, la ligne
commence par le titre affiché, l'identifiant court n'étant que son dernier
recours.

**Noms de projets (RG-0010).** Registre `<dossier central>/rapports/projets.properties`
(chemin du projet → sous-dossier), relu à chaque rapport et réécrit à chaque
nom attribué (`Properties`, qui échappe `\`, `:` et `=`). Collision : on
préfixe par les parents successifs ; pour la racine, la lettre du lecteur en
minuscule (`E:\api` → `e-api`). Un projet qui est lui-même la racine d'un
lecteur porte cette lettre (`D:\` → `d`, rapportHebdo-TECH-04). Les chemins du
registre sont comparés comme des `Path`, donc sans tenir compte de la casse
sous Windows (rapportHebdo-TECH-02) ; rapport et registre sont écrits dans un
fichier temporaire puis déplacés de façon atomique (rapportHebdo-TECH-07). Un
sous-dossier déjà présent sans entrée au
registre n'est pas réservé : le premier projet qui en porte le nom le reprend.
Un nom qui commence par `_` est traité comme pris à chaque étape (nom du
répertoire, puis chaque nom préfixé) ; un nom déjà au registre est rendu tel
quel, sans ce contrôle : un nom attribué ne change plus, même en `_`
(confirmé par l'utilisateur le 2026-12-10 ; recadrages-RG-0011, Q11).
Dossier central : `DEV_JOURNAL_DOSSIER` (D-0016), sinon `~/.dev-journal/`.

**Projet sans dépôt ou disparu (RG-0008).** `git` absent, répertoire supprimé
ou pas un dépôt → section « pas de dépôt git », jamais d'échec du rapport.

**Commits (RG-0008).** `git log --all -z --format=%h%x1f%aI%x1f%P%x1f%B` :
toutes les références, chaque commit une fois ; merge = plusieurs parents ;
première ligne de `%B` (et non `%s`, qui joint le premier paragraphe). Le
filtrage sur la date d'auteur se fait dans `ProduireRapport`, pas avec
`--since` (qui porte sur la date de commit). Format choisi par l'utilisateur le
2026-12-09, section `## Commits (N)` en fin de rapport :
`- <hash court> · <date d'auteur> · <première ligne>[ (merge)]` ;
sans commit : « Aucun commit cette semaine. » ; sans dépôt : `## Commits` puis
`pas de dépôt git`.

**Entrées reprises (RG-0013, ajout du 2026-12-10).** Issu de rapportHebdo-FONC-02.

- *Lecture* (`JsonlSourceSessions`) : un `PromptHumain` porte l'identifiant
  de son entrée (`uuid`) ; un `AppelModele` porte son `requestId`, ou à défaut
  l'`uuid` de son premier morceau (la copie garde les deux). Une entrée sans
  identifiant n'est jamais considérée comme reprise ; un identifiant vide
  compte comme absent (rapportHebdo-TECH-18). `Session.issueDe` reçoit
  les `sessions[].id` des entrées `derived-from`, sauf la session elle-même
  (`compact`), quel que soit `via`.
- *Règle* (`EntreesReprises.attribuer(List<Session>)`, domaine, pure) : pour
  chaque identifiant présent dans plusieurs sessions, on garde l'entrée dans
  une seule. Parmi ces sessions, on écarte celles issues d'une autre de
  l'ensemble ; s'il en reste une, c'est elle (chaîne A → B → C : A ; A purgée :
  B). Sinon (aucun lien, ou liens circulaires) : celle dont l'entrée la plus
  ancienne (prompts et appels) est la plus ancienne, puis, à égalité,
  l'identifiant de session le plus petit, pour que le résultat ne dépende pas
  de l'ordre de lecture des fichiers. Ce dernier départage n'est pas écrit
  dans RG-0013 ; l'utilisateur l'a confirmé le 2026-12-10.
- *Application* (`RattachementProjet`) : la règle s'applique à **toutes** les
  sessions lues, avant le rattachement au projet, dans `lectureDu` et dans
  `sessionsParProjet` : une session issue d'une session d'un autre projet perd
  aussi ses entrées reprises, et un projet dont les seuls prompts de la
  semaine sont repris n'est pas actif pour le lancement programmé (RG-0012).
- Aucune nouvelle bibliothèque, aucun nouveau port. Le coût (RG-0006) n'est
  pas touché.

## Stratégie de test

- TDD sur le domaine et les cas d'usage, ports simulés par des implémentations
  en mémoire (pas de framework de mock nécessaire).
- `JsonlSourceSessions` testé sur des fichiers JSONL synthétiques reproduisant
  chaque piège de `session-format.md` (blocs multiples d'un même appel, types
  inconnus, ligne invalide, `<synthetic>`, origines non humaines).
- `GitCliHistorique` testé sur un dépôt git temporaire créé par le test
  (branches, merge, commit dupliqué par cherry-pick).
- ArchUnit : domaine sans dépendance, application sans adaptateur ; presentation, persistance et source séparés (D-0019).
- Chaque test cite l'identifiant du CA qu'il vérifie dans son nom d'affichage.
- Tests bout à bout : à définir à l'étape dédiée.
- Dans les scénarios, « le fichier `<projet>/<date>.md` dans le dossier
  central » désigne `<dossier central>/rapports/<projet>/<date>.md` : les
  rapports restent dans `rapports/` (D-0005). C'est le code d'étapes qui fait
  cette traduction ; les scénarios ne changent pas (décision de l'utilisateur,
  2026-12-09).

- **Exception à « un scénario par CA » : rapportHebdo-RG-0010-CA-04** (projet à
  la racine d'un lecteur). Le code d'étapes transpose les chemins Windows sous
  un dossier temporaire (`D:\` devient `<racine>/disques/D`), qui n'est jamais
  une racine de lecteur ; et Windows ignorant la casse, `D/` passerait pour
  `d/` : le scénario serait un faux vert. Le CA est couvert par le test
  unitaire `FichiersDepotRapportsTest.projet_a_la_racine_d_un_lecteur`, qui
  utilise une vraie racine sans rien y écrire (décision de l'utilisateur,
  2026-12-09).
- **Même exception pour rapportHebdo-RG-0010-CA-05** (suffixe numérique quand
  tous les préfixes sont pris) : transposé, `D:\api` remonterait vers
  `D-api`, `disques-D-api`… sans jamais épuiser les parents à la lettre du
  lecteur, et `D-api` se confondrait avec `d-api`. Couvert par des tests
  unitaires de `FichiersDepotRapportsTest` sur un vrai `D:\api`, sans rien y
  écrire (décision de l'utilisateur, 2026-12-09).

## Questions ouvertes

- [x] **Q-T1** (RG-0002, RG-0012 — **retour au cadrage fonctionnel**) :
  tranchée → RG-0002 réécrite selon la proposition ci-dessous, repassée en
  brouillon dans la fiche, en attente de validation. Détail :
  une session n'a pas un répertoire unique. Observé : 61 sessions passent par
  57 répertoires distincts, Claude se déplace dans les sous-dossiers en cours
  de route (`satisfactory-copilot\copilot-web\src\app\...`, et même
  `node_modules`). RG-0002 (« le répertoire de travail est ce répertoire ou un
  sous-répertoire ») ne dit pas lequel compte, et RG-0012 doit savoir à quel
  projet rattacher chaque session. Proposition : **le projet d'une session est
  son répertoire de lancement** (celui de sa première entrée, qui est aussi
  celui qui nomme le dossier de stockage), ramené à la racine du dépôt git qui
  le contient s'il y en a un. Vérifié : les répertoires de lancement des 61
  sessions retombent exactement sur 6 dossiers (satisfactory-copilot 33,
  claude 11, emploie 8, bibliotheque-api 7, dev-journal 1, loldle 1).
  Conséquence : les 11 sessions lancées depuis
  `D:\dev\claude` (dossier parent de plusieurs projets) forment leur propre
  projet « claude ».
- [x] **Q-T2** (RG-0010) : tranchée → préfixe par le parent en cas de
  collision ; RG-0010 complétée et repassée en brouillon. Pour que le nom reste
  stable, `FichiersDepotRapports` tient un registre `projets.properties`
  (chemin du projet → nom de sous-dossier) dans le dossier central ; un nom
  n'y est attribué qu'une fois. Énoncé initial : deux projets au même nom de répertoire
  (`D:\a\api` et `D:\b\api`) écriraient dans le même sous-dossier.
  Proposition : nom du répertoire, et en cas de collision on préfixe par le
  répertoire parent (`a-api`, `b-api`). Touche aussi la fiche fonctionnelle.
- [x] **Q-T3** : D-0001 à D-0009 retenues par l'utilisateur.
