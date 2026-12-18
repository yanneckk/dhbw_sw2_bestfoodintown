// Basis-App simulator: behaves like the customer's Basis-App and uses only interface S01
// (POST /api/v1/suche and POST /api/v1/weg, plain HTTP + JSON, no client library).
'use strict';

// Values agreed in the interface contract (14 LMIV allergens and the feature catalogue),
// therefore no extra query operation is needed (chapter 10.1.1).
const ALLERGENE = {
  gluten: 'Gluten', krebstiere: 'Krebstiere', eier: 'Eier', fische: 'Fische', erdnuesse: 'Erdnuesse',
  soja: 'Soja', milch: 'Milch', schalenfruechte: 'Schalenfruechte', sellerie: 'Sellerie', senf: 'Senf',
  sesam: 'Sesam', schwefeldioxid_sulfite: 'Sulfite', lupinen: 'Lupinen', weichtiere: 'Weichtiere'
};
const MERKMALE = {
  SCHARF: 'scharf', SUESS: 'suess', ITALIENISCH: 'italienisch', ASIATISCH: 'asiatisch', DEUTSCH: 'deutsch',
  REGIONAL: 'regional', BIO: 'bio', PILZE: 'Pilze', KORIANDER: 'Koriander', KNOBLAUCH: 'Knoblauch',
  FISCH: 'Fisch', FLEISCH: 'Fleisch'
};
const REICHWEITE_METER = 500;
const HALBES_BLICKFELD = 45;
const RADAR_RADIUS = 230;

const $ = (id) => document.getElementById(id);

function checkboxen(containerId, werte, prefix) {
  const container = $(containerId);
  Object.entries(werte).forEach(([code, text]) => {
    const label = document.createElement('label');
    label.innerHTML = `<input type="checkbox" value="${code}" data-gruppe="${prefix}"> ${text}`;
    container.appendChild(label);
  });
}

function ausgewaehlt(prefix) {
  return [...document.querySelectorAll(`input[data-gruppe="${prefix}"]:checked`)].map(e => e.value);
}

function zahlOderNull(id) {
  const wert = $(id).value;
  return wert === '' ? null : Number(wert);
}

function suchanfrage() {
  return {
    standort: { breite: zahlOderNull('breite'), laenge: zahlOderNull('laenge') },
    blickrichtung: $('kompassAktiv').checked ? Number($('blickrichtung').value) : null,
    filter: {
      preis_min: zahlOderNull('preisMin'),
      preis_max: zahlOderNull('preisMax'),
      ernaehrungsart: $('ernaehrungsart').value || null,
      allergien: ausgewaehlt('allergie'),
      vorlieben: ausgewaehlt('vorliebe'),
      abneigungen: ausgewaehlt('abneigung')
    }
  };
}

async function postJson(pfad, body) {
  const antwort = await fetch(pfad, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
    body: JSON.stringify(body)
  });
  const json = await antwort.json();
  $('json').textContent = `POST ${pfad}\n${JSON.stringify(body, null, 2)}\n\nHTTP ${antwort.status}\n${JSON.stringify(json, null, 2)}`;
  return json;
}

async function suchen() {
  $('weg').innerHTML = '';
  const anfrage = suchanfrage();
  const ergebnis = await postJson('/api/v1/suche', anfrage);
  zeigeStatus(ergebnis.status, ergebnis.hinweis);
  zeichneRadar(anfrage.blickrichtung, ergebnis.treffer || []);
  zeigeTreffer(ergebnis.treffer || []);
}

function zeigeStatus(status, hinweis) {
  const klasse = status === 'treffer_gefunden' || status === 'weg_gefunden' ? 'meldung'
      : status === 'eingabedaten_unvollstaendig' ? 'fehler' : 'hinweis';
  $('status').innerHTML = `<div class="${klasse}"><strong>Status:</strong> ${status}${hinweis ? ' - ' + hinweis : ''}</div>`;
}

// Polar plot: centre = user, up = north, field of view = heading +- 45 degrees, outer ring = 500 m
function zeichneRadar(blickrichtung, treffer) {
  const svg = $('radar');
  const r = RADAR_RADIUS;
  let inhalt = '';
  [125, 250, 375, 500].forEach(m => {
    inhalt += `<circle cx="0" cy="0" r="${r * m / REICHWEITE_METER}" fill="none" stroke="#2c4a69" stroke-dasharray="3 4"/>`;
    inhalt += `<text x="8" y="${-r * m / REICHWEITE_METER + 14}" fill="#6f8aa6" font-size="11">${m} m</text>`;
  });
  inhalt += `<text x="0" y="${-r - 12}" fill="#9fb6cc" font-size="13" text-anchor="middle">N</text>`;
  if (blickrichtung !== null) {
    const a1 = (blickrichtung - HALBES_BLICKFELD - 90) * Math.PI / 180;
    const a2 = (blickrichtung + HALBES_BLICKFELD - 90) * Math.PI / 180;
    inhalt += `<path d="M0 0 L${r * Math.cos(a1)} ${r * Math.sin(a1)} A${r} ${r} 0 0 1 ${r * Math.cos(a2)} ${r * Math.sin(a2)} Z"
                 fill="rgba(76, 175, 80, 0.25)" stroke="#4caf50"/>`;
  }
  treffer.forEach((t, i) => {
    const winkel = (t.richtung_grad - 90) * Math.PI / 180;
    const abstand = r * t.entfernung_meter / REICHWEITE_METER;
    const x = abstand * Math.cos(winkel);
    const y = abstand * Math.sin(winkel);
    inhalt += `<circle cx="${x}" cy="${y}" r="7" fill="#ffb300"/>`;
    inhalt += `<text x="${x + 10}" y="${y + 4}" fill="#fff" font-size="12">${i + 1}. ${escapeHtml(t.restaurant.name)}</text>`;
  });
  inhalt += `<circle cx="0" cy="0" r="6" fill="#42a5f5"/>`;
  svg.innerHTML = inhalt;
}

function zeigeTreffer(treffer) {
  $('treffer').innerHTML = treffer.map((t, i) => `
    <div class="treffer">
      <h3>${i + 1}. ${escapeHtml(t.restaurant.name)}</h3>
      <div class="klein">${escapeHtml(t.restaurant.adresse)} - ${t.entfernung_meter} m Luftlinie, Richtung ${t.richtung_grad} Grad
        - ${escapeHtml(t.restaurant.oeffnungszeiten)}</div>
      ${t.essensangebote.map(a => `
        <div class="angebot">
          <strong>${escapeHtml(a.bezeichnung)}</strong>
          ${a.preis !== null ? a.preis.toFixed(2) + ' EUR' : ''}
          <span class="marke">${a.ernaehrungsart.replace('_', ' ')}</span>
          ${a.allergene.map(x => `<span class="marke">${ALLERGENE[x] || x}</span>`).join('')}
          ${a.hinweise.map(h => `<span class="marke hinweis">${escapeHtml(h)}</span>`).join(' ')}
        </div>`).join('')}
      <p style="margin-bottom:0">
        <button onclick="wegErmitteln('${t.restaurant.kennung}', 'laufweg', '${escapeHtml(t.restaurant.name)}')">Laufweg (SF02)</button>
        <button class="zweitrangig" onclick="wegErmitteln('${t.restaurant.kennung}', 'fahrweg', '${escapeHtml(t.restaurant.name)}')">Fahrweg (SF02)</button>
      </p>
    </div>`).join('');
}

async function wegErmitteln(kennung, wegart, name) {
  const anfrage = {
    start: { breite: zahlOderNull('breite'), laenge: zahlOderNull('laenge') },
    restaurant_kennung: kennung,
    wegart: wegart
  };
  const ergebnis = await postJson('/api/v1/weg', anfrage);
  zeigeStatus(ergebnis.status, ergebnis.hinweis);
  if (ergebnis.status !== 'weg_gefunden') {
    $('weg').innerHTML = '';
    return;
  }
  const weg = ergebnis.weg;
  $('weg').innerHTML = `<div class="karte"><h3>${wegart === 'laufweg' ? 'Laufweg' : 'Fahrweg'} zu ${name}</h3>
      <p>${weg.distanz_meter} m, ca. ${weg.dauer_minuten} min, ${weg.verlauf.length} Wegpunkte</p>
      ${wegSvg(weg.verlauf)}</div>`;
  $('weg').scrollIntoView({ behavior: 'smooth' });
}

// Draws the route course with a simple local projection (enough for a few hundred metres)
function wegSvg(verlauf) {
  const breiten = verlauf.map(p => p.breite);
  const laengen = verlauf.map(p => p.laenge);
  const minB = Math.min(...breiten), maxB = Math.max(...breiten);
  const minL = Math.min(...laengen), maxL = Math.max(...laengen);
  const faktor = Math.cos(((minB + maxB) / 2) * Math.PI / 180);
  const breite = Math.max((maxL - minL) * faktor, 1e-6);
  const hoehe = Math.max(maxB - minB, 1e-6);
  const massstab = 380 / Math.max(breite, hoehe);
  const punkte = verlauf.map(p => [20 + (p.laenge - minL) * faktor * massstab, 20 + (maxB - p.breite) * massstab]);
  const pfad = punkte.map(p => p.join(',')).join(' ');
  const start = punkte[0], ziel = punkte[punkte.length - 1];
  return `<svg id="wegKarte" viewBox="0 0 420 420">
      <polyline points="${pfad}" fill="none" stroke="#1f4e79" stroke-width="4" stroke-linejoin="round"/>
      <circle cx="${start[0]}" cy="${start[1]}" r="7" fill="#42a5f5"/><text x="${start[0] + 9}" y="${start[1] + 4}" font-size="12">Start</text>
      <circle cx="${ziel[0]}" cy="${ziel[1]}" r="7" fill="#ffb300"/><text x="${ziel[0] + 9}" y="${ziel[1] + 4}" font-size="12">Restaurant</text>
    </svg>`;
}

function escapeHtml(text) {
  return String(text ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

function setzeSzenario(id) {
  document.querySelectorAll('input[type=checkbox][data-gruppe]').forEach(c => { c.checked = false; });
  $('preisMin').value = '';
  $('preisMax').value = '';
  $('ernaehrungsart').value = '';
  $('kompassAktiv').checked = true;
  $('breite').value = '47.6550';
  $('laenge').value = '9.4800';
  const richtung = { T01: 0, T02: 180, T03: 270, T04: 0, T05: 180 }[id];
  $('blickrichtung').value = richtung;
  $('blickrichtungWert').textContent = richtung;
  if (id === 'T01') { $('ernaehrungsart').value = 'vegan'; $('preisMax').value = '10'; }
  if (id === 'T02') {
    $('ernaehrungsart').value = 'vegan';
    document.querySelector('input[data-gruppe="allergie"][value="erdnuesse"]').checked = true;
  }
  if (id === 'T04') { $('kompassAktiv').checked = false; }
  suchen();
}

checkboxen('allergien', ALLERGENE, 'allergie');
checkboxen('vorlieben', MERKMALE, 'vorliebe');
checkboxen('abneigungen', MERKMALE, 'abneigung');
$('blickrichtung').addEventListener('input', e => { $('blickrichtungWert').textContent = e.target.value; });
$('blickrichtung').addEventListener('change', suchen);
$('suchen').addEventListener('click', suchen);
$('szenario').addEventListener('change', e => { if (e.target.value) { setzeSzenario(e.target.value); } });
zeichneRadar(0, []);

// Allows direct links to a test scenario, e.g. /basis-app/?szenario=T01
const szenarioAusUrl = new URLSearchParams(window.location.search).get('szenario');
if (szenarioAusUrl) {
  setzeSzenario(szenarioAusUrl);
}
