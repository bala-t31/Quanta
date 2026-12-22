// The story: scrolling moves the swarm from shape to shape and the words along with it.
import { createField } from './field.js';
import { buildShapes, curve, FNS, TABLE } from './shapes.js';
import { createPhone, FEATURES } from './phone.js';
import { group } from './calc.js';
const $ = s => document.querySelector(s), root = document.documentElement, clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x)), smooth = (a, b, x) => { x = clamp((x - a) / (b - a)); return x * x * (3 - 2 * x); };
const el = (html, to, click) => { const e = document.createElement('button'); e.type = 'button'; e.innerHTML = html; e.onclick = click; to.append(e); return e; };

// ---- The phone and its examples
const device = $('#device'), list = $('#list'), line = $('#line'), phone = createPhone(); device.append(phone.el); let feature = -1, live = root.classList.contains('live');
const tabs = FEATURES.map(([id, name], i) => { const b = el(name, list, () => show(i, true)); b.setAttribute('role', 'tab'); b.id = 'f-' + id; b.setAttribute('aria-controls', 'device'); return b; });
function show(i, again) { if (i === feature && !again) return; feature = i; phone.play(i, !live); line.textContent = FEATURES[i][2]; device.setAttribute('aria-labelledby', tabs[i].id); tabs.forEach((b, j) => { b.setAttribute('aria-selected', i === j); b.tabIndex = i === j ? 0 : -1; }); const b = tabs[i]; list.scrollTo({ left: b.offsetLeft + b.offsetWidth / 2 - list.clientWidth / 2, behavior: 'smooth' }); }
list.addEventListener('keydown', e => { const d = { ArrowRight: 1, ArrowDown: 1, ArrowLeft: -1, ArrowUp: -1 }[e.key]; if (!d) return; e.preventDefault(); const b = tabs[(feature + d + tabs.length) % tabs.length]; b.focus({ preventScroll: true }); b.click(); });

// ---- The unit panel: the app's own factors
const FT = .09290304, SETS = [['Bigha', 14400 * FT, [['Katha', 720 * FT], ['Square feet', FT], ['Acre', 4046.8564224]]], ['Tola', 11.6638038, [['Grams', 1], ['Ratti', 11.6638038 / 96], ['Ounces', 28.349523125]]], ['Lakh', 1e5, [['Thousand', 1e3], ['Million', 1e6], ['Crore', 1e7]]]]; let set = 0;
const nice = v => { const a = Math.abs(v), s = a >= 1e15 ? v.toExponential(3) : a >= 1e6 ? v.toFixed(0) : String(+v.toPrecision(6)); return s.includes('e') ? s.replace('e+', ' × 10^') : group(s); };
const units = SETS.map(([name], i) => el(name, $('#us'), () => { set = i; convert(); }));
function convert() { const v = parseFloat($('#amt').value.replace(/,/g, '')), [, f, to] = SETS[set]; units.forEach((b, i) => b.setAttribute('aria-pressed', i === set)); $('#res').innerHTML = to.map(([n, g]) => `<div><dt>${n}</dt><dd>${Number.isFinite(v) ? nice(v * f / g) : '–'}</dd></div>`).join(''); }
$('#amt').addEventListener('input', convert); $('#amt').addEventListener('focus', e => e.target.select()); convert();

function plain() { live = false; root.classList.remove('live'); device.style.cssText = ''; device.inert = false; phone.el.style.setProperty('--s', Math.min(.9, (root.clientWidth - 40) / 380)); show(Math.max(0, feature), true); }
if (live) try { start(); } catch (e) { console.error(e); plain(); } else plain();

function start() {
  const small = Math.min(innerWidth, innerHeight) < 760, field = createField($('#gl'), small ? 15000 : 30000);
  const scenes = [['hero', 1], ['graph', 1.7], ['elements', 1.6], ['units', 1.6], ['phone', 1.9], ['get', .6]].map(([id, len]) => ({ id, len, el: $('#' + id) })); let at = 0; for (const s of scenes) { s.at = at; at += s.len; } const END = at, by = Object.fromEntries(scenes.map(s => [s.id, s]));
  let W, H, tall, quality = 1, world, shapeAt = '', fn = 0, replay = -9, over = -1, held = -1; const mouse = { x: 0, y: 0, sx: 0, sy: 0, px: 9, py: 9 };
  const upload = () => field.set(scenes.map(s => world.S[s.id]));
  const fns = FNS.map(([name], i) => el('y = ' + name, $('#fns'), () => { fn = i; mark(); world.S.graph.data = curve(field.count, W / H, tall, FNS[i][1]); upload(); replay = t; })), mark = () => fns.forEach((b, i) => b.setAttribute('aria-pressed', i === fn)); mark();
  function resize(force) {
    const w = root.clientWidth, h = innerHeight; if (!force && w === W && Math.abs(h - H) < 130 + (document.activeElement === $('#amt') ? 400 : 0) && matchMedia('(pointer: coarse)').matches) return; // the address bar or keyboard is not a new size
    const keep = H ? scrollY / H : 0; W = w; H = h; root.style.setProperty('--vh', H + 'px'); $('#run').style.height = (END + 1) * H + 'px'; if (keep && force !== 'quality') scrollTo(0, keep * H);
    field.size(W, H, Math.min(devicePixelRatio, small ? 2 : 1.75) * quality);
    if (shapeAt !== W + ',' + H) { shapeAt = W + ',' + H; world = buildShapes(field.count, W, H, FNS[fn][1]); tall = world.tall; upload(); over = held = -1; }
    if (feature < 0) { feature = 0; tabs.forEach((b, j) => b.setAttribute('aria-selected', !j)); line.textContent = FEATURES[0][2]; feature = -1; }
    const words = line.closest('.words'), top = tall ? words.offsetTop + line.offsetTop + line.offsetHeight + 14 : 88, s = Math.min((H - top - (tall ? 14 : 28)) / 800, tall ? (W - 24) / 380 : 1.05); phone.el.style.setProperty('--s', s); device.style.width = 380 * s + 'px'; device.style.left = (tall ? (W - 380 * s) / 2 : W * .71 - 190 * s) + 'px'; device.style.top = top + 'px';
  }
  addEventListener('pointermove', e => { mouse.x = e.clientX / W * 2 - 1; mouse.y = 1 - e.clientY / H * 2; if (e.pointerType === 'mouse') { mouse.px = mouse.x; mouse.py = mouse.y; if (now === 'elements') over = under(e.clientX, e.clientY); } });
  document.addEventListener('pointerleave', () => { mouse.px = mouse.py = 9; over = -1; });
  addEventListener('click', e => { if (now !== 'elements' || e.target.closest('a,button')) return; const i = under(e.clientX, e.clientY); held = i === held ? -1 : i; });
  const shift = () => [mouse.sx * .07, -mouse.sy * .05], spot = p => field.place({ ...world.S.elements, rot: [world.S.elements.rot[0], (world.S.elements.sway || 0) * Math.sin(t * .35)] }, p, shift(), W, H);
  function under(x, y) { let best = -1, near = 1; TABLE.forEach((d, i) => { const [a, b, k] = spot([d.x, d.y, 0]), r = Math.max(Math.abs(a - x), Math.abs(b - y)) / (k * world.S.elements.off[3] * .36); if (r < near) { near = r; best = i; } }); return best; }

  let now = 'hero', t = 0, S = scrollY, last = 0, slow = 0, frames = 0, lit = ''; const memo = new Map(), write = (e, v) => { if (memo.get(e) !== v) { memo.set(e, v); e.textContent = v; } };
  function step(dt) {
    t += dt; S += (scrollY - S) * (1 - Math.exp(-11 * dt)); if (Math.abs(scrollY - S) < .3) S = scrollY; const g = Math.min(S / H, END); mouse.sx += (mouse.x - mouse.sx) * (1 - Math.exp(-4 * dt)); mouse.sy += (mouse.y - mouse.sy) * (1 - Math.exp(-4 * dt));
    let mix = 0; scenes.forEach((s, i) => { if (i) mix += smooth(s.at - .5, s.at + .12, g); }); now = scenes[Math.round(mix)].id;
    scenes.forEach((s, i) => { const end = s.at + s.len, a = i ? smooth(s.at - .12, s.at + .16, g) : 1, b = i < scenes.length - 1 ? smooth(end - .52, end - .24, g) : 0, o = Math.round(a * (1 - b) * 100) / 100; if (memo.get(s) === o) return; memo.set(s, o); s.el.classList.toggle('on', o > 0); s.el.inert = o < .5; s.el.style.setProperty('--o', o); s.el.style.setProperty('--y', ((1 - a) * 40 - b * 40).toFixed(1) + 'px'); });
    const d = now === 'elements' ? over >= 0 ? over : held : -1, chip = $('#el'); chip.classList.toggle('in', d >= 0); if (d >= 0) { const e = TABLE[d], [x, y, k] = spot([e.x, e.y, 0]); write(chip.firstElementChild, `${e.z} · ${e.s}`); write(chip.lastElementChild, `${e.n}, ${e.m[0] === '*' ? `[${e.m.slice(1)}]` : e.m}`); const half = chip.offsetWidth / 2 + 10; chip.style.transform = `translate(${clamp(x, half, W - half).toFixed(1)}px,${Math.max(140, y - k * world.S.elements.off[3] * .4).toFixed(1)}px) translate(-50%,-100%)`; }
    { const p = g - by.phone.at, up = smooth(-.3, .2, p) * (1 - smooth(1.42, 1.75, p)); if (p > -.05 && feature < 0) show(0); if (memo.get(device) !== up) { memo.set(device, up); device.inert = up < .9; } device.style.transform = `perspective(1600px) translate3d(0,${((1 - up) * H * .5).toFixed(1)}px,0) rotateX(${((1 - up) * 24).toFixed(2)}deg) rotateY(${(tall ? 0 : mouse.sx * 5 - 5 * (1 - up)).toFixed(2)}deg)`; device.style.opacity = smooth(.02, .5, up); }
    const grow = Math.min(smooth(by.graph.at - .15, by.graph.at + .55, g), replay < 0 ? 1 : smooth(0, 1.3, t - replay)) * 1.03;
    field.draw(mix, { t, sel: d, grow, net: [1, 1], shift: shift(), push: now === 'elements' || now === 'phone' ? [9, 9] : [mouse.px, mouse.py] });
    if (lit !== now) { lit = now; root.classList.toggle('tuck', now === 'phone'); document.querySelectorAll('.top nav a').forEach(a => a.classList.toggle('on', a.hash === '#' + now)); }
  }
  const stops = { hero: 0, graph: by.graph.at + .65, elements: by.elements.at + .5, units: by.units.at + .5, phone: by.phone.at + .6, get: END };
  document.querySelectorAll('a[href^="#"]').forEach(a => a.addEventListener('click', e => { const to = stops[a.hash.slice(1)]; if (to !== undefined) { e.preventDefault(); scrollTo({ top: to * H, behavior: 'smooth' }); } }));
  const frame = ms => { requestAnimationFrame(frame); if (document.hidden || scrollY > (END + 1.05) * H || window.__q.lock) { last = ms; return; } const dt = Math.min(.05, (ms - last) / 1000); last = ms;
    if (++frames > 40) { slow = slow * .95 + (dt > .024 ? .05 : 0); if (slow > .6 && quality > .5) { quality *= .8; slow = frames = 0; resize('quality'); } } step(dt); };
  window.__q = { step, stops, get H() { return H; }, set S(v) { S = v; }, spot }; resize(true); addEventListener('resize', () => resize()); document.fonts?.ready.then(() => resize('fonts')); requestAnimationFrame(frame);
}
