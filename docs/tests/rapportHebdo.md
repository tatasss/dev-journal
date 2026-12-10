# rapportHebdo — tests unitaires

**Statut :** validée

Fiche : [features/rapportHebdo.md](../features/rapportHebdo.md) ·
cadrage technique : [tech/rapportHebdo.md](../tech/rapportHebdo.md)

Les RG-0001 à RG-0012 ont été implémentées avant l'étape 4 : leurs tests
existent dans le code et ne sont pas repris ici. Cette liste ne couvre que
RG-0013, ajoutée après le constat rapportHebdo-FONC-02.

Scénarios ajoutés au `.feature` (ajout pur) : RG-0013-CA-01 à CA-04. CA-01 à
CA-03 sont rouges ; CA-04 est déjà vert (sans session d'origine, rien n'est
dédoublonné, ce que fait déjà le code).

## rapportHebdo-RG-0013 — Entrée reprise d'une autre session

Lecture (`JsonlSourceSessions`) :

- un prompt humain porte l'identifiant de son entrée (`uuid`)
- un prompt humain sans `uuid` n'a pas d'identifiant
- un appel au modèle est identifié par son `requestId`
- un appel au modèle sans `requestId` est identifié par l'`uuid` de son premier morceau
- un prompt humain dont l'`uuid` est vide n'a pas d'identifiant (ajouté en revue technique, rapportHebdo-TECH-18)
- un appel au modèle dont le `requestId` est vide est identifié par l'`uuid` de son premier morceau (ajouté en revue technique, rapportHebdo-TECH-18)
- une entrée `derived-from` donne les sessions dont la session est issue, quel que soit `via`
- une entrée `derived-from` qui désigne la session elle-même (`compact`) n'en fait pas une session d'origine
- une session sans entrée `derived-from` n'est issue d'aucune session

Règle (`EntreesReprises`, domaine) :

- une entrée présente dans une seule session y reste
- un prompt présent dans une session et dans une session issue d'elle ne reste que dans la première
- un appel présent dans une session et dans une session issue d'elle ne reste que dans la première
- les entrées propres à la session issue y restent
- dans une chaîne A → B → C, une entrée présente dans les trois ne reste que dans A
- dans une chaîne A → B → C dont A n'est plus disponible, une entrée présente dans B et C ne reste que dans B
- sans lien entre les sessions, l'entrée reste dans la session dont l'entrée la plus ancienne est la plus ancienne
- sans lien et à égalité d'ancienneté, l'entrée reste dans la session dont l'identifiant est le plus petit (départage confirmé par l'utilisateur le 2026-12-10, cf. cadrage technique)
- une entrée sans identifiant n'est jamais retirée, même si une entrée identique existe ailleurs
- le résultat ne dépend pas de l'ordre des sessions en entrée
- le lien l'emporte sur l'ancienneté et sur l'identifiant de session (ajouté en revue technique, rapportHebdo-TECH-16)
- avec des liens circulaires, l'entrée ne reste que dans une session (ajouté en revue technique, rapportHebdo-TECH-16)

Application (`RattachementProjet`) :

- les sessions d'un projet ne gardent pas les entrées reprises d'une session d'origine (preuve de rapportHebdo-FONC-02 : prompts)
- le total des tokens d'une semaine compte une fois un appel repris (preuve de rapportHebdo-FONC-02 : tokens)
- une session issue d'une session d'un autre projet perd aussi ses entrées reprises
- un projet dont la seule session ne contient, dans la semaine, que des prompts repris n'a pas de session dans la semaine (`sessionsParProjet`, RG-0012)

## rapportHebdo-RG-0010 — Fichier de rapport (noms réservés en `_`)

Seul l'ajout de 2026-12-09 (recadrages-RG-0011, Q11) est listé : le reste de
la RG est couvert par les tests existants de `FichiersDepotRapportsTest`.
Scénario ajouté au `.feature` (ajout pur) : RG-0010-CA-06, rouge.

Nommage des sous-dossiers (`FichiersDepotRapports`) :

- un nom qui commence par `_` est traité comme pris, même si aucun projet ne l'a reçu : le projet reçoit le nom préfixé par son parent
- un nom préfixé qui commence encore par `_` est pris aussi : on remonte d'un parent de plus (`D:\_a\_outils` → `d-_a-_outils`)
- un projet en `_` à la racine d'un lecteur reçoit le nom préfixé par la lettre du lecteur (`D:\_outils` → `d-_outils`)
- deux projets en `_` de même nom reçoivent chacun leur nom préfixé (`D:\a\_outils` → `a-_outils`, `D:\b\_outils` → `b-_outils`)
- un nom en `_` déjà attribué au registre avant la réservation est gardé (ajouté en route, décision de l'utilisateur le 2026-12-10)
