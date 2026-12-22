// A small version of Quanta's calculator: exact fractions where possible, decimals otherwise.
const gcd = (a, b) => { a = a < 0n ? -a : a; b = b < 0n ? -b : b; while (b) [a, b] = [b, a % b]; return a; };
const rat = (n, d = 1n) => { if (!d) throw Error('Can’t divide by 0'); if (d < 0n) { n = -n; d = -d; } const g = gcd(n, d) || 1n; return { n: n / g, d: d / g }; };
const real = v => { if (Number.isNaN(v)) throw Error('Math error'); if (!Number.isFinite(v)) throw Error('Too large'); return { v }; };
const val = x => 'v' in x ? x.v : Number(x.n) / Number(x.d), both = (a, b) => !('v' in a) && !('v' in b);
const add = (a, b) => both(a, b) ? rat(a.n * b.d + b.n * a.d, a.d * b.d) : real(val(a) + val(b)), neg = a => 'v' in a ? real(-a.v) : rat(-a.n, a.d);
const mul = (a, b) => both(a, b) ? rat(a.n * b.n, a.d * b.d) : real(val(a) * val(b));
const div = (a, b) => { if (!val(b)) throw Error('Can’t divide by 0'); return both(a, b) ? rat(a.n * b.d, a.d * b.n) : real(val(a) / val(b)); };
const pow = (a, b) => { if (both(a, b) && b.d === 1n && b.n > -200n && b.n < 200n) return b.n < 0n ? div(rat(1n), pow(a, neg(b))) : rat(a.n ** b.n, a.d ** b.n); const r = Math.pow(val(a), val(b)), k = Math.round(r); return Math.abs(r - k) < 1e-12 && Math.abs(k) < 1e15 ? rat(BigInt(k)) : real(r); };
const tidy = v => { const r = Number(v.toPrecision(14)); const s = String(r); if (/^-?\d+(\.\d{1,3})?$/.test(s)) return num(s); return real(v); };
const num = s => { const [i, f = ''] = s.split('.'); return rat(BigInt((i || '0') + f), 10n ** BigInt(f.length)); };
const trig = { sin: Math.sin, cos: Math.cos, tan: Math.tan };

export function evaluate(tokens) {
  const t = tokens.join('').match(/\d*\.?\d+|\d+\.?|sin|cos|tan|ln|lg|[^\s]/g) || []; let i = 0; if (!t.length) throw Error('');
  const start = () => i < t.length && /^[\d.(πe√]|^(sin|cos|tan|ln|lg)/.test(t[i]);
  const sum = () => { let a = prod(); while (t[i] === '+' || t[i] === '−') { const m = t[i++] === '−'; let b = prod(); if (b.pct) b = mul(a, b); a = add(a, m ? neg(b) : b); } return a; };
  const prod = () => { let a = juxt(); while (t[i] === '×' || t[i] === '÷') { const o = t[i++], b = juxt(); a = o === '×' ? mul(a, b) : div(a, b); } return a; };
  const juxt = () => { let a = unary(); while (start()) a = mul(a, unary()); return a; };
  const unary = () => { if (t[i] === '−') { i++; return neg(unary()); } let a = post(); if (t[i] === '^') { i++; a = pow(a, unary()); } return a; };
  const post = () => { let a = prim(); for (;;) { if (t[i] === '²') { i++; a = mul(a, a); } else if (t[i] === '⁻') { i++; a = div(rat(1n), a); } else if (t[i] === '%') { i++; a = { ...div(a, rat(100n)), pct: true }; } else if (t[i] === '!') { i++; const n = val(a); if (n < 0 || n % 1 || n > 170) throw Error('Math error'); let r = 1n; for (let k = 2n; k <= BigInt(n); k++) r *= k; a = rat(r); } else return a; } };
  const group = () => { const a = sum(); if (t[i] === ')') i++; else if (i < t.length) throw Error(''); return a; };
  const prim = () => { const k = t[i++]; if (k === undefined) throw Error(''); if (/^[\d.]/.test(k)) return num(k); if (k === '(') return group(); if (k === 'π') return real(Math.PI); if (k === 'e') return real(Math.E);
    if (/^(sin|cos|tan|ln|lg|√)$/.test(k)) { if (t[i] !== '(') throw Error(''); i++; const x = val(group()); if (k === '√') { if (x < 0) throw Error('Math error'); return tidy(Math.sqrt(x)); } if (k === 'ln' || k === 'lg') { if (x <= 0) throw Error('Math error'); return tidy(k === 'ln' ? Math.log(x) : Math.log10(x)); } if (k === 'tan' && Math.abs(x % 180) === 90) throw Error('Math error'); return tidy(trig[k](x * Math.PI / 180)); } throw Error(''); };
  const a = sum(); if (i < t.length) throw Error(''); return a;
}
/** 1234567 → 12,34,567 */
export const group = s => { const m = s.match(/^(−?)(\d+)(.*)$/); if (!m || m[2].length < 4) return s; return m[1] + m[2].slice(0, -3).replace(/\B(?=(\d{2})+$)/g, ',') + ',' + m[2].slice(-3) + m[3]; };
export const show = x => { const v = val(x); if (!v) return '0'; const a = Math.abs(v); if (a >= 1e15 || a < 1e-6) { const [m, e] = v.toExponential(8).split('e'); return `${+m}×10<sup>${+e}</sup>`.replaceAll('-', '−'); } return group(Number(v.toPrecision(12)).toLocaleString('en-US', { useGrouping: false, maximumFractionDigits: 14 }).replace('-', '−')); };
export const fraction = x => 'v' in x || x.d === 1n || x.d > 99999n ? null : [String(x.n).replace('-', '−'), String(x.d)];
