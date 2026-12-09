# rapportHebdo — Revue fonctionnelle

**Date :** 2026-12-09
**Branche / commit relu :** feat/rapportHebdo @ 12b375d
**Outils :** build ✓ · tests ✓ (208) · scénarios 32/32 · ArchUnit ✓

## Synthèse

| gravité | corrigé | accepté | rejeté | à discuter |
|---|---|---|---|---|
| bloquant | 0 | 0 | 0 | 0 |
| majeur | 0 | 0 | 0 | 0 |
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
