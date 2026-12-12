// Generates the daily-learning tables the app reads (app/src/main/assets/learning/*.txt) and the expected values its
// tests compare with (app/src/test/resources/learning/expected.txt).
//
// The schedules come from @hebcal/learning (BSD-2-Clause, Copyright (c) 2026, hebcal). This script only turns each
// schedule into a table of Hebrew lines; the app picks the line for a date by plain arithmetic, so it needs no network
// and no library, and works for any year. Run again after updating @hebcal/learning:
//
//   cd tools/learning && npm ci && npm run generate
//
// Kinds of table:
//   cycle    the schedule repeats every N days from a start date: line i is the reading of day start + i (mod N)
//   vilna    Yerushalmi Yomi (Vilna): one daf a day, no daf on Yom Kippur and Tisha B'Av; line i is the i-th daf
import { HDate, Locale, gematriya } from '@hebcal/core';
import { greg2abs } from '@hebcal/hdate';
import * as L from '@hebcal/learning';
import { createHash } from 'node:crypto';
import fs from 'node:fs';

const OUT = new URL('../../app/src/main/assets/learning/', import.meta.url);
const TEST = new URL('../../app/src/test/resources/learning/', import.meta.url);
const EPOCH = greg2abs(new Date(1970, 0, 1)); // R.D. of 1 January 1970: R.D. minus this is Java's epoch day

const he = s => {
    const t = Locale.lookupTranslation(s, 'he-x-NoNikud') ?? Locale.lookupTranslation(s, 'he');
    if (!t) throw new Error(`no Hebrew name for ${s}`);
    return t;
};
const g = n => {
    const v = Number(n);
    if (!Number.isInteger(v) || v <= 0) throw new Error(`not a number: ${n}`);
    return gematriya(v);
};
const same = (a, b) => b === undefined || String(a) === String(b);
const range = (a, b) => (same(a, b) ? g(a) : `${g(a)}–${g(b)}`);

// ---------- the Hebrew wording of each schedule ----------
const daf = r => `${he(r.name)} ${g(r.blatt)}`;

const amud = r => `${he(r.name)} ${g(r.amud)} ע״${r.side === 'a' ? 'א' : 'ב'}`;

function mishna(pair) {
    const [a, b] = pair;
    const [ca, ma] = a.v.split(':');
    const [cb, mb] = b.v.split(':');
    if (a.k === b.k && ca === cb) return `${he(a.k)} פרק ${g(ca)}, משניות ${range(ma, mb)}`;
    const second = a.k === b.k ? `פרק ${g(cb)} משנה ${g(mb)}` : `${he(b.k)} פרק ${g(cb)} משנה ${g(mb)}`;
    return `${he(a.k)} פרק ${g(ca)} משנה ${g(ma)} עד ${second}`;
}

const chapter = r => `${he(r.k)} פרק ${g(r.v)}`;

/**
 * A Rambam reading as a range. Most are chapters (a number, or "8-9"). The first days of the cycle read the introduction:
 * "Transmission of the Oral Law" and the two lists of mitzvot are counted in items, and the overview of the work as
 * "book:item" ("1:1-4:8" is books 1 to 4).
 */
const RAMBAM_ITEMS = new Set(['Transmission of the Oral Law', 'Positive Mitzvot', 'Negative Mitzvot']);
const RAMBAM_BOOKS = 'Overview of Mishneh Torah Contents';
function rambamPart(r) {
    const [a, b] = String(r.perek).split('-');
    const num = x => Number(String(x).split(':')[0]);
    return { name: r.name, from: num(a), to: num(b ?? a) };
}
function rambamText(x) {
    if (x.name === RAMBAM_BOOKS) return `${he(x.name)}, ספרים ${range(x.from, x.to)}`;
    if (RAMBAM_ITEMS.has(x.name)) return `${he(x.name)} ${range(x.from, x.to)}`;
    return `${he(x.name)} ${x.from === x.to ? 'פרק' : 'פרקים'} ${range(x.from, x.to)}`;
}

const rambam1 = r => rambamText(rambamPart(r));

function rambam3(list) {
    const groups = [];
    for (const r of list) {
        const x = rambamPart(r);
        const last = groups[groups.length - 1];
        if (last && last.name === x.name && last.to + 1 === x.from) last.to = x.to;
        else groups.push(x);
    }
    return groups.map(rambamText).join('; ');
}

const SHM_TEXT = {
    'Maimonides’ Introduction to Sefer Hamitzvot': 'הקדמת הרמב״ם לספר המצוות',
    'Principle 1-3': 'שורשים א׳–ג׳',
    'Principle 4-9': 'שורשים ד׳–ט׳',
    'Principle 10-14': 'שורשים י׳–י״ד',
    'Nusach HaTefila': 'נוסח התפילה',
    'Order of Prayer': 'סדר התפילות',
    'Text of the Haggadah': 'נוסח ההגדה',
    'Laws of Megillah and Chanukah Chapters 1-2': 'הלכות מגילה וחנוכה פרקים א׳–ב׳',
    'Laws of Megillah and Chanukah Chapters 3-4': 'הלכות מגילה וחנוכה פרקים ג׳–ד׳',
};
function seferHaMitzvot(r) {
    const parts = [];
    for (const t of r.reading.split(', ')) {
        const m = /^([PN])(\d+)$/.exec(t);
        const kind = m ? (m[1] === 'P' ? 'מצוות עשה' : 'מצוות לא תעשה') : null;
        const last = parts[parts.length - 1];
        if (m && last && last.kind === kind) last.items.push(g(m[2]));
        else if (m) parts.push({ kind, items: [g(m[2])] });
        else if (SHM_TEXT[t]) parts.push({ text: SHM_TEXT[t] });
        else throw new Error(`unknown Sefer HaMitzvot entry ${t}`);
    }
    return parts.map(p => (p.text ? p.text : `${p.kind} ${p.items.join(', ')}`)).join('; ');
}

// ---------- the schedules ----------
const mishnaIndex = new L.MishnaYomiIndex();
const nachIndex = new L.NachYomiIndex();
/** The first day a schedule has a reading: from a few days before the given date, the first one the library accepts. */
function startOf(d, fn) {
    for (let a = greg2abs(d) - 3; a < greg2abs(d) + 4; a++) {
        try { fn(new HDate(a)); return a; } catch { /* before the start */ }
    }
    throw new Error(`no start near ${d}`);
}

/** id: file name and the key the app stores; label: what the app shows; fn: hebcal reading to Hebrew, or null for "none today". */
const SCHEDULES = [
    { id: 'bavli', kind: 'cycle', start: greg2abs(new Date(1975, 5, 24)), fn: h => daf(new L.DafYomi(h)) },
    { id: 'yerushalmi', kind: 'vilna', start: L.vilna.startAbs, fn: h => { const r = L.yerushalmiYomi(h, L.vilna); return r ? daf(r) : null; } },
    { id: 'yerushalmi_oz', kind: 'cycle', start: L.schottenstein.startAbs, fn: h => daf(L.yerushalmiYomi(h, L.schottenstein)) },
    { id: 'amud', kind: 'cycle', start: L.dirshuAmudYomiStart, fn: h => amud(L.calculateDirshuAmud(h)) },
    { id: 'mishna', kind: 'cycle', start: L.mishnaYomiStart, fn: h => mishna(mishnaIndex.lookup(h)) },
    { id: 'perek', kind: 'cycle', start: L.perekYomiStart, fn: h => chapter(L.perekYomi(h)) },
    { id: 'nach', kind: 'cycle', start: L.nachYomiStart, fn: h => chapter(nachIndex.lookup(h)) },
    { id: 'rambam1', kind: 'cycle', start: startOf(new Date(1984, 3, 29), L.dailyRambam1), fn: h => rambam1(L.dailyRambam1(h)) },
    { id: 'rambam3', kind: 'cycle', start: startOf(new Date(1984, 3, 29), L.dailyRambam3), fn: h => rambam3(L.dailyRambam3(h)) },
    { id: 'sefer_hamitzvot', kind: 'cycle', start: startOf(new Date(1984, 3, 29), L.seferHaMitzvot), fn: h => seferHaMitzvot(L.seferHaMitzvot(h)) },
];

const LIMIT = greg2abs(new Date(2241, 0, 1)); // the app's calendar ends in 2240 (Hebrew 6000); every table is checked up to it
const reading = (s, abs) => s.fn(new HDate(abs));

function cycleLength(s) {
    // the shortest period that holds for every day from the start to the limit
    const first = [];
    for (let a = s.start; a < s.start + 6000; a++) first.push(reading(s, a));
    for (let n = 1; n < 6000; n++) {
        let ok = true;
        for (let i = 0; i + n < first.length && ok; i++) ok = first[i] === first[i + n];
        if (ok) return n;
    }
    throw new Error(`${s.id}: no cycle found`);
}

function header(s, extra) {
    return [
        `# ${s.id}: generated by tools/learning/generate.mjs from @hebcal/learning (BSD-2-Clause, Copyright (c) 2026, hebcal).`,
        '# Do not edit by hand.',
        ...extra,
    ];
}

function writeCycle(s) {
    const n = cycleLength(s);
    const lines = [];
    for (let i = 0; i < n; i++) lines.push(reading(s, s.start + i));
    for (let a = s.start; a < LIMIT; a++) {
        if (reading(s, a) !== lines[(a - s.start) % n]) throw new Error(`${s.id}: not periodic at ${new HDate(a)}`);
    }
    return [...header(s, [`kind cycle`, `start ${s.start - EPOCH}`, `length ${n}`]), ...lines];
}

function writeVilna(s) {
    const cfg = L.vilna;
    const dapim = [];
    for (const [name, count] of cfg.shas) for (let i = 1; i <= count; i++) dapim.push(daf({ name, blatt: i }));
    return [...header(s, [`kind vilna`, `start ${cfg.startAbs - EPOCH}`, `length ${dapim.length}`]), ...dapim];
}

/** How each kind of table is written. */
const WRITE = {
    cycle: writeCycle,
    vilna: writeVilna,
};

fs.mkdirSync(OUT, { recursive: true });
fs.mkdirSync(TEST, { recursive: true });
// BSD-2-Clause: the notice travels with the tables, inside the app, and with the source
const notice = 'The daily-learning tables in this folder are generated from @hebcal/learning:\n\n'
    + fs.readFileSync(new URL('node_modules/@hebcal/learning/LICENSE', import.meta.url), 'utf8');
fs.writeFileSync(new URL('NOTICE.txt', OUT), notice);
fs.mkdirSync(new URL('../../docs/licenses/', import.meta.url), { recursive: true });
fs.writeFileSync(new URL('../../docs/licenses/hebcal-learning.txt', import.meta.url), notice);
for (const s of SCHEDULES) {
    const lines = WRITE[s.kind](s);
    fs.writeFileSync(new URL(`${s.id}.txt`, OUT), lines.join('\n') + '\n');
    console.log(s.id.padEnd(18), s.kind.padEnd(7), lines.length - 2, 'lines');
}

// ---------- what the tests expect ----------
// For each schedule, in one block (so a new schedule adds a block and changes no other line): the SHA-256 of every day's
// reading from 1 January 1990 to 31 December 2240, one per line, an empty line where there is none (or the schedule had
// not started yet); then a readable sample every 97 days.
const from = greg2abs(new Date(1990, 0, 1)), to = greg2abs(new Date(2240, 11, 31));
const started = (s, a) => s.start === undefined || a >= s.start; // a schedule with a start date has nothing before it
const out = ['# generated by tools/learning/generate.mjs; checked by DailyLearningTest', `range ${from - EPOCH} ${to - EPOCH}`];
for (const s of SCHEDULES) {
    const h = createHash('sha256');
    for (let a = from; a <= to; a++) h.update((started(s, a) ? reading(s, a) ?? '' : '') + '\n');
    out.push(`sha256 ${s.id} ${h.digest('hex')}`);
    for (let a = from; a <= to; a += 97) out.push(`day ${a - EPOCH} ${s.id}\t${started(s, a) ? reading(s, a) ?? '' : ''}`);
}
fs.writeFileSync(new URL('expected.txt', TEST), out.join('\n') + '\n');
console.log('expected.txt', out.length, 'lines');
