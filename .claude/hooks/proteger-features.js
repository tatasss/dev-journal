// Hook PreToolUse : protège les scénarios bout à bout validés (docs/workflow.md, étape 3).
// Toute modification d'un fichier .feature dont l'en-tête porte « # Statut : validée »
// déclenche une demande d'accord à l'utilisateur. Un fichier en brouillon, ou nouveau,
// reste modifiable librement.
// Exception : un ajout pur par Edit, Write ou MultiEdit (nouveaux scénarios, nouvelles
// règles, nouveaux exemples) passe sans demande, si l'en-tête et chaque bloc existant
// restent identiques et dans le même ordre.
const fs = require("fs");
const path = require("path");

const VALIDEE = /^#\s*Statut\s*:\s*validée\s*$/im;
// Commandes shell susceptibles d'écrire, déplacer ou supprimer un fichier.
const ECRITURE_SHELL = /(>|\btee\b|\bsed\s+-i|\brm\b|\bmv\b|\bcp\b|\bperl\s+-[a-z]*i|\bpython|\bnode\b|\bgit\s+(checkout|restore|reset|stash|apply|rm|mv)\b|Set-Content|Out-File|Remove-Item|Move-Item|Copy-Item)/i;
// Lignes qui ouvrent un bloc : étiquettes, règle, scénario, plan, exemples.
const DEBUT_BLOC = /^(@|Règle\s*:|Rule\s*:|Scénario\s*:|Scenario\s*:|Plan du scénario\s*:|Scenario Outline\s*:|Exemples\s*:|Examples\s*:)/;

function demander(raison) {
  process.stdout.write(JSON.stringify({
    hookSpecificOutput: {
      hookEventName: "PreToolUse",
      permissionDecision: "ask",
      permissionDecisionReason: raison,
    },
  }));
  process.exit(0);
}

function lire(fichier) {
  try { return fs.readFileSync(fichier, "utf8"); } catch { return null; }
}

function estValidee(fichier) {
  const contenu = lire(fichier);
  return contenu !== null && VALIDEE.test(contenu); // inexistant : brouillon, autorisé
}

// Découpe un .feature en en-tête (tout ce qui précède le premier bloc) et en blocs.
// Un bloc commence à une ligne DEBUT_BLOC, sauf si la ligne non vide précédente est
// une ligne d'étiquettes (les étiquettes restent avec leur règle ou leur scénario).
function decouper(contenu) {
  const lignes = contenu.split(/\r?\n/).map((l) => l.trimEnd()).filter((l) => l.trim() !== "");
  const entete = [];
  const blocs = [];
  let courant = null;
  let precedenteEtiquette = false;
  for (const ligne of lignes) {
    const nue = ligne.trim();
    if (DEBUT_BLOC.test(nue) && !precedenteEtiquette) {
      courant = [];
      blocs.push(courant);
    }
    (courant || entete).push(ligne);
    precedenteEtiquette = nue.startsWith("@");
  }
  return { entete: entete.join("\n"), blocs: blocs.map((b) => b.join("\n")) };
}

// Vrai si `apres` garde l'en-tête de `avant` et tous ses blocs, inchangés et dans
// le même ordre, avec seulement des blocs nouveaux intercalés.
function estAjoutPur(avant, apres) {
  const a = decouper(avant);
  const b = decouper(apres);
  if (a.entete !== b.entete) return false;
  let i = 0;
  for (const bloc of b.blocs) {
    if (i < a.blocs.length && bloc === a.blocs[i]) i++;
  }
  return i === a.blocs.length;
}

function remplacer(contenu, ancien, nouveau, tous) {
  if (typeof ancien !== "string" || typeof nouveau !== "string" || ancien === "") return null;
  if (!contenu.includes(ancien)) return null;
  return tous ? contenu.split(ancien).join(nouveau) : contenu.replace(ancien, () => nouveau);
}

// Contenu du fichier après l'outil, ou null si on ne sait pas le calculer.
function contenuApres(outil, params, actuel) {
  if (outil === "Write") return typeof params.content === "string" ? params.content : null;
  if (outil === "Edit") return remplacer(actuel, params.old_string, params.new_string, params.replace_all);
  if (outil === "MultiEdit") {
    let contenu = actuel;
    for (const e of params.edits || []) {
      contenu = remplacer(contenu, e.old_string, e.new_string, e.replace_all);
      if (contenu === null) return null;
    }
    return contenu;
  }
  return null;
}

function featuresValidees(racine) {
  const trouves = [];
  const parcourir = (dossier) => {
    let entrees;
    try { entrees = fs.readdirSync(dossier, { withFileTypes: true }); } catch { return; }
    for (const e of entrees) {
      if (e.name === ".git" || e.name === "target" || e.name === "node_modules") continue;
      const complet = path.join(dossier, e.name);
      if (e.isDirectory()) parcourir(complet);
      else if (e.name.endsWith(".feature") && estValidee(complet)) trouves.push(e.name);
    }
  };
  parcourir(racine);
  return trouves;
}

let entree = "";
process.stdin.on("data", (c) => (entree += c));
process.stdin.on("end", () => {
  let donnees;
  try { donnees = JSON.parse(entree); } catch { process.exit(0); }
  const outil = donnees.tool_name;
  const params = donnees.tool_input || {};

  if (["Edit", "Write", "MultiEdit"].includes(outil)) {
    const fichier = params.file_path || "";
    if (fichier.endsWith(".feature") && estValidee(fichier)) {
      const actuel = lire(fichier);
      const apres = contenuApres(outil, params, actuel);
      if (apres === null || !estAjoutPur(actuel, apres)) {
        demander(`Scénario validé et gelé : ${path.basename(fichier)}. Modification (autre qu'un ajout pur de scénarios) à approuver par l'utilisateur.`);
      }
    }
    process.exit(0);
  }

  if (outil === "Bash" || outil === "PowerShell") {
    const commande = params.command || "";
    if (/\.feature\b/.test(commande) && ECRITURE_SHELL.test(commande)) {
      const racine = process.env.CLAUDE_PROJECT_DIR || donnees.cwd || process.cwd();
      const gelés = featuresValidees(racine);
      if (gelés.length > 0) {
        demander(`Commande touchant des .feature alors que des scénarios sont validés et gelés (${gelés.join(", ")}). À approuver par l'utilisateur.`);
      }
    }
  }
  process.exit(0);
});
