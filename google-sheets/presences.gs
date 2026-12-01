/**
 * SUZY – RC Lens Louvre : présences aux réunions (Google Sheets)
 * À coller dans Extensions › Apps Script du tableau, puis Déployer › Nouveau déploiement › Application Web
 * (Exécuter en tant que : Moi · Qui a accès : Tout le monde).
 */
const CLE = 'zJlvahtqIFTwW5gb';   // même valeur que CLE_PRESENCES dans l'appli
const ONGLET = 'Présences';
const REPONSES = ['Présent', 'Excusé', 'Absent'];

function doGet(e) {
  const p = e.parameter || {};
  if (p.cle !== CLE) return json({ ok: false, err: 'cle' });
  const sh = feuille();
  if (p.action === 'set') {
    const date = String(p.date || ''), nom = String(p.nom || '').trim().slice(0, 80), rep = String(p.rep || '');
    if (!/^\d{4}-\d{2}-\d{2}$/.test(date) || !nom) return json({ ok: false, err: 'donnees' });
    const verrou = LockService.getScriptLock(); verrou.waitLock(10000);
    try {
      const v = sh.getDataRange().getValues();
      let ligne = -1;
      for (let i = 1; i < v.length; i++) if (txtDate(v[i][0]) === date && v[i][1] === nom) { ligne = i + 1; break; }
      if (!REPONSES.includes(rep)) { if (ligne > 0) sh.deleteRow(ligne); }
      else if (ligne > 0) sh.getRange(ligne, 3, 1, 2).setValues([[rep, new Date()]]);
      else sh.appendRow([date, nom, rep, new Date()]);
    } finally { verrou.releaseLock(); }
  }
  const lignes = sh.getDataRange().getValues().slice(1)
    .filter(r => r[0] && r[1])
    .map(r => ({ date: txtDate(r[0]), nom: String(r[1]), rep: String(r[2]) }));
  return json({ ok: true, rows: lignes });
}

function feuille() {
  const ss = SpreadsheetApp.getActive();
  let sh = ss.getSheetByName(ONGLET);
  if (!sh) sh = ss.insertSheet(ONGLET);
  if (sh.getLastRow() === 0) {
    sh.appendRow(['Réunion (date)', 'Membre', 'Réponse', 'Mis à jour le']);
    sh.getRange('A:A').setNumberFormat('@');
    sh.setFrozenRows(1);
  }
  return sh;
}
function txtDate(d) {
  return d instanceof Date ? Utilities.formatDate(d, Session.getScriptTimeZone(), 'yyyy-MM-dd') : String(d);
}
function json(o) {
  return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON);
}
