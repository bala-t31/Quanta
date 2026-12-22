// The shapes the lights take: four operators, a curve, the periodic table and a rupee sign.
import { ELEMENTS } from './elements.js';
const hex = c => [1, 3, 5].map(i => parseInt(c.slice(i, i + 2), 16) / 255), R = Math.random, ORANGE = hex('#ff7a2f'), GOLD = hex('#ffb547'), RED = hex('#e2401c');
const make = (n, f) => { const d = new Float32Array(n * 8); for (let i = 0; i < n; i++) d.set(f(i, i / n), i * 8); return d; };
const gauss = () => (R() + R() + R() - 1.5) / 1.5, dust = (asp, id = 0) => [gauss() * asp * 9, gauss() * 8, -7 + R() * 14, .02 + R() * .03, ...ORANGE.map(x => x * .3), id];
/** Lights filling whatever is drawn on a 240 px square; the rim is brighter. */
function drawn(n, asp, size, paint, tint) {
  const S = 240, c = document.createElement('canvas'); c.width = c.height = S; const x = c.getContext('2d', { willReadFrequently: true }); paint(x, S); const px = x.getImageData(0, 0, S, S).data, on = []; for (let i = 0; i < S * S; i++) if (px[i * 4 + 3] > 120) on.push(i); const edge = on.filter(i => [1, -1, S, -S].some(k => !(px[(i + k * 2) * 4 + 3] > 120)));
  return make(n, (i, f) => { if (f > .88) return dust(asp); const rim = f < .36, from = rim ? edge : on, k = from[Math.floor(R() * from.length)], X = (k % S + R()) / S - .5, Y = .5 - (Math.floor(k / S) + R()) / S; return [X * size, Y * size, rim ? (R() < .5 ? -.3 : .3) : gauss() * .34, rim ? .05 : .045 + R() * .05, ...tint(X, Y).map(v => v * (rim ? 1 : .6)), 0]; });
}
const operators = (n, asp) => drawn(n, asp, 8.4, (x, S) => { x.scale(S / 64, S / 64); x.lineWidth = 7.5; x.lineCap = 'round'; x.stroke(new Path2D('M7 18h18M16 9v18M40 10l16 16M56 10L40 26M7 47h18M39 42h18M39 52h18')); }, (X, Y) => X > 0 && Y < 0 ? GOLD : Y > 0 ? ORANGE : RED);
const rupee = (n, asp) => drawn(n, asp, 8, (x, S) => { x.scale(S / 24, S / 24); x.lineWidth = 2.5; x.lineCap = x.lineJoin = 'round'; x.stroke(new Path2D('M6 3.500H18M6 8.500H18M6 3.500H9.500C16.500 3.500 16.500 13.500 9.500 13.500H6L15 21')); }, (X, Y) => Y > .1 ? GOLD : ORANGE);
export const FNS = [['sin x', x => 2.1 * Math.sin(x * 1.25)], ['x²', x => x * x * .62 - 2.6], ['x³ − 3x', x => (x * x * x / 3 - 1.6 * x) * .85], ['1/x', x => Math.abs(x) < .16 ? NaN : 1.1 / x]];
export function curve(n, asp, tall, fn) { const w = tall ? Math.min(4.6 * asp, 4) : 4.3, h = 3.5;
  return make(n, (i, f) => { if (f > .93) return dust(asp, 0); if (f > .7) { const a = R(), k = Math.floor(R() * 9) - 4, v = R() < .5, main = k === 0, q = a * 2 - 1; return [v ? k / 4 * w : q * w, v ? q * h : k / 4 * h, -.2, main ? .035 : .022, ...(main ? [.55, .5, .46] : [.2, .17, .15]), 0]; } const u = i / n / .7, x = (u * 2 - 1) * w, y = fn(x); if (Number.isNaN(y) || Math.abs(y) > h) return dust(asp, u); const m = u; return [x + gauss() * .05, y + gauss() * .05, gauss() * .16, .05 + R() * .05, ...GOLD.map((v, j) => v * (1 - m) + RED[j] * m), u]; }); }
const KIND = { a: '#ff453a', b: '#ff9f0a', t: '#e0b400', p: '#30b0c7', m: '#34c759', n: '#3f9bff', h: '#7d7bff', g: '#c86dff', l: '#ff6482', c: '#c9a577' }, END = [2, 10, 18, 36, 54, 86, 118], has = (s, l) => l.split(' ').includes(s);
/** Where each element sits: the 18 columns, with the two long rows below. */
export const TABLE = ELEMENTS.map(e => { const p = END.findIndex(z => e.z <= z) + 1, i = e.z - (p > 1 ? END[p - 2] : 0) - 1; let col, row = p; if (p === 1) col = e.z === 1 ? 1 : 18; else if (p < 4) col = i < 2 ? i + 1 : i + 11; else if (p < 6) col = i + 1; else if (i < 3) col = i + 1; else if (i <= 16) { col = i; row = p + 2.6; } else col = i - 13;
  const k = col === 18 && row < 8 ? 'g' : has(e.s, 'F Cl Br I At Ts') ? 'h' : has(e.s, 'H C N O P S Se') ? 'n' : has(e.s, 'B Si Ge As Sb Te') ? 'm' : p > 5 && i > 1 && i < 17 ? p === 6 ? 'l' : 'c' : col === 1 ? 'a' : col === 2 ? 'b' : col < 13 ? 't' : 'p'; return { ...e, x: (col - 9.5) * .62, y: (5.2 - row) * .62, c: hex(KIND[k]) }; });
/** Each element's symbol, as places a light can sit. */
let marks; const symbols = () => marks ??= ELEMENTS.map(e => { const S = 48, c = document.createElement('canvas'); c.width = c.height = S; const x = c.getContext('2d', { willReadFrequently: true }); x.font = '700 27px system-ui, sans-serif'; x.textAlign = 'center'; x.textBaseline = 'middle'; x.fillText(e.s, S / 2, S / 2 + 1); const px = x.getImageData(0, 0, S, S).data, on = []; for (let i = 0; i < S * S; i++) if (px[i * 4 + 3] > 130) on.push([(i % S) / S - .5, .5 - Math.floor(i / S) / S]); return on; });
const table = (n, asp) => { const M = symbols(), big = n > 2e4 ? 1 : .8; return make(n, i => { const e = TABLE[Math.floor(i / n * 1.04 * 118)]; if (!e) return dust(asp, -1); let x, y, v; if (R() < .68) { [x, y] = M[e.z - 1][Math.floor(R() * M[e.z - 1].length)]; x += R() * .02; y += R() * .02; v = 1.15; } else { const a = R() - .5, b = R() < .5 ? -.5 : .5, side = R() < .5; x = side ? a : b; y = side ? b : a; v = .75; } return [e.x + x * .52, e.y + y * .52, gauss() * .03, (.026 + R() * .016) * big, ...e.c.map(c => (c * .8 + .2) * v), e.z - 1]; }); };
const ring = (n, asp, r, sq, glow = .8) => make(n, (i, f) => { if (f > .82) return dust(asp); const a = R() * 6.283, k = Math.floor(R() * 3), w = r + k * .55 + gauss() * .09; return [Math.cos(a) * w, Math.sin(a) * w * sq, Math.sin(a + k * 2.1) * .35, .03 + R() * .04, ...[GOLD, ORANGE, RED][k].map(v => v * glow), 0]; });

export function buildShapes(n, W, H, fn) {
  const asp = W / H, tall = asp < .95, half = 5 * asp, at = (w, y = tall ? 1.75 : 0) => [tall ? 0 : half * .44, y, 0, tall ? Math.min(half * 1.76 / w, .6) : Math.min(half * .98 / w, 1)], S = {
    hero: { mode: 0, data: operators(n, asp), rot: [.08, 0], sway: .32, off: at(8.4) }, graph: { mode: 3, data: curve(n, asp, tall, fn), rot: [0, 0], sway: .1, off: at(tall ? 8 : 8.6) },
    elements: { mode: 4, data: table(n, asp), rot: [tall ? 0 : -.12, 0], sway: tall ? 0 : .06, off: [0, tall ? 1.5 : 1.25, 0, Math.min(half * 1.9 / 11.2, tall ? 1 : 1.12)] },
    units: { mode: 0, data: rupee(n, asp), rot: [.06, 0], sway: .45, off: tall ? [0, H < 700 ? 2.55 : 2.35, 0, H < 700 ? .33 : .44] : [0, .95, 0, .68] },
    phone: { mode: 0, data: ring(n, asp, tall ? 3.4 : 4.6, 1, tall ? .25 : .8), rot: [.5, 0], spin: .1, off: at(9, 0) }, get: { mode: 0, data: ring(n, asp, 2.3, .9), rot: [1.05, 0], spin: .14, off: [0, 1.7, 0, Math.min(1, half * 1.7 / 7)] } };
  S.phone.off[3] = 1; return { S, tall };
}
