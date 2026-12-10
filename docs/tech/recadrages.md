# recadrages — Cadrage technique

**Statut :** brouillon (format du relevé complété le 2026-12-10, recadrages-TECH-07 ; à revalider)
**Fiche fonctionnelle :** [features/recadrages.md](../features/recadrages.md) (validée)
**Décisions appliquées :** D-0001 à D-0020 et D-0022 ([decisions.md](../decisions.md)).

## Architecture

Même hexagone que rapportHebdo (D-0001, D-0019). La détection des signaux
est une règle métier : elle se fait dans le domaine, sur un modèle neutre des
échanges d'une session. Seule la traduction du format JSONL (reconnaître un
refus, un code de sortie, une interruption) reste dans l'adaptateur, comme
pour rapportHebdo. Les classes propres à recadrages vont dans des
sous-packages `recadrages` (D-0022), pour ne pas les mêler à celles de
rapportHebdo.

```
domaine/recadrages/     pur, aucune I/O
  Periode                              N semaines consécutives (RG-0001)
  JournalSession                       une session vue comme suite d'échanges
  Echange (scellé)                     Prompt, Reponse, AppelOutil, ResultatOutil, Interruption
  Resultat (scellé)                    Reussi, Erreur, EchecCommande, Refus, Interrompu
  Position                             fichier de session + numéro de ligne
  Normalisation                        casse, accents, découpage en mots (RG-0002, RG-0006)
  Marqueurs                            recadrage par le texte (RG-0002)
  Detection                            une session → ses occurrences (RG-0002 à RG-0005, RG-0014)
  InstructionsRepetees                 groupes de prompts proches (RG-0006)
  Programme                            programme lancé d'une commande (RG-0014)
  Revert                               commit d'annulation (RG-0008)
  Occurrence, Contexte                 occurrence datée et son extrait (RG-0010)
  Motif, Regroupement                  clés et tri (RG-0009)
  Masquage, Texte                      secrets masqués, troncature signalée (RG-0015, RG-0010)
  Releve                               contenu calculé, indépendant du format (RG-0011)
domaine/                partagé avec rapportHebdo
  EntreesReprises                      généralisée, sans changement de comportement (RG-0007, D-0022)
  Commit                               + hash complet et message complet (RG-0008, D-0022)
application/recadrages/
  ProduireReleve                       période, sessions, détection, relevé, conservation
  ReglagesReleve                       paramètres (marqueurs, mots vides, seuils, limites)
  ReleveProduit                        fichier, anciens supprimés, non supprimés
  port/SourceJournaux                  LectureJournaux : journaux lisibles + nb de fichiers illisibles
  port/DepotReleves                    écrire / lister / supprimer
  port/MiseEnFormeReleve               Releve → texte
presentation/cli/
  CommandeRecadrages                   dev-journal recadrages [--semaines N] [--semaine AAAA-MM-JJ]
persistance/
  fichiers/FichiersDepotReleves        <dossier central>/rapports/_recadrages/
  markdown/MarkdownReleve
source/
  sessions/JsonlSourceJournaux         lecture des sessions en journaux d'échanges
  sessions/LectureJsonl                reconnaissances communes aux deux lecteurs (D-0022)
  config/ConfigurationProperties       + réglages de recadrages
```

Ports réutilisés : `HistoriqueGit` (reverts, racine des dépôts) et
`RattachementProjet.projetDesigne` (projet d'une session, RG-0002 de
rapportHebdo).

**Commande.** `dev-journal recadrages [--semaines <N>] [--semaine <AAAA-MM-JJ>]`.
`--semaine` désigne la dernière semaine de la période comme dans `rapport`
(une date quelconque est ramenée à la fin de sa semaine) ; sans elle, la
dernière semaine complète. `--semaines` est lu comme du texte par la commande
et converti par `ReglagesReleve` : illisible, nul ou négatif, il donne 4 et un
avertissement, et le relevé est produit (RG-0001-CA-02). L'écran affiche les
avertissements, puis le nombre de relevés supprimés, puis le chemin du relevé,
toujours en dernière ligne, comme `rapport`. Le lancement programmé
(`programme`) n'est pas touché (RG-0013).

## Matrice de couverture

| RG | Composants |
|---|---|
| RG-0001 Période | `Periode` (sur `Semaine`) ; `ReglagesReleve` (nombre de semaines) ; `CommandeRecadrages` ; `ProduireReleve` (sessions analysées, plus ancien prompt) |
| RG-0002 Recadrage par le texte | `Normalisation`, `Marqueurs`, `Detection` ; `ReglagesReleve` (liste) ; origine des entrées (`EntreesReprises`) pour le premier prompt |
| RG-0003 Interruption | `JsonlSourceJournaux` (reconnaissance) → `Interruption`, `Interrompu` ; `Detection` (outil en cours, prompt rattaché) |
| RG-0004 Refus | `JsonlSourceJournaux` (origine, hook, catégorie, message) → `Refus` ; `Detection` |
| RG-0005 Erreur d'outil | `JsonlSourceJournaux` → `Erreur` ; `Detection` |
| RG-0006 Instruction répétée | `Normalisation`, `InstructionsRepetees` ; `ReglagesReleve` (mots vides, seuils) |
| RG-0007 Session reprise | `EntreesReprises` (généralisée) ; `ProduireReleve` (dédoublonnage avant détection) |
| RG-0008 Revert | `GitCliHistorique` (hash et message complets) ; `Commit` ; `Revert` |
| RG-0009 Motif | `Motif`, `Regroupement` |
| RG-0010 Contexte | `Position` ; `Contexte` ; `Texte` (troncature) ; `ReglagesReleve` (limites) |
| RG-0011 Fichier | `FichiersDepotReleves` ; `MarkdownReleve` ; `Releve` (mode d'emploi, synthèse) ; `ProduireReleve` (conservation) |
| RG-0012 Tolérance | `JsonlSourceJournaux` (via `LectureJsonl`, mêmes comptes que rapportHebdo) ; « inconnue » dans `MarkdownReleve` |
| RG-0013 Lancement | `CommandeRecadrages` seulement ; `LancementProgramme` inchangé |
| RG-0014 Commande en échec | `JsonlSourceJournaux` (code de sortie, sortie) → `EchecCommande` ; `Programme` |
| RG-0015 Masquage | `Masquage`, appliqué par `Releve` à tout texte copié d'une session ou de git |

## Algorithmes et cas limites

**Lecture (RG-0003 à RG-0005, RG-0012, RG-0014).** Observé le 2026-12-10 sur
73 sessions (`docs/session-format.md`). Chaque entrée retenue garde sa
`Position` (chemin du fichier, numéro de ligne physique à partir de 1), son
horodatage et son `uuid`. Traduction :
- prompt humain : même reconnaissance que rapportHebdo-RG-0004, texte complet ;
- bloc `text` d'une entrée `assistant` → `Reponse` ; bloc `tool_use` →
  `AppelOutil(id, nom, cible)` ;
- bloc `tool_result`, relié à son appel par `tool_use_id` :
  - entrée avec `permissionDecision.decision == "reject"` → `Refus`, quelle
    que soit la valeur de `is_error`. Origine par `reasonType` : `hook`,
    `classifier`, `safetyCheck`. Entrée avec `toolDenialKind ==
    "user-rejected"` (sans `permissionDecision`, observé le 2026-12-10) →
    `Refus` d'origine utilisateur ; le marqueur `[Request interrupted by
    user for tool use]` qui le suit n'est pas une interruption.
    Hook : le nom du fichier du dernier argument de la commande entre
    crochets (`PreToolUse:Bash hook error: [node "…/bloquer-git.js"]: …` →
    `bloquer-git`), le message étant ce qui suit `]: `. Un message de hook
    sans commande entre crochets (observé : 1 sur 21) donne un hook
    « inconnu » et le message entier. Classifieur : la catégorie entre
    crochets après `Reason:`.
  - `is_error` et texte commençant par `Exit code <n>` → `EchecCommande(n,
    sortie)`, la sortie étant ce qui suit la première ligne (134 cas sur 216,
    tous de cette forme) ;
  - commande dont une `<task-notification>` (entrée `queue-operation`,
    reliée par `tool-use-id`) a le statut `killed` → `Interrompu` (Q-T1,
    décision de l'utilisateur du 2026-12-10), même si son résultat est un
    `Exit code` ; un `tool_result` en erreur suivi de `[Request interrupted
    by user for tool use]` sans `toolDenialKind == "user-rejected"` →
    `Interrompu` aussi (forme non observée, par analogie) ;
  - autre `is_error` → `Erreur(message)`, sans les balises
    `<tool_use_error>` ; le message « la session s'est terminée avant la fin
    de l'outil » (`[Tool call interrupted: the session ended…`) en est une :
    ce n'est pas l'utilisateur qui arrête Claude ;
  - sinon `Reussi` (non conservé au-delà de l'appel).
- texte commençant par `[Request interrupted by user` dans une entrée `user`
  → `Interruption` (2 observées, variante « for tool use » comprise).
- Cible d'un outil : `command`, sinon `file_path`, `notebook_path`, `path`,
  `pattern`, `url`, `query`, dans cet ordre ; aucun → « inconnue ».

Volume observé : 250 000 caractères de prompts, 1,6 million de réponses,
180 000 de messages d'erreur. Les journaux gardent donc leurs textes entiers
en mémoire ; les entrées d'outils réussis ne gardent que l'appel.
`LectureJsonl` porte ce qui est commun avec `JsonlSourceSessions` (prompt
humain, `cwd`, titres, `derived-from`, lignes ignorées, fichiers illisibles),
pour que les deux lectures ne divergent pas (D-0022).

**Période et sessions analysées (RG-0001).** Fin = fin de la semaine désignée
(ou dernière complète) ; début = début de la semaine se terminant N−1 semaines
plus tôt, calculé en dates locales (`Semaine.seTerminantLe`, jamais
N × 7 × 24 h : changements d'heure). Les entrées reprises sont d'abord
dédoublonnées (RG-0007) ; une session est analysée si un de ses prompts
humains, après dédoublonnage, est dans la période. Le plus ancien prompt
humain affiché est le plus ancien des sessions analysées, toutes dates
confondues (il peut précéder la période : c'est alors la preuve qu'elle est
couverte). Une occurrence n'est relevée que si son horodatage est dans la
période ; un revert, sur sa date d'auteur.

**Entrées reprises (RG-0007, RG-0002).** `EntreesReprises` est généralisée
pour donner la session d'origine de tout identifiant d'entrée, avec la règle
de rapportHebdo-RG-0013 (lien `derived-from`, puis entrée la plus ancienne,
puis plus petit identifiant). Une occurrence n'est gardée que dans la session
d'origine de son entrée, avec la position dans le fichier de cette session.
Une session « recopie » si au moins une de ses entrées a pour origine une
autre session : son premier prompt humain n'est alors pas exclu des
recadrages (RG-0002-CA-05). Le premier prompt humain d'une session est le
premier de son fichier, avant dédoublonnage.

**Normalisation (RG-0002, RG-0006).** Minuscules (`Locale.ROOT`),
décomposition NFD, marques diacritiques retirées ; un mot est une suite de
`Character.isLetterOrDigit` ; tout le reste sépare. « je t'ai dit » donne
`je t ai dit`, « pourquoi as-tu » `pourquoi as tu`.

**Marqueurs (RG-0002).** Le marqueur et le prompt sont normalisés de la même
façon ; un marqueur est trouvé quand sa suite de mots apparaît telle quelle,
consécutivement, dans celle du prompt. « annule » trouve « annulé » (même mot
normalisé) mais pas « annuler » (autre mot). Les marqueurs trouvés sont
indiqués sous leur forme de la liste, dans l'ordre de la liste. Un prompt
rattaché à une interruption n'est pas relevé comme recadrage (RG-0003).

**Interruption (RG-0003).** Ce que Claude faisait : si l'interruption suit un
appel d'outil dont le résultat est `Interrompu` ou absent, cet outil et sa
cible ; sinon « réponse en cours ». Prompt rattaché : le premier prompt
humain qui suit dans la session, avant toute autre interruption. Un résultat
`Interrompu` n'est ni une erreur ni une commande en échec (RG-0005-CA-02).

**Instructions répétées (RG-0006).** Prompts humains de la période, après
dédoublonnage, triés par horodatage puis par identifiant de session. « Plus
de 200 mots » compte tous les mots, mots vides compris ; « au moins 4 mots
significatifs » et les 60 % portent sur les mots distincts après retrait des
mots vides : |A ∩ B| / |A ∪ B| ≥ 0,60. Comparaisons deux à deux, environ
900 prompts : négligeable. Mots vides par défaut (forme normalisée,
modifiables par paramètre) :
- français : a, ai, au, aux, avec, avant, apres, as, c, ca, ce, ces, cet,
  cette, d, dans, de, des, du, elle, elles, en, est, et, eu, il, ils, j, je,
  l, la, le, les, leur, leurs, lui, m, ma, mais, me, mes, moi, mon, n, ne, ni,
  nos, notre, nous, on, ou, par, pas, pour, qu, que, qui, s, sa, sans, se,
  ses, si, son, sur, t, ta, te, tes, toi, ton, tu, un, une, vos, votre, vous,
  y, ete, etre, sont, suis, es, sommes, etes, ont, avons, avez, plus, tout,
  tous, toute, toutes, bien, aussi, alors, donc, comme, deja, encore, ici,
  oui, ok ;
- anglais : a, an, and, are, as, at, be, but, by, can, do, for, from, has,
  have, i, if, in, is, it, its, me, my, no, not, of, on, or, our, so, that,
  the, their, them, then, there, this, to, us, was, we, were, what, when,
  which, who, will, with, you, your.

Vérifié sur RG-0006-CA-01 : les deux prompts donnent tous deux
{lance, tests, commiter, montre, resultat} (100 %) ; CA-03 : « oui, vas-y »
donne {vas}, moins de 4 mots.

**Programme lancé (RG-0014).** La commande est découpée en segments sur `&&`,
`||` et `;` hors guillemets. On saute les segments qui changent de répertoire
(`cd`, `cd /d`, `Set-Location`, `pushd`) et, en tête du segment retenu, les
mots `NOM=valeur`. Le premier mot restant, sans guillemets, est ramené au nom
de fichier (après le dernier `/` ou `\`), extension `.cmd`, `.exe`, `.bat`,
`.ps1`, `.sh` retirée, casse gardée. Commande vide ou faite seulement de
segments sautés : le premier mot de la commande. Affectations PowerShell
(Q-T3, RG-0014 complétée) : un segment dont le premier mot commence par `$`
et qui contient `=` est une affectation ; si ce qui suit `=` commence par une
lettre ou par `.`, `\`, `/` (un nom de commande ou un chemin), le programme
en est le premier mot, sinon le segment est sauté (`"utf-8"`, `'Stop'`,
nombres, `$autre`, `(`…`)`). Première ligne de la sortie : première ligne non vide après la ligne
`Exit code <n>` ; sortie vide → « inconnue ».

**Reverts (RG-0008).** `git log --all` lit en plus `%H` (hash complet) ; le
message complet (`%B`) l'était déjà. Un commit est un revert si son message
contient `This reverts commit <hex de 7 à 40>` ; le commit annulé est cherché
parmi les commits du dépôt par préfixe de hash ; introuvable → commit annulé
« inconnu ». Co-écrit par Claude : une ligne du message annulé qui commence
par `Co-Authored-By:` suivie de `Claude`, sans tenir compte de la casse. Un
revert qui cite plusieurs commits donne une seule occurrence, listant chaque
commit annulé. Dépôts lus : la racine git de chaque projet analysé, une fois
chacun.

**Motifs (RG-0009).** Clé par catégorie : refus → (origine, hook ou catégorie
du classifieur ; outil pour l'utilisateur ; rien pour la vérification de
sécurité) ; les refus de hook « inconnu » forment un seul motif. Erreur →
(outil, première ligne non vide du message). Commande en échec → programme.
Instruction répétée → le groupe. Autres → l'occurrence seule. Semaines
distinctes : la semaine (au sens de rapportHebdo-RG-0001) de chaque
occurrence. Tri : sessions décroissant, occurrences décroissant, dernière
occurrence la plus récente, puis clé du motif pour un ordre stable.

**Nom d'un projet (RG-0009, RG-0010).** Le nom du répertoire du projet ; si
deux projets du relevé ont le même nom, leur chemin complet. Le registre des
noms de rapportHebdo n'est ni lu ni écrit : un relevé ne doit pas attribuer
de nom à un projet sans rapport.

**Contexte (RG-0010).** Pour un recadrage ou une interruption : la dernière
`Reponse` qui précède dans la session (quelle que soit sa distance), et les
appels d'outils depuis le prompt humain précédent. Au-delà de 10 appels, les
10 **derniers** sont gardés (les plus proches du recadrage) et le nombre
total est indiqué : la fiche ne dit pas lesquels garder, choix de
l'utilisateur du 2026-12-10 (Q-T4). Date et heure affichées en heure locale, `AAAA-MM-JJ HH:MM`.

**Masquage et troncature (RG-0015, RG-0010).** Chaque texte copié d'une
session ou de git (prompts, réponses, cibles, commandes, messages, sorties,
messages de commit, titres) est masqué **avant** d'être tronqué, pour qu'un
secret coupé par la limite ne laisse pas sa moitié visible. La troncature ne
coupe jamais l'intérieur d'un « [secret masqué] » : elle s'arrête avant. La
longueur d'origine signalée est celle du texte de la session. Le nombre de
masquages compte les « [secret masqué] » présents dans le fichier écrit.
Ordre d'application : nom évocateur, puis jetons de forme connue, puis
suites de 32 caractères. Les métadonnées produites par le relevé
(identifiants, chemins de fichiers de session, hashes des commits cités) ne
passent pas par le masquage. Le message d'un revert cite le hash complet du
commit annulé : il y sera masqué (40 caractères hexadécimaux mêlant lettres
et chiffres) ; le commit annulé reste lisible, donné à part par son
identifiant court.

**Fichier (RG-0011).** `<dossier central>/rapports/_recadrages/AAAA-MM-JJ-<N>s.md`
: le dossier central de rapportHebdo-RG-0010 est `rapports/` dans le dossier
de D-0005, comme pour les scénarios de rapportHebdo. Écriture par fichier
temporaire puis déplacement atomique (rapportHebdo-TECH-07). Conservation :
`rapports.conservation.mois` ; supprimés, après l'écriture, les fichiers
`AAAA-MM-JJ-<N>s.md` (vraie date, N ≥ 1) dont la date de fin est
strictement antérieure à la date du jour moins la durée, sauf celui qui vient
d'être produit ; un fichier qu'un autre programme empêche de supprimer reste
et est compté à part (rapportHebdo-TECH-06).

**Format du relevé (RG-0011).** Format implémenté, reporté ici le 2026-12-10
à la demande de l'utilisateur. Écarts avec la proposition d'origine : les
recadrages par le texte ont la même forme que les autres catégories (un
titre de motif, puis une ligne d'occurrence et ses citations), au lieu d'un
bloc `R1` et d'une ligne `Session :` ; le nombre de masquages est sur une
ligne `Masquage :` à part, après l'avertissement, et non en fin de la ligne
`Lecture :`. Chaque ligne d'occurrence situe l'occurrence : date et heure
locales, projet, titre de la session (`<id>`), `<chemin du fichier>`, ligne.

```markdown
# Relevé des recadrages — 4 semaines se terminant le 2026-12-13

## Mode d'emploi

Période : du 2026-11-15 11:00 au 2026-12-13 11:00. 12 sessions, 3 projets.
Plus ancien prompt humain trouvé : 2026-11-19 09:30.
Lecture : 2 lignes ignorées, aucun fichier illisible.
Détection heuristique : faux positifs possibles, à écarter à la lecture.
Masquage : 1 secret masqué.
Règles :
- Recadrage par le texte : prompt humain, hors premier de sa session, contenant un marqueur (non, pas ça, …).
- Interruption : arrêt de Claude par l'utilisateur pendant une réponse ou un outil.
- Refus : action bloquée avant exécution, par un hook, le classifieur, une vérification de sécurité ou l'utilisateur.
- Erreur d'outil : appel qu'un outil n'a pas pu exécuter.
- Commande en échec : commande shell terminée avec un code de sortie non nul.
- Instruction répétée : prompts proches (au moins 4 mots significatifs, 60 % de mots communs, 200 mots au plus) dans au moins 2 sessions.
- Revert : commit dont le message contient « This reverts commit ».
- Extraits : 1 000 caractères par texte, 10 outils au plus.

## Synthèse

| Catégorie | Motifs | Occurrences | Sessions | Projets |
| --- | ---: | ---: | ---: | ---: |
| Recadrages par le texte | 1 | 1 | 1 | 1 |
…

### Les 10 motifs qui touchent le plus de sessions

1. Refus · hook bloquer-git — 3 sessions, 3 occurrences, plusieurs projets (dev-journal, emploie)

## Recadrages par le texte

### « non, garde le nom Semaine » — 1 occurrence, 1 session, 1 semaine, dev-journal

- 2026-12-08 14:02 · dev-journal · <titre> (`<id>`) · `<chemin du fichier>`, ligne 142 · marqueurs : non
  > **Prompt :** non, garde le nom Semaine
  > **Dernière réponse :** J'ai renommé la classe en SemaineForfait.
  > **Outils depuis le prompt précédent (2) :** Edit `src/Semaine.java` ; Bash `mvnw test`

## Interruptions

### pendant Bash `mvnw verify` — 1 occurrence, 1 session, 1 semaine, dev-journal

- 2026-12-10 10:01 · dev-journal · <titre> (`<id>`) · `<chemin du fichier>`, ligne 8 · pendant Bash `mvnw verify`
  > **Prompt rattaché :** pas le build complet, juste les tests
  > **Dernière réponse :** aucune
  > **Outils depuis le prompt précédent (1) :** Bash `mvnw verify`

## Refus

### hook bloquer-git — 3 occurrences, 3 sessions, 2 semaines, plusieurs projets (dev-journal, emploie)

- 2026-12-08 14:02 · dev-journal · <titre> (`<id>`) · `<chemin du fichier>`, ligne 12 · Bash `git push --force` · hook bloquer-git · « push forcé interdit »

## Erreurs d'outils

### Edit · le texte à remplacer est introuvable — 2 occurrences, 1 session, 1 semaine, dev-journal

- … · Edit `src/A.java` · « le texte à remplacer est introuvable »

## Commandes en échec

### mvnw — 2 occurrences, 2 sessions, 1 semaine, dev-journal

- … · `mvnw test` · code de sortie 1 · « [ERROR] Tests run: 3, Failures: 1 »

## Instructions répétées

### « lance les tests avant chaque commit » — 2 occurrences, 2 sessions, 1 semaine, dev-journal

- … · « lance les tests avant chaque commit »

## Reverts

### « Revert "feat: cache des sessions" » — 1 occurrence, 0 session, 1 semaine, dev-journal

- 2026-12-10 10:00 · dev-journal · `9b8c7d6` · annule `3f2a9c4` « feat: cache des sessions », co-écrit par Claude
```

Une information manquante est écrite « inconnue » ou « inconnu » (RG-0012) :
raison d'un refus, cible d'un outil, première ligne de sortie, commit annulé
absent du dépôt. Un texte tronqué finit par « … (tronqué, sur N caractères) ».

Texte de plusieurs lignes (recadrages-TECH-07, choix de l'utilisateur du
2026-12-10) : dans une citation (`> **Prompt :**`…), les lignes restent dans
la citation ; partout ailleurs (titre de motif, ligne d'occurrence, liste des
10 motifs), chaque saut de ligne est remplacé par « ⏎ », pour que le titre ou
la ligne reste sur une seule ligne : `### « non⏎garde le nom Semaine » — …`.

Une catégorie sans motif : son titre puis « aucun ». Nombres groupés à la
française, comme rapportHebdo.

**Réglages (RG-0001, RG-0002, RG-0006, RG-0010).** Le nombre de semaines est
une option de la commande (il change d'un lancement à l'autre). Les autres
sont dans `config.properties` (D-0005), lus par `ConfigurationProperties`,
chacun illisible → défaut + avertissement (comme rapportHebdo Q8) :
`recadrages.marqueurs` et `recadrages.mots-vides` (listes séparées par des
virgules, remplacent la liste par défaut), `recadrages.repetition.mots-min`
(4), `.part-min` (60, en %), `.mots-max` (200), `.sessions-min` (2),
`recadrages.extrait.caracteres` (1000), `recadrages.extrait.outils` (10).

**Performance.** Une seule lecture des sessions par relevé (~400 Mo, environ
3 s mesurés pour rapportHebdo). Un `git log` par dépôt analysé.

**Choix de la liste des tests (validés par l'utilisateur le 2026-12-10).**
Une session sans répertoire de lancement est analysée et comptée, sans
projet. Un résultat en erreur `Exit code 0` (non observé) est une erreur
d'outil. Le motif d'un revert compte 0 session.

## Stratégie de test

- TDD sur le domaine (`domaine/recadrages`) et `ProduireReleve`, ports simulés
  par des implémentations en mémoire, horloge injectée (D-0009).
- `JsonlSourceJournaux` testé sur des fichiers JSONL synthétiques reproduisant
  chaque forme observée : refus par hook avec et sans commande entre
  crochets, classifieur, vérification de sécurité, `Exit code`,
  `<tool_use_error>`, interruptions, entrées recopiées. Jamais de vraie
  session (règle 12) : les formes sont reconstruites, les textes inventés.
- Les tests existants de `JsonlSourceSessions`, `EntreesReprises` et
  `GitCliHistorique` ne changent pas et restent verts : c'est la preuve que
  le code partagé n'a pas bougé pour rapportHebdo (D-0022).
- `GitCliHistorique` : revert réel (`git revert`) sur un dépôt temporaire.
- ArchUnit : les sous-packages `recadrages` suivent les mêmes règles que leur
  package parent ; `domaine.recadrages` ne dépend que du domaine.
- Scénarios : étapes dans `dev.journal.bout_a_bout`, même traduction de
  `<dossier central>` vers `<dossier central>/rapports/` que rapportHebdo.
- PIT à la revue technique (D-0014), sur `domaine.recadrages` et
  `application.recadrages`.

## Questions ouvertes

Une question non résolue bloque les RG qu'elle cite.

- [x] **Q-T1** (RG-0003, RG-0004, RG-0005, RG-0014) : tranchée le 2026-12-10
  → une commande arrêtée depuis la liste des tâches est une interruption
  (choix de l'utilisateur, proposition ci-dessous). Détail : session d'essai du
  2026-12-10 (`session-format.md`). Le **refus par l'utilisateur** est
  observé et reconnu (`toolDenialKind: "user-rejected"`, voir Lecture).
  Reste l'interruption pendant un outil : la commande a été arrêtée depuis
  la liste des tâches de l'app, ce qui donne `Exit code 137` et une
  notification `killed` « stopped by the user or by the app », sans
  `[Request interrupted …]`, et Claude continue. Sans décision, ce serait une
  commande en échec (code 137). Proposition : une commande dont la
  notification de tâche est `killed` est un résultat `Interrompu`, relevé
  comme interruption pendant cette commande (RG-0003), et ni erreur ni
  commande en échec (RG-0005-CA-02). Réserve : le message dit « par
  l'utilisateur ou par l'app », sans distinguer les deux. L'arrêt par Échap
  ou par le bouton Stop pendant un outil au premier plan reste non observé :
  `[Request interrupted by user for tool use]` sans refus juste avant serait
  alors reconnu comme interruption pendant le dernier outil sans résultat,
  par analogie.
- [x] **Q-T2** (RG-0007, RG-0008, RG-0012 ; règle 13) : tranchée le
  2026-12-10 → refactor du code partagé, sans changement de comportement,
  tests de rapportHebdo inchangés et verts (choix de l'utilisateur ; D-0022
  retenue). Détail : recadrages a besoin de
  code écrit pour rapportHebdo : `EntreesReprises` (origine d'une entrée),
  `Commit` et `GitCliHistorique` (hash et message complets), la
  reconnaissance du prompt humain et la tolérance de `JsonlSourceSessions`,
  `ConfigurationProperties`. Proposition (D-0022) : les modifier par
  refactor sans changement de comportement, tests de rapportHebdo inchangés
  et verts, plutôt que dupliquer ces règles (deux reconnaissances du prompt
  humain finiraient par diverger). La fiche met hors périmètre « toute
  modification de rapportHebdo et de ses rapports » : je la lis comme portant
  sur le comportement, mais c'est à toi de confirmer.
- [x] **Q-T3** (RG-0014 — **retour au cadrage fonctionnel**) : tranchée le
  2026-12-10 → RG-0014 complétée (et RG-0014-CA-04), repassée en brouillon,
  en attente de validation. Détail : RG-0014 saute
  les affectations `VAR=valeur` (bash), mais pas leur forme PowerShell.
  Observé sur les 134 commandes en échec : `$env:PYTHONIOENCODING="utf-8";`
  (4), `$ws = …` / `$p=Start-Process …` (8 environ). Proposition : un segment
  `$nom = …` ou `$env:NOM = …` sans commande (`= "valeur"`) est sauté ; dans
  `$p = Start-Process …`, le programme est le premier mot après `=`
  (`Start-Process`). Si tu acceptes, RG-0014 est complétée et repasse en
  brouillon.
- [x] **Q-T4** (RG-0010) : quand plus de 10 outils ont été appelés, garder
  les 10 derniers (proposé) ou les 10 premiers ? → les 10 derniers (choix de
  l'utilisateur, 2026-12-10).
