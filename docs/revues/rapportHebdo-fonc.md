# rapportHebdo — Revue fonctionnelle

**Date :** 2026-12-09
**Branche / commit relu :** feat/rapportHebdo @ 12b375d
**Outils :** build ✓ · tests ✓ (208) · scénarios 32/32 · ArchUnit ✓

## Synthèse

| gravité | corrigé | accepté | rejeté | à discuter |
|---|---|---|---|---|
| bloquant | 0 | 0 | 0 | 0 |
| majeur | 1 | 0 | 0 | 0 |
| mineur | 0 | 1 | 0 | 0 |

## Constats

### rapportHebdo-FONC-01 — Rapports lisibles, mais pas exploitables pour créer des skills ou des agents

- **Gravité :** mineur (à revoir avec l'utilisateur)
- **Catégorie :** resultat-inutile
- **Localisation :** fonctionnalité entière ; fiche, section « Hors périmètre »
- **Constat :** à la lecture des rapports réels, l'utilisateur les trouve
  bons pour un humain. Il doute qu'ils lui servent demain à créer ses skills
  et ses agents, ce qui est le but de dev-journal (« façonner Claude »). Les
  rapports donnent un inventaire (sessions, prompts, tokens, coût, commits),
  pas ce qui s'est mal passé ni ce qui revient d'une session à l'autre. Les
  matières qui le permettraient sont hors périmètre de la v1 : détection des
  recadrages, refus, interruptions et reverts, et proposition de règles
  CLAUDE.md ou de skills.
- **Preuve :** non démontré (jugement d'utilité, recette réelle du
  2026-12-09).
- **Décision :** accepté par l'utilisateur le 2026-12-09 : la v1 est mergée
  comme inventaire (elle garde chaque semaine une trace que la purge à 30 jours
  de Claude Code effacerait) ; la matière utile aux skills et aux agents fera
  l'objet d'une fonctionnalité suivante, à cadrer à l'étape 1.
- **Décision importante requise :** oui, fonctionnelle ; tranchée.

### rapportHebdo-FONC-02 — Prompts et appels recopiés d'une session à l'autre comptés deux fois

- **Gravité :** majeur
- **Catégorie :** regle-mal-interpretee
- **Localisation :** `JsonlSourceSessions.lire` (chaque fichier lu seul, aucun
  dédoublonnage entre fichiers) ; RG-0003, RG-0004, RG-0005.
- **Constat :** ajouté le 2026-12-09 sur master @ c222f53, après le merge.
  Les sessions issues de `fork`, `clear` et `launch` recopient des entrées de
  leur source, avec le même `uuid`, le même `timestamp` et, pour un appel, le
  même `requestId` (`docs/session-format.md`, « Sessions liées et entrées
  recopiées »). Chaque fichier étant lu seul, une entrée recopiée compte dans
  chaque session qui la contient :
  - un prompt humain tapé une fois compte comme deux prompts (RG-0004 : un
    prompt est un message *tapé* par l'utilisateur) ;
  - un appel au modèle compte deux fois dans le total de la semaine (RG-0005 :
    « chaque appel est compté une seule fois »).

  Conséquences sur RG-0003 et RG-0006, déduites de la lecture du code, non
  démontrées par un test : une session dérivée dont les seuls prompts de la
  semaine sont recopiés apparaît dans la semaine ; une session dérivée d'une
  source plus ancienne a des prompts recopiés hors de la semaine, est donc
  signalée « à cheval » et son coût devient « non répartissable », exclu du
  total.

  Exposition sur les vraies sessions (comptes seulement, 2026-12-09) :
  1 462 `uuid` dans plusieurs fichiers sur 34 631, dont 51 prompts humains et
  722 morceaux d'appels ; 319 `requestId` dans plusieurs fichiers sur 7 299.
- **Preuve :** deux tests rouges dans `JsonlSourceSessionsTest` (session
  source + session dérivée par `fork`, synthétiques) :
  `prompt_recopie_dans_une_session_derivee` (somme des prompts des sessions de
  la semaine : 3 au lieu de 2) et `appel_recopie_dans_une_session_derivee`
  (tokens en sortie de la semaine : 1 040 au lieu de 540). Non commités :
  aucun commit avec un test unitaire rouge (D-0012). Le 2026-12-10, la
  correction étant placée dans `RattachementProjet` (cadrage technique,
  RG-0013), ces deux preuves y sont reprises dans la liste des tests
  (`docs/tests/rapportHebdo.md`), et les scénarios RG-0013-CA-01 et CA-02,
  rouges, montrent le double compte de bout en bout.
- **Décision :** corrigé le 2026-12-10 sur `feat/recadrages` (commits
  `fd8b33f` et `206e128`, règle du domaine de `456e891` à `32d7bfc`),
  par rapportHebdo-RG-0013 ; build vert, scénarios 36/36. Historique :
  à discuter, puis option 1 choisie par l'utilisateur le
  2026-12-09 ; rédigée en rapportHebdo-RG-0013 (`brouillon`, 4 CA), à valider
  avant toute implémentation. Le coût n'est pas concerné : une session
  dérivée n'hérite pas du cumul de sa source (vérifié sur les vraies sessions).
  Sur les vraies sessions, les 3 groupes de fichiers qui partagent des entrées
  ont chacun une seule session d'origine désignée par `derived-from`, et leurs
  premiers horodatages sont égaux : l'horodatage seul ne départage pas.
- **Décision importante requise :** oui, fonctionnelle. Corriger demande de
  dire **à quelle session** appartient une entrée recopiée, ce que les RG
  validées ne disent pas ; les options changent ce que montre chaque session :
  1. à la session où elle apparaît en premier (horodatage du fichier, ou lien
     `derived-from`) ; la session dérivée ne montre que ses propres prompts et
     appels ;
  2. à toutes, mais le total de la semaine ne compte chaque `uuid` qu'une
     fois (les chiffres par session ne s'additionnent plus) ;
  3. ignorer les entrées recopiées seulement pour l'appartenance à la semaine
     et le statut « à cheval » (RG-0003).

  RG-0003, RG-0004 et RG-0005 sont `vérifiées` ; préciser l'une d'elles la
  fait repasser en `brouillon`. La fonctionnalité étant mergée, la correction
  se ferait sur la branche de la fonctionnalité qui la porte (workflow,
  « Une fonctionnalité qui en touche une autre ») ; recadrages-RG-0007 pose
  déjà le dédoublonnage par `uuid`.

## Fidélité des scénarios (revue fonctionnelle)

34 CA, 32 scénarios. Chaque CA a été comparé à son scénario (sens et données
significatives). « Aucun » : même sens, mêmes données ; les données ajoutées
par le scénario (heures, nombre de résultats d'outils…) ne changent pas le
sens.

| CA | écart constaté | jugement utilisateur |
|---|---|---|
| RG-0001-CA-01 | Aucun. | Fidèle (2026-12-09). |
| RG-0001-CA-02 | Aucun ; le scénario fixe la date du jour au 16 décembre, que le CA ne donne pas. | Fidèle (2026-12-09). |
| RG-0001-CA-03 | Aucun. | Fidèle (2026-12-09). |
| RG-0002-CA-01 | Aucun. | Fidèle (2026-12-09). |
| RG-0002-CA-02 | Aucun. | Fidèle (2026-12-09). |
| RG-0002-CA-03 | Aucun. | Fidèle (2026-12-09). |
| RG-0003-CA-01 | Aucun ; les « messages » du CA sont 12 résultats d'outils. | Fidèle (2026-12-09). |
| RG-0003-CA-02 | Aucun. | Fidèle (2026-12-09). |
| RG-0003-CA-03 | Aucun. | Fidèle (2026-12-09). |
| RG-0004-CA-01 | Aucun. | Fidèle (2026-12-09). |
| RG-0005-CA-01 | Aucun. | Fidèle (2026-12-09). |
| RG-0005-CA-02 | Aucun. | Fidèle (2026-12-09). |
| RG-0006-CA-01 | Aucun. | Fidèle (2026-12-09). |
| RG-0006-CA-02 | Aucun ; le scénario précise les montants et vérifie aussi le total (4,00 $). | Fidèle (2026-12-09). |
| RG-0006-CA-03 | Partiel : le CA dit que la session à cheval est exclue du total **et**, si elle est seule, que le total est « non disponible ». Le scénario ne montre que le second cas ; l'exclusion d'une session à cheval parmi d'autres n'est vérifiée que par les tests unitaires. | Acceptable tel quel (2026-12-09). |
| RG-0007-CA-01 | Aucun. | Fidèle (2026-12-09). |
| RG-0007-CA-02 | Aucun. | Fidèle (2026-12-09). |
| RG-0008-CA-01 | Aucun. | Fidèle (2026-12-09). |
| RG-0008-CA-02 | Aucun. | Fidèle (2026-12-09). |
| RG-0008-CA-03 | Aucun. | Fidèle (2026-12-09). |
| RG-0009-CA-01 | Aucun. | Fidèle (2026-12-09). |
| RG-0009-CA-02 | Aucun. | Fidèle (2026-12-09). |
| RG-0010-CA-01 | Aucun. | Fidèle (2026-12-09). |
| RG-0010-CA-02 | Aucun. | Fidèle (2026-12-09). |
| RG-0010-CA-03 | Aucun. | Fidèle (2026-12-09). |
| RG-0010-CA-04 | Pas de scénario (faux vert inévitable) : test unitaire, exception validée et consignée au cadrage. | Fidèle (2026-12-09). |
| RG-0010-CA-05 | Pas de scénario, même raison : tests unitaires, exception validée. | Fidèle (2026-12-09). |
| RG-0011-CA-01 | Aucun ; la date du jour, dont dépend la durée, est implicite dans le CA comme dans le scénario (le code d'étapes la fixe au 9 décembre 2026). | Fidèle (2026-12-09). |
| RG-0011-CA-02 | Même remarque que CA-01. | Fidèle (2026-12-09). |
| RG-0011-CA-03 | Aucun. | Fidèle (2026-12-09). |
| RG-0012-CA-01 | Aucun. | Fidèle (2026-12-09). |
| RG-0012-CA-02 | Aucun ; « machine éteinte du 12 au 22 » est rendu par l'absence de rapport et un lancement le mardi 22 à 09:00. | Fidèle (2026-12-09). |
| RG-0012-CA-03 | Aucun. | Fidèle (2026-12-09). |
| RG-0012-CA-04 | Aucun. | Fidèle (2026-12-09). |

## Recette réelle (revue fonctionnelle)

Lancée le 2026-12-09 avec `target/dev-journal.jar`, sur le dossier central
réel `~/.dev-journal` (choix de l'utilisateur). Données : 227 fichiers de
session (381 Mo) dans `~/.claude/projects`, du 13 novembre au 9 décembre 2026.

**Ce qui a été lancé**

- `rapport --projet D:\dev\claude\dev-journal` : semaine se terminant le
  6 décembre, vide (0 session, 0 commit). C'est juste : le projet a commencé
  le 9 décembre (premier commit à 03:43).
- `rapport --projet D:\dev\claude\dev-journal --semaine 2026-12-13`, la
  semaine en cours : 5 sessions (3 à cheval), coût 37,80 $ sur 3 sessions
  sur 5, 282 commits ; 3,8 s.
- `programme` : 10 rapports produits, sur 6 projets et 4 semaines (15 novembre
  au 6 décembre), sans échec, sans journal ; 32 s.

**Contrôles faits par Claude**

- Aucune ligne ignorée ni aucun fichier de session illisible dans les
  11 rapports.
- « pas de dépôt git » dans les 7 rapports de `claude`, `bibliotheque-api`,
  `emploie` et `loldle` : vérifié, aucun n'est un dépôt git.
  `satisfactory-copilot` (39, 125 et 96 commits) et `dev-journal` listent
  leurs commits.
- Le registre attribue un sous-dossier par projet, sans collision.

**Mesure pour rapportHebdo-TECH-08 et TECH-09**

Chaque rapport relit toutes les sessions : environ 3,2 s par rapport pour
381 Mo. Le premier lancement, qui rattrape 4 semaines, a pris 32 s. Un
lancement hebdomadaire ordinaire produit un rapport par projet actif, soit
environ 10 à 15 s pour 3 ou 4 projets, sans personne devant l'écran. La
durée croît avec le volume des sessions, que Claude Code purge au bout de
30 jours.

**Observations de l'utilisateur**

Justes et lisibles pour un humain ; peu exploitables pour créer des skills et des agents (rapportHebdo-FONC-01, accepté : fonctionnalité suivante à cadrer).

### Recette de rapportHebdo-RG-0013 (FONC-02), 2026-12-10

Lancée sur les vraies sessions (`~/.claude/projects`), avec deux dossiers
centraux temporaires (`DEV_JOURNAL_DOSSIER`, D-0016), pour ne pas toucher à
`~/.dev-journal`. « Avant » : jar de `master` @ c222f53 ; « après » : jar de
`feat/recadrages` @ f58c5d9. Commandes : `programme`, puis
`rapport --semaine 2026-12-13` pour dev-journal, satisfactory-copilot et
emploie. Les deux versions produisent les mêmes 13 rapports, en 45 s et 46 s.

**Écarts (3 rapports sur 13 ; les 10 autres sont identiques)**

| rapport | session concernée | prompts avant → après | effet |
|---|---|---|---|
| dev-journal, 13 déc. | session issue d'un fork | 13 → 1 | tokens de la semaine : 1 230 120 → 1 155 596 en sortie |
| satisfactory-copilot, 22 nov. | session issue d'un `clear`, coût 0,00 $ | 16 → 0 | la session disparaît (3 → 2 sessions) ; coût total inchangé (78,25 $), porté par 2 sessions sur 2 |
| satisfactory-copilot, 29 nov. | session issue d'une autre, à cheval | 30 → 7 | reste à cheval (ses propres prompts) ; tokens : 1 850 780 → 1 798 825 en sortie |

**Contrôles faits par Claude**

- 12 + 16 + 23 = **51 prompts** retirés : exactement les 51 prompts humains
  recopiés comptés sur les mêmes sessions le 2026-12-09 (FONC-02).
- Les coûts des sessions ne changent pas (RG-0006 non concernée) ; seul le
  nombre de sessions du total change quand une session disparaît.
- Les rapports produits restent dans le dossier temporaire de la session,
  hors du dépôt.

**Observations de l'utilisateur**

Rapports corrigés jugés justes (2026-12-10).

---

# Revue fonctionnelle de RG-0013 (entrées reprises)

**Date :** 2026-12-10
**Branche / commit relu :** feat/recadrages @ db1b05d (après la revue technique)
**Outils :** build ✓ · tests ✓ (236) · scénarios 37/37 (après l'ajout de FONC-03) · ArchUnit ✓ · `LivraisonIT` ✓

## Synthèse

| gravité | corrigé | accepté | rejeté | à discuter |
|---|---|---|---|---|
| bloquant | 0 | 0 | 0 | 0 |
| majeur | 0 | 0 | 0 | 0 |
| mineur | 1 | 0 | 0 | 0 |

Un scénario ajouté (ajout pur, étiqueté `@rapportHebdo-RG-0013-CA-03`) ;
aucun scénario existant modifié.

## Fidélité des scénarios

| CA | scénario | écart |
|---|---|---|
| CA-01 | « Les prompts repris par une session dupliquée restent à la session d'origine » | aucun |
| CA-02 | « Un appel repris par une session dupliquée ne compte qu'une fois dans la semaine » | le scénario ajoute un prompt humain à A et à B, absent du CA : sans prompt dans la semaine, une session n'est pas listée (RG-0003). Donnée de mise en place, sans effet sur le sens |
| CA-03 | « Une session vidée n'apparaît que dans la semaine de ses propres prompts » | « sans être signalée « à cheval » » n'était pas vérifié : FONC-03 |
| CA-04 | « Si la session d'origine n'est plus disponible, les entrées reprises comptent dans la session dupliquée » | aucun (A est supprimée après la copie, comme une session purgée) |

Les autres cas de la règle (chaîne de sessions, origine dans un autre projet,
aucun lien, départage) ne sont pas des CA : ils sont couverts par les tests
unitaires (`docs/tests/rapportHebdo.md`).

## Constats

### rapportHebdo-FONC-03 — CA-03 : « pas à cheval » non vérifié par son scénario

- **Gravité :** mineur
- **Catégorie :** scenario-infidele
- **Localisation :** `rapportHebdo.feature` (RG-0013-CA-03) ; étape
  « le rapport de la semaine se terminant le … liste la session … avec N
  prompts humains » (`EtapesRapportHebdo`)
- **Constat :** sans le suffixe « , signalée « à cheval » », l'étape vérifie
  que le détail de la session *contient* « 1 prompt humain » : elle passe
  aussi si la session est signalée à cheval. La seconde moitié du `Alors` de
  CA-03 n'était donc pas vérifiée.
- **Preuve :** lecture de l'étape (`contains`, pas d'égalité).
- **Décision :** corrigé par ajout d'un scénario « Une session vidée n'est
  pas signalée « à cheval » à cause des prompts repris » et d'une étape
  « … ne signale pas la session … « à cheval » ». Vert d'emblée : le code
  était juste. Le scénario CA-03 existant et son étape ne sont pas modifiés.
- **Décision importante requise :** non

## Recette réelle

Faite le 2026-12-10 sur `feat/recadrages` @ f58c5d9 et jugée juste par
l'utilisateur (section précédente). Depuis, la revue technique a changé
le code sans changer le résultat sur les vraies sessions : TECH-17 et TECH-19
sont des refactors ; TECH-18 ne joue que sur un `uuid` ou un `requestId`
vide, et aucun fichier de `~/.claude/projects` n'en contient (vérifié le
2026-12-10). La recette n'est pas refaite.

## Hors périmètre

Respecté : le coût (RG-0006) n'est pas dédoublonné, comme le prévoit
RG-0013 ; aucune autre RG n'est touchée ; pas de sous-agent, pas de
nouvelle bibliothèque.

---

# Revue fonctionnelle de RG-0010 (noms réservés en `_`)

**Date :** 2026-12-10
**Branche / commit relu :** feat/recadrages @ 730c066 (après la revue technique)
**Outils :** build ✓ · tests ✓ (241) · scénarios 38/38 · ArchUnit ✓ · PIT : aucun mutant survivant sur `pris` (revue technique)

## Synthèse

| gravité | corrigé | accepté | rejeté | à discuter |
|---|---|---|---|---|
| bloquant | 0 | 0 | 0 | 0 |
| majeur | 0 | 0 | 0 | 0 |
| mineur | 0 | 0 | 0 | 0 |

Aucun constat. Un scénario ajouté pendant l'implémentation (ajout pur,
`@rapportHebdo-RG-0010-CA-06`) ; aucun scénario existant modifié.

## Fidélité des scénarios

| CA | scénario | écart |
|---|---|---|
| CA-06 | « Un projet dont le nom commence par « _ » ne reçoit pas un nom réservé » | aucun : même projet (`D:\dev\_outils`), même sous-dossier attendu (`dev-_outils`). « Dont aucun rapport n'a encore été produit » est assuré par le dossier central vide du scénario ; la session ajoutée est une donnée de mise en place (sans session, pas de rapport à ranger) |

CA-01 à CA-05 n'ont pas changé ; leur fidélité a été jugée le 2026-12-09.
Les autres cas de l'ajout (nom préfixé encore en `_`, racine de lecteur,
collision, nom déjà au registre gardé) sont couverts par les tests unitaires
(`docs/tests/rapportHebdo.md`).

## Recette réelle

Faite le 2026-12-10 avec `target/dev-journal.jar` de `feat/recadrages`, sur
les vraies sessions (`~/.claude/projects`), dans un dossier central
temporaire (`DEV_JOURNAL_DOSSIER`, D-0016) pour ne pas toucher à
`~/.dev-journal`.

- Aucune session réelle n'a été lancée depuis un répertoire commençant par
  `_` (0 sur 128 répertoires de travail distincts), et le registre réel ne
  contient aucun nom en `_` : la décision « un nom en `_` déjà attribué est
  gardé » n'a pas de cas réel.
- `programme` : sans échec, 42 s ; le registre produit attribue aux 5 projets
  exactement les noms du registre réel (`claude`, `bibliotheque-api`,
  `loldle`, `satisfactory-copilot`, `emploie`). dev-journal n'y figure pas :
  ses sessions commencent le 9 décembre, après la dernière semaine
  complète.
- `rapport --projet D:\dev\_essai` (répertoire inexistant) : rapport écrit
  dans `dev-_essai`, nom enregistré au registre.

## Hors périmètre

Respecté : seuls RG-0010 et ses livrables sont touchés (`FichiersDepotRapports`,
ses tests, le `.feature`, la fiche, le cadrage technique, la liste des
tests) ; rien de recadrages n'est implémenté (pas d'écriture dans
`_recadrages`) ; aucun nom déjà attribué n'est changé.
