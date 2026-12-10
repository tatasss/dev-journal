# recadrages — tests unitaires

**Statut :** validée

Fiche : [features/recadrages.md](../features/recadrages.md) ·
cadrage technique : [tech/recadrages.md](../tech/recadrages.md)

Les sections sont dans l'ordre d'implémentation prévu : d'abord ce qu'il faut
pour qu'un relevé vide traverse toute la pile (période, fichier, commande,
lecture), puis chaque signal, puis le regroupement, le contexte et le
masquage. Les tests portent sur les règles internes ; les CA sont couverts par
les scénarios. Tous les jeux de test sont synthétiques (règle 12).

Code partagé avec rapportHebdo (D-0022) : ses tests existants
(`EntreesReprisesTest`, `JsonlSourceSessionsTest`, `GitCliHistoriqueTest`,
`ConfigurationPropertiesTest`) ne changent pas et restent verts ; c'est la
preuve que le refactor ne change rien pour rapportHebdo. Seuls les tests des
nouveaux comportements sont listés ici.

Scénario manquant signalé (pas ajouté, faute de CA) : recadrages-RG-0003-CA-01
vérifie que le prompt rattaché à une interruption n'est pas un recadrage, mais
son prompt ne contient aucun marqueur. Le cas « prompt rattaché qui contient un
marqueur » est couvert par un test unitaire de `Detection` ci-dessous ; un
scénario demanderait un nouveau CA.

## recadrages-RG-0001 — Période et projets analysés

Période (`Periode`, domaine) :

- une période de 4 semaines se terminant le 13 décembre 2026 commence le dimanche 15 novembre 2026 à 11:00
- une période d'une semaine est la semaine elle-même
- une période qui traverse un changement d'heure commence à 11:00 heure locale, pas 4 × 168 h avant la fin
- un instant égal au début de la période en fait partie ; un instant égal à la fin n'en fait pas partie
- la semaine d'un instant de la période est celle qui le contient (pour compter les semaines distinctes, RG-0009)

Réglage (`ReglagesReleve`) :

- un nombre de semaines « 8 » donne 8 semaines, sans avertissement
- un nombre de semaines « 1 » donne 1 semaine, sans avertissement (ajouté en revue technique, recadrages-TECH-04)
- un nombre de semaines absent donne 4 semaines, sans avertissement
- un nombre de semaines illisible, nul ou négatif donne 4 semaines et un avertissement qui cite la valeur lue

Sessions analysées (`ProduireReleve`) :

- une session avec un prompt humain dans la période est analysée, quel que soit son projet
- une session dont aucun prompt humain n'est dans la période n'est pas analysée, même si elle a des réponses ou des outils dans la période
- une session dont les seuls prompts de la période sont repris d'une autre session n'est pas analysée
- une session sans répertoire de lancement est analysée et comptée sans projet
- le nombre de projets compte les projets distincts (racine git) des sessions analysées
- le plus ancien prompt humain est le plus ancien des sessions analysées, même s'il précède la période
- sans session analysée, le plus ancien prompt humain est absent
- une occurrence horodatée hors de la période n'est pas relevée, même dans une session analysée
- sans semaine désignée, la période se termine par la dernière semaine complète (horloge injectée)
- une date désignée qui n'est pas un jour de fin de semaine est ramenée à la fin de sa semaine

## recadrages-RG-0011 — Fichier de relevé

Dépôt (`FichiersDepotReleves`) :

- le relevé est écrit dans `rapports/_recadrages/AAAA-MM-JJ-<N>s.md` du dossier central, et son chemin est rendu
- le sous-dossier `_recadrages` est créé s'il n'existe pas
- un relevé de même fin et même nombre de semaines remplace l'ancien
- l'écriture passe par un fichier temporaire déplacé de façon atomique : en cas d'échec, l'ancien relevé reste intact
- la liste des relevés ne retient que les fichiers `AAAA-MM-JJ-<N>s.md` formant une vraie date, avec N ≥ 1
- un fichier qui n'est pas un relevé (autre nom, date impossible, `0s`) est ignoré et jamais supprimé
- la suppression rend `false` quand un autre programme empêche de supprimer le fichier, qui reste en place

Conservation (`ProduireReleve`) :

- un relevé dont la date de fin est strictement antérieure à la date du jour moins la durée est supprimé
- un relevé dont la date de fin est égale à cette limite est gardé
- le relevé qui vient d'être produit n'est jamais supprimé, même s'il est plus ancien que la limite
- les relevés de tous les nombres de semaines sont concernés
- le résultat rend le nombre de relevés supprimés et le nombre de relevés qu'on n'a pas pu supprimer
- la durée est celle de `rapports.conservation.mois`, la même que pour les rapports

Relevé (`Releve`, domaine) et mise en forme (`MarkdownReleve`) :

- le fichier commence par le titre puis le mode d'emploi, avant la synthèse
- un prompt de plusieurs lignes ne coupe pas le titre de son motif ; hors citation, chaque saut de ligne est remplacé par « ⏎ », y compris dans la ligne d'une occurrence (ajouté en revue technique, recadrages-TECH-07)
- le mode d'emploi donne la période, le nombre de sessions et de projets, le plus ancien prompt, les lignes ignorées, les fichiers illisibles et le nombre de masquages
- le mode d'emploi donne une ligne de règle par signal, avec les marqueurs et les seuils en vigueur (ceux de la configuration, pas les défauts)
- le mode d'emploi avertit que la détection est heuristique et contient des faux positifs
- les sept catégories sont présentes, dans l'ordre de la fiche, même vides
- une catégorie sans motif porte la mention « aucun »
- le tableau de synthèse donne, par catégorie, motifs, occurrences, sessions et projets distincts
- une session présente dans deux motifs d'une catégorie n'est comptée qu'une fois pour cette catégorie
- la synthèse liste au plus 10 motifs, toutes catégories confondues, triés comme dans RG-0009
- avec moins de 10 motifs, la synthèse les liste tous
- les nombres sont groupés à la française (`1 000`) et accordés au singulier (« 1 session », « 1 relevé supprimé »)
- chaque catégorie liste ses motifs, chacun avec sa récurrence puis ses occurrences situées (ajouté en route)
- une erreur d'outil cite l'outil, sa cible et le message (ajouté en route)
- une commande en échec cite la commande, le code de sortie et la première ligne de sortie, « inconnue » sans sortie (ajouté en route)
- un recadrage cite ses marqueurs, son prompt, la dernière réponse et les outils appelés depuis le prompt précédent (ajouté en route)
- une interruption indique la commande ou « réponse en cours », et le prompt rattaché ou « aucun » (ajouté en route)
- une instruction répétée liste ses prompts, chacun situé dans sa session (ajouté en route)
- un revert cite son projet, son commit et chaque commit annulé, co-écrit par Claude ou « inconnu » (ajouté en route)
- un texte cité au-delà de la limite est tronqué, et la troncature signalée avec la longueur d'origine (ajouté en route)

Commande (`CommandeRecadrages`, `Assemblage`) :

- l'écran affiche les avertissements, puis les relevés supprimés, puis le chemin du relevé en dernière ligne
- sans relevé supprimé, rien n'est affiché à ce sujet
- `--semaines` illisible ne fait pas échouer la commande : le relevé est produit avec 4 semaines

## recadrages-RG-0013 — Lancement

- le lancement programmé ne produit aucun relevé (`LancementProgramme` inchangé ; vérifié par les scénarios et par un test de `CommandeProgramme` qui n'écrit rien dans `_recadrages`)

## recadrages-RG-0012 — Tolérance au format

Lecture (`JsonlSourceJournaux`, via `LectureJsonl`) :

- une ligne qui n'est pas du JSON est ignorée et comptée, et la lecture continue
- une ligne JSON qui n'est pas un objet est ignorée et comptée
- une ligne vide n'est ni lue ni comptée
- un type d'entrée inconnu est lu sans être compté
- un champ inconnu dans une entrée connue est sans effet
- une entrée dont l'horodatage est illisible est ignorée et comptée
- un fichier illisible ou verrouillé est sauté et compté, les autres sont lus
- les lignes ignorées sont comptées par session et additionnées sur les sessions analysées seulement
- `JsonlSourceSessions` et `JsonlSourceJournaux` comptent les mêmes lignes ignorées sur un même fichier
- un hook qui refuse avec un message vide a une raison absente, affichée « inconnue » (ajouté en route)

Informations manquantes :

- un appel d'outil sans cible connue est relevé avec la cible « inconnue »
- un refus par hook sans message est relevé avec la raison « inconnue »
- un refus par hook sans commande entre crochets est relevé avec le hook « inconnu » et le message entier
- un refus du classifieur sans catégorie lisible est relevé avec la catégorie « inconnue »
- un résultat d'outil sans appel correspondant (`tool_use_id` inconnu) est relevé avec l'outil et la cible « inconnus »
- une commande en échec sans sortie est relevée avec la première ligne « inconnue »
- un revert dont le commit annulé est introuvable est relevé avec le commit annulé « inconnu »

## recadrages-RG-0007 — Session reprise

Lecture (`JsonlSourceJournaux`) :

- chaque échange garde l'identifiant de son entrée (`uuid`), son horodatage, le chemin du fichier et son numéro de ligne physique (à partir de 1)
- les lignes vides et ignorées comptent dans le numéro de ligne
- une entrée `derived-from` donne les sessions dont le journal est issu, sauf lui-même

Origine (`EntreesReprises`, généralisée) :

- l'origine d'un identifiant présent dans une seule session est cette session
- l'origine suit la même règle que rapportHebdo-RG-0013 (lien, puis ancienneté, puis plus petit identifiant)
- une session « recopie » si au moins une de ses entrées a pour origine une autre session
- une session dont aucune entrée n'est présente ailleurs ne recopie rien

Application (`ProduireReleve`) :

- une occurrence dont l'entrée est recopiée n'est relevée que dans la session d'origine, avec la position de cette session
- un échange sans identifiant n'est jamais dédoublonné
- deux prompts de même texte et d'identifiants différents sont deux occurrences (vrais renvois)
- un prompt d'au moins 4 mots significatifs, recopié par une session reprise, ne forme pas une instruction répétée avec son original (ajouté en revue fonctionnelle, recadrages-FONC-01)

## recadrages-RG-0002 — Recadrage par le texte

Normalisation (`Normalisation`, domaine) :

- les majuscules sont ramenées en minuscules, y compris les lettres accentuées
- les accents sont retirés (« arrêté » donne « arrete », « ça » donne « ca »)
- l'apostrophe, le trait d'union et la ponctuation séparent les mots (« t'ai » donne « t » et « ai »)
- les chiffres font partie des mots (« test2 » reste un mot)
- un texte vide ou fait seulement de ponctuation ne donne aucun mot

Marqueurs (`Marqueurs`, domaine) :

- un marqueur d'un mot est trouvé n'importe où dans le prompt
- un marqueur n'est trouvé que comme mot entier (« non » n'est pas trouvé dans « nonobstant »)
- un marqueur de plusieurs mots n'est trouvé que si ses mots se suivent (« pas ça » n'est pas trouvé dans « pas de ça »)
- « je t'ai dit » est trouvé dans « je t’ai dit » (apostrophe typographique)
- les marqueurs trouvés sont rendus sous leur forme de la liste, dans l'ordre de la liste, chacun une fois
- un marqueur présent plusieurs fois n'est indiqué qu'une fois
- un prompt sans marqueur n'est pas un recadrage
- la liste par défaut est celle de la fiche ; une liste en configuration la remplace entièrement

Réglage (`ReglagesReleve`, `ConfigurationProperties`) :

- `recadrages.marqueurs` est une liste séparée par des virgules, espaces autour retirés, éléments vides ignorés
- une liste de marqueurs vide après lecture est illisible : liste par défaut et avertissement

Détection (`Detection`, domaine) :

- le premier prompt humain d'une session qui ne recopie rien n'est jamais un recadrage
- le premier prompt propre à une session qui recopie une autre session peut être un recadrage
- le premier prompt d'une session est le premier de son fichier, même s'il est hors de la période
- un prompt rattaché à une interruption n'est pas un recadrage, même s'il contient un marqueur

Lecture (`JsonlSourceJournaux`, reconnaissance partagée de rapportHebdo-RG-0004) :

- un résumé de compaction (`isCompactSummary`, `turnOrigin: human`) n'est pas un prompt humain (ajouté en revue fonctionnelle, recadrages-FONC-04, désactivé en attente de décision)
- la sortie d'une commande shell tapée par l'utilisateur (`<bash-stdout>`, `turnOrigin: human`) n'est pas un prompt humain (ajouté en revue fonctionnelle, recadrages-FONC-04, désactivé en attente de décision)
- une commande de Claude Code (`<command-message>`, origine humaine) n'est pas un prompt humain (ajouté en revue fonctionnelle, recadrages-FONC-04, désactivé en attente de décision)

## recadrages-RG-0003 — Interruption

Lecture (`JsonlSourceJournaux`) :

- un texte `[Request interrupted by user]` dans une entrée `user` est une interruption
- une commande dont une notification de tâche `killed` porte le même `tool-use-id` a un résultat « interrompu », même si son résultat est un `Exit code`
- une notification de tâche `completed` ne change pas le résultat de la commande
- `[Request interrupted by user for tool use]` qui suit un refus par l'utilisateur n'est pas une interruption
- `[Request interrupted by user for tool use]` sans refus juste avant rend « interrompu » le dernier appel d'outil sans résultat
- `[Tool call interrupted: the session ended…]` n'est pas une interruption (c'est une erreur d'outil)

Détection (`Detection`, domaine) :

- une interruption après un appel d'outil interrompu indique cet outil et sa cible
- une interruption après une réponse, sans outil en cours, indique « réponse en cours »
- une commande interrompue est relevée comme interruption, une seule fois, même si une interruption textuelle la suit
- le prompt rattaché est le premier prompt humain qui suit l'interruption dans la session
- un prompt qui suit une seconde interruption est rattaché à la seconde, pas à la première
- sans prompt humain ensuite, aucun prompt n'est rattaché

## recadrages-RG-0004 — Refus d'outil

Lecture (`JsonlSourceJournaux`) :

- `permissionDecision` `reject` avec `reasonType` `hook` donne un refus d'origine « hook »
- le nom du hook est le nom du fichier du dernier argument entre crochets, sans chemin ni extension (`[node "D:/x/.claude/hooks/bloquer-git.js"]` donne `bloquer-git`)
- un chemin de hook avec des barres obliques inverses donne le même nom
- le message du hook est ce qui suit `]: `
- `reasonType` `classifier` donne un refus d'origine « classifieur » avec la catégorie entre crochets après `Reason:`
- `reasonType` `safetyCheck` donne un refus d'origine « vérification de sécurité »
- `toolDenialKind` `user-rejected` sans `permissionDecision` donne un refus d'origine « utilisateur »
- un accord (`decision` `accept`, quelle que soit la source) n'est pas un refus
- un refus n'est ni une erreur d'outil ni une commande en échec, même avec `is_error` et un message `Exit code`
- la cible du refus est celle de l'appel d'outil refusé

## recadrages-RG-0005 — Erreur d'outil

Lecture (`JsonlSourceJournaux`) :

- un résultat `is_error` qui n'est ni un refus, ni un `Exit code`, ni une interruption est une erreur d'outil
- les balises `<tool_use_error>` sont retirées du message
- un résultat sans `is_error` n'est pas une erreur, même si son texte ressemble à un message d'erreur
- un résultat dont le contenu est une liste de blocs texte est lu comme leur texte joint

Cible (`JsonlSourceJournaux`) :

- la cible est, dans l'ordre, `command`, `file_path`, `notebook_path`, `path`, `pattern`, `url`, `query`
- un appel sans aucun de ces paramètres a la cible « inconnue »

Détection (`Detection`, domaine) — ajouté en route le 2026-12-10 :

- une erreur d'outil est relevée avec l'outil, sa cible et le message

## recadrages-RG-0014 — Commande en échec

Lecture (`JsonlSourceJournaux`) :

- `Exit code 1` suivi de la sortie donne une commande en échec de code 1
- un code de sortie Windows au-delà d'un int (`Exit code 3221225477`) donne une commande en échec, sans faire échouer la lecture (ajouté en revue technique, recadrages-TECH-02)
- un code de sortie négatif (`Exit code -1073741819`) donne une commande en échec (non observé, accepté par l'utilisateur ; ajouté en revue technique, recadrages-TECH-13)
- la première ligne de sortie est la première ligne non vide après la ligne `Exit code`
- une sortie dont les lignes se terminent par `\r\n` donne une première ligne sans `\r`
- un résultat `Exit code 0` en erreur n'est pas une commande en échec (non observé ; traité comme erreur d'outil)

Programme lancé (`Programme`, domaine) :

- le premier mot de la commande est le programme
- le chemin et l'extension `.cmd`, `.exe`, `.bat`, `.ps1`, `.sh` sont retirés ; une autre extension est gardée (`script.py` reste `script.py`)
- la casse est gardée
- un premier mot entre guillemets est lu sans ses guillemets (`"C:\Program Files\x\y.exe"` donne `y`)
- `cd`, `cd /d`, `Set-Location`, `pushd` suivis de `&&`, `||` ou `;` sont sautés, même plusieurs à la suite
- les mots `NOM=valeur` en tête de segment sont sautés
- un segment PowerShell `$nom = valeur` ou `$env:NOM = valeur` dont la valeur est une constante (guillemets, nombre, `$autre`, parenthèse) est sauté
- dans `$nom = <commande>`, le programme est le premier mot après `=`, avec ou sans espaces autour
- un `&&` ou un `;` entre guillemets ne découpe pas la commande
- un `&&` collé à la commande suivante (`cd src &&mvnw test`) sépare quand même les segments (ajouté en revue technique, recadrages-TECH-04)
- un `&` isolé en fin de commande ne sépare rien (ajouté en revue technique, recadrages-TECH-04)
- une commande faite seulement de segments sautés a pour programme son premier mot
- une commande vide a pour programme « inconnu »

Détection (`Detection`, domaine) — ajouté en route le 2026-12-10 :

- une commande en échec est relevée avec la commande, son programme, le code de sortie et la première ligne de sortie

## recadrages-RG-0006 — Instruction répétée

Mots (`Normalisation`, `InstructionsRepetees`, domaine) :

- les mots vides par défaut sont ceux du cadrage technique, comparés après normalisation
- une liste de mots vides en configuration remplace la liste par défaut
- le nombre de mots d'un prompt (seuil de 200) compte tous les mots, mots vides compris
- le nombre de mots significatifs (seuil de 4) compte les mots distincts hors mots vides
- un prompt de 200 mots est comparé ; un prompt de 201 mots ne l'est pas

Proximité :

- deux prompts sont proches quand les mots communs font au moins 60 % des mots distincts des deux (60 % pile compte)
- deux prompts à 59 % de mots communs ne sont pas proches
- un prompt de 3 mots significatifs n'est proche d'aucun autre, même identique
- l'ordre des mots ne compte pas

Groupes :

- les prompts sont pris dans l'ordre chronologique, puis par identifiant de session à égalité
- un prompt libre ouvre un groupe ; les prompts suivants libres et proches de lui s'y ajoutent
- un prompt proche d'un membre du groupe mais pas de celui qui l'a ouvert n'y entre pas
- un prompt déjà dans un groupe n'en ouvre pas et n'entre dans aucun autre
- un groupe dont tous les prompts viennent d'une seule session n'est pas une instruction répétée
- un groupe de prompts venant de 2 sessions est une instruction répétée et donne tous ses prompts
- les seuils (4 mots, 60 %, 200 mots, 2 sessions) sont lus de la configuration ; une valeur illisible donne le défaut et un avertissement
- seuls les prompts de la période sont comparés

## recadrages-RG-0008 — Revert

Lecture (`GitCliHistorique`, dépôt git temporaire) :

- chaque commit porte son hash complet et son message complet, en plus de ce qu'il portait déjà
- un `git revert` réel donne un message qui contient la mention d'annulation du commit annulé

Règle (`Revert`, domaine) :

- un message contenant `This reverts commit <hash>` est un revert
- un hash abrégé (7 caractères) dans la mention est reconnu
- un message sans cette mention n'est pas un revert, même s'il commence par « Revert »
- le commit annulé est trouvé par préfixe de hash parmi les commits du dépôt, toutes branches
- un revert qui cite plusieurs commits les liste tous, en une seule occurrence
- le commit annulé est co-écrit par Claude quand une de ses lignes commence par `Co-Authored-By:` suivi de `Claude`, sans tenir compte de la casse
- une mention `Co-Authored-By` d'une autre personne n'en fait pas un travail co-écrit par Claude
- un revert dont la date d'auteur est hors de la période n'est pas relevé

Application (`ProduireReleve`) :

- les dépôts lus sont les racines git des projets analysés, chacun une seule fois
- un projet sans dépôt git n'a pas de revert, sans échec du relevé

## recadrages-RG-0009 — Motif et récurrence

Clés (`Regroupement`, domaine) :

- deux refus du même hook forment un motif, quelles que soient leurs commandes
- deux refus de hooks différents forment deux motifs
- les refus de hook « inconnu » forment un seul motif
- deux refus du classifieur de même catégorie forment un motif ; de catégories différentes, deux
- tous les refus par vérification de sécurité forment un seul motif
- les refus par l'utilisateur forment un motif par outil
- deux erreurs de même outil et même première ligne non vide forment un motif, quelles que soient leurs cibles
- deux erreurs de même message sur deux outils différents forment deux motifs
- deux commandes en échec de même programme forment un motif, quels que soient leurs codes de sortie
- chaque recadrage, interruption et revert est son propre motif
- chaque groupe d'instructions répétées est un motif, de ses prompts (ajouté en route)

Récurrence :

- un motif compte ses occurrences, ses sessions, ses projets et ses semaines distincts
- une instruction répétée compte les sessions et les projets de ses prompts (ajouté en revue technique, recadrages-TECH-04)
- un motif d'un seul projet a pour portée le nom de ce projet
- un motif de plusieurs projets a pour portée « plusieurs projets » et la liste de leurs noms
- un motif dont aucune session n'a de projet a pour portée « inconnu » (ajouté en revue technique, recadrages-TECH-03)
- un revert compte 0 session et son projet

Tri :

- les motifs sont triés par sessions décroissant, puis occurrences décroissant, puis dernière occurrence la plus récente
- à égalité complète, l'ordre est stable (clé du motif)

Nom de projet (`ProduireReleve`) :

- le nom d'un projet est le nom de son répertoire
- deux projets du relevé de même nom de répertoire sont désignés par leur chemin complet
- le registre des noms de rapportHebdo n'est ni lu ni écrit
- le relevé reçoit ses motifs mesurés, triés par sessions décroissant (ajouté en route)

## recadrages-RG-0010 — Contexte d'une occurrence

Contexte (`Contexte`, domaine) :

- un recadrage cite la dernière réponse de Claude qui le précède dans la session, même avant le prompt précédent
- sans réponse avant lui, un recadrage n'en cite pas
- une réponse ou un outil en tête du journal est cité (ajouté en revue technique, recadrages-TECH-04)
- sans titre donné, le titre affiché est le titre généré (`JournalSession`, ajouté en revue technique, recadrages-TECH-04)
- un recadrage cite les outils appelés depuis le prompt humain précédent, dans l'ordre
- au-delà de la limite (10), seuls les derniers outils sont cités, avec le nombre total
- une interruption cite la réponse et les outils qui la précèdent, et le prompt rattaché
- chaque occurrence cite le projet, l'identifiant et le titre affiché de la session, la date et l'heure locales, le chemin du fichier et le numéro de ligne
- une occurrence recopiée cite la position dans le fichier de la session d'origine
- le titre affiché du journal suit rapportHebdo-RG-0007 (lecture des sessions, ajouté en route)
- un recadrage du relevé porte son contexte, réponse et outils ; une autre occurrence n'en a pas (ajouté en route)
- le relevé reçoit le titre et le projet de chaque session analysée, et les réglages en vigueur (ajouté en route)

Troncature (`Texte`, domaine) :

- un texte de 1 000 caractères n'est pas tronqué
- un texte de 1 001 caractères est tronqué à 1 000, avec sa longueur d'origine
- les limites (caractères, outils) sont lues de la configuration ; une valeur illisible, nulle ou négative donne le défaut et un avertissement
- un caractère hors du plan de base (émoji) n'est jamais coupé en deux

## recadrages-RG-0015 — Masquage des secrets

Règles (`Masquage`, domaine) :

- la valeur après `password=`, `password: ` ou `password ` est masquée
- `mot de passe`, `token`, `secret`, `api_key`, `apikey`, `authorization` déclenchent le même masquage, sans tenir compte de la casse
- `Authorization: Bearer <jeton>` masque le jeton
- une valeur entre guillemets (`"` ou `'`) est masquée en entier, guillemets compris, jusqu'au guillemet fermant ; sans guillemet fermant, jusqu'à la fin de la ligne (ajouté en revue technique, recadrages-TECH-08, RG-0015 revalidée)
- un jeton commençant par `sk-`, `ghp_`, `gho_`, `github_pat_`, `xox` ou `AKIA` est masqué entier
- un JWT (trois blocs base64 séparés par des points, le premier commençant par `eyJ`) est masqué
- un JWT encodé en base64 standard (`+`, `/`, `=`) est masqué entier (ajouté en route)
- trois blocs séparés par des points sans `eyJ` (nom de package, numéro de version) ne sont pas masqués
- une suite de 32 caractères lettres, chiffres, `-`, `_` mêlant lettres et chiffres est masquée
- une suite de 31 caractères ne l'est pas
- une suite de 40 lettres sans chiffre ne l'est pas
- un texte sans secret est rendu tel quel
- chaque masquage est compté

Application (`Releve`) :

- le masquage s'applique avant la troncature : un secret coupé par la limite n'apparaît pas à moitié
- la troncature ne coupe jamais l'intérieur d'un « [secret masqué] »
- un « [secret masqué] » en tête du texte, coupé par la limite, n'est pas cité ; un « [secret masqué] » qui finit pile à la limite est gardé entier (ajouté en revue technique, recadrages-TECH-04)
- la longueur d'origine signalée est celle du texte de la session
- le nombre de masquages du mode d'emploi compte les « [secret masqué] » écrits dans le fichier
- les identifiants de session, les chemins de fichiers de session et les hashes cités par le relevé ne sont pas masqués
- les titres de session, cibles, commandes, messages, sorties et messages de commit sont masqués
