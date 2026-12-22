// Quanta's calculator screen, working. Same keys, colours and layout as the app.
import { evaluate, show, fraction } from './calc.js';
const K = (t, c = '', v = t) => ({ t, c, v });
const n = d => K(d), BASIC = [K('AC', 'c'), K('⌫', 'c'), K('%', 'o'), K('÷', 'o'), n('7'), n('8'), n('9'), K('×', 'o'), n('4'), n('5'), n('6'), K('−', 'o'), n('1'), n('2'), n('3'), K('+', 'o'), n('00'), n('0'), n('.'), K('=', 'e')];
const f = (t, v = t) => K(t, 'f', v), SCI = [f('x²', '²'), f('√', '√('), f('sin', 'sin('), f('cos', 'cos('), f('tan', 'tan('), f('x<sup>y</sup>', '^('), f('lg', 'lg('), f('ln', 'ln('), f('('), f(')'), f('1/x', '⁻'), K('AC', 'c'), K('⌫', 'c'), K('%', 'o'), K('÷', 'o'), f('x!', '!'), n('7'), n('8'), n('9'), K('×', 'o'), f('π'), n('4'), n('5'), n('6'), K('−', 'o'), f('e'), n('1'), n('2'), n('3'), K('+', 'o'), n('00'), n('0'), n('.'), K('=', 'e')];
// id, tab, line, scientific?, keys to press
export const FEATURES = [
  ['gst', 'Add 18% GST', 'Lakhs and crores are grouped the Indian way.', false, ['1', '5', '0', '0', '0', '0', '+', '1', '8', '%', '=']],
  ['frac', 'Fractions', 'Tap a/b to switch between fraction and decimal.', true, ['1', '÷', '3', '+', '1', '÷', '6', '=']],
  ['trig', 'Scientific', 'The keys you know from a school calculator.', true, ['sin(', '3', '0', ')', '+', '2', '^(', '5', ')', '=']],
  ['root', 'Live answers', 'The answer appears while you type.', true, ['√(', '1', '4', '4', ')', '×', '5', '!']],
];
export function createPhone() {
  const el = document.createElement('div'); el.className = 'ph'; el.innerHTML = '<div><div class="scr"><div class="sb"><span>9:41</span><i></i></div><div class="mode"><button type="button">Basic</button><button type="button">Scientific</button></div><div class="out"><div class="ex"></div><div class="re" aria-live="polite"></div></div><div class="keys"></div><div class="dock" aria-hidden="true"><div><span>Calculate</span><span>Convert</span><span>Tools</span><span>History</span></div></div></div></div>';
  const q = s => el.querySelector(s), scr = q('.scr'), ex = q('.ex'), re = q('.re'), keys = q('.keys'), modes = el.querySelectorAll('.mode button'); let t = [], done = false, res = null, frac = false, err = '', timer = 0;
  // 2^(3+1) reads as a raised power; its own brackets stay hidden.
  const pretty = () => { let out = '', depth = 0; const up = []; for (const k of t) { if (k === '^(') { out += '<sup>'; up.push(depth++); } else if (k === ')') { depth--; if (up.length && up.at(-1) === depth) { up.pop(); out += '</sup>'; } else out += ')'; } else { if (k.endsWith('(')) depth++; out += k === '⁻' ? '<sup>−1</sup>' : k; } } return (out + '</sup>'.repeat(up.length)).replace(/\d{4,}(?!\d*\.\d*\d)/g, d => d.slice(0, -3).replace(/\B(?=(\d{2})+$)/g, ',') + ',' + d.slice(-3)); };
  function draw() { scr.classList.toggle('done', done); const len = t.join('').length; ex.className = 'ex' + (len > 20 ? ' l' : len > 11 ? ' m' : ''); ex.innerHTML = t.length ? pretty() : '0'; re.className = 're' + (err ? ' bad' : '');
    if (err) { re.textContent = err; return; } let r = res; if (!done) { r = null; if (t.some(k => !/^[\d.]+$/.test(k))) try { r = evaluate(t); } catch {} } if (!r) { re.innerHTML = ''; return; } const fr = done && fraction(r), s = show(r); if (done && s.length > 13) re.classList.add('l');
    re.innerHTML = (fr ? `<button type="button" class="ab" aria-label="Switch between fraction and decimal">${frac ? '0.5' : 'a/b'}</button>` : '') + '<span>=</span>' + (fr && frac ? `<span class="fr"><span>${fr[0]}</span><span>${fr[1]}</span></span>` : `<span>${s}</span>`); }
  function press(k) { err = '';
    if (k === 'AC') { t = []; done = false; res = null; } else if (k === '⌫') { if (done) done = false; else t.pop(); }
    else if (k === '=') { if (!t.length || done) return; try { res = evaluate(t); done = true; frac = false; } catch (e) { err = e.message || 'Check the sum'; } }
    else { if (done) { const go = /^[+−×÷%²⁻!]|^\^/.test(k), s = res; done = false; t = go ? show(s).includes('<') ? [] : [...('v' in s ? String(+s.v.toPrecision(14)) : s.d === 1n ? String(s.n) : `(${s.n}÷${s.d})`).replaceAll('-', '−')] : []; } if (t.length < 34) t.push(...(k === '00' ? ['0', '0'] : [k])); }
    draw(); }
  function mode(sci) { if (scr.classList.contains('sci') === sci && keys.childElementCount) return; scr.classList.toggle('sci', sci); modes.forEach((b, i) => b.setAttribute('aria-pressed', !!i === sci)); keys.innerHTML = (sci ? SCI : BASIC).map(k => `<button type="button" class="${k.c}" data-k="${k.v}">${k.t}</button>`).join(''); if (sci) keys.lastElementChild.style.gridColumn = 'span 2'; }
  const stop = () => { clearInterval(timer); timer = 0; };
  modes.forEach((b, i) => b.onclick = () => { stop(); mode(!!i); });
  keys.addEventListener('click', e => { const b = e.target.closest('button'); if (b) { stop(); press(b.dataset.k); } }); re.addEventListener('click', e => { if (e.target.closest('.ab')) { stop(); frac = !frac; draw(); } });
  mode(false); draw();
  return { el, press, /** Plays an example, one key at a time. */ play(i, still) { stop(); const [, , , sci, list] = FEATURES[i]; mode(sci); press('AC'); if (still) { list.forEach(press); if (i === 1) { frac = true; draw(); } return; } let j = 0; timer = setInterval(() => { const k = list[j++]; if (k === undefined) { stop(); if (i === 1) { frac = true; draw(); } return; } press(k); const b = [...keys.children].find(b => b.dataset.k === k); if (b) { b.classList.add('hit'); setTimeout(() => b.classList.remove('hit'), 140); } }, 260); } };
}
