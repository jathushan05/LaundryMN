/* Dashboard 3D: pointer tilt + glare on cards/panels, flip-in on scroll,
   and the hero washing machine turns to follow the pointer. */
(() => {
  // Revenue sparkline + month-over-month trend, drawn from the same data as the revenue chart.
  window.drawSpark = function (boxId, trendId, vals) {
    const box = document.getElementById(boxId);
    if (!box) return;
    const data = (vals || []).map(Number).filter(Number.isFinite);
    if (data.length < 2) { box.remove(); return; }
    const render = () => {
      const w = Math.max(60, box.clientWidth), h = 36, pad = 3;
      const min = Math.min(...data), max = Math.max(...data), span = max - min || 1;
      const pts = data.map((v, i) => [
        (i / (data.length - 1)) * (w - pad * 2) + pad,
        h - pad - ((v - min) / span) * (h - pad * 2)
      ].map(n => n.toFixed(1)).join(',')).join(' ');
      box.innerHTML = `<svg viewBox="0 0 ${w} ${h}" width="${w}" height="${h}" focusable="false"><polyline class="spark-line" pathLength="1" points="${pts}"/></svg>`;
    };
    const last = data[data.length - 1], prev = data[data.length - 2];
    const dir = last >= prev ? 'up' : 'down';
    box.classList.add(dir);
    render();
    const trend = document.getElementById(trendId);
    if (trend && prev > 0) {
      const pct = ((last - prev) / prev) * 100;
      trend.textContent = (pct >= 0 ? '+' : '') + pct.toFixed(1).replace('.', ',') + '%';
      trend.classList.add(dir);
    }
    let t; window.addEventListener('resize', () => { clearTimeout(t); t = setTimeout(render, 150); });
  };

  const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const fine = window.matchMedia('(hover: hover) and (pointer: fine)').matches;
  if (reduce) return;

  const clamp = (v, a, b) => Math.min(b, Math.max(a, v));

  function collectTargets() {
    const cards = new Set();
    // Stat cards inside the animated grid: tilt the column wrapper (the card itself has an entrance animation).
    document.querySelectorAll('.stat-grid > *').forEach(el => cards.add(el));
    document.querySelectorAll('.content-area .stat-card, .content-area .insight-card').forEach(el => {
      if (!el.closest('.stat-grid')) cards.add(el);
    });
    const panels = new Set(document.querySelectorAll('.content-area .panel'));
    return { cards, panels };
  }

  function bindTilt(el, maxDeg) {
    el.classList.add('d3-tilt');
    if (!fine) return;
    el.addEventListener('pointermove', e => {
      const r = el.getBoundingClientRect();
      const px = (e.clientX - r.left) / r.width;
      const py = (e.clientY - r.top) / r.height;
      el.classList.add('is-hover');
      el.style.setProperty('--ry', ((px - 0.5) * 2 * maxDeg).toFixed(2) + 'deg');
      el.style.setProperty('--rx', ((0.5 - py) * 2 * maxDeg).toFixed(2) + 'deg');
      el.style.setProperty('--mx', (px * 100).toFixed(1) + '%');
      el.style.setProperty('--my', (py * 100).toFixed(1) + '%');
    });
    el.addEventListener('pointerleave', () => {
      el.classList.remove('is-hover');
      el.style.setProperty('--ry', '0deg');
      el.style.setProperty('--rx', '0deg');
    });
  }

  function bindReveal(els) {
    if (!('IntersectionObserver' in window)) return;
    const io = new IntersectionObserver(entries => {
      entries.forEach(entry => {
        if (!entry.isIntersecting) return;
        const el = entry.target;
        const delay = Number(el.dataset.d3Delay || 0);
        setTimeout(() => el.classList.add('in'), delay);
        io.unobserve(el);
      });
    }, { threshold: 0.12 });
    els.forEach((el, i) => {
      el.classList.add('d3-reveal');
      el.dataset.d3Delay = String((i % 4) * 90);
      io.observe(el);
    });
  }

  function bindMachine() {
    const hero = document.querySelector('.hero-3d');
    const machine = hero && hero.querySelector('.machine');
    if (!machine || !fine) return;
    window.addEventListener('pointermove', e => {
      const r = hero.getBoundingClientRect();
      const cx = r.left + r.width / 2;
      const dx = clamp((e.clientX - cx) / (window.innerWidth / 2), -1, 1);
      machine.style.setProperty('--m-ry', (dx * 28).toFixed(1) + 'deg');
    }, { passive: true });
  }

  document.addEventListener('DOMContentLoaded', () => {
    const { cards, panels } = collectTargets();
    cards.forEach(el => bindTilt(el, 9));
    panels.forEach(el => bindTilt(el, 2.2));
    // Stat cards already stagger in with the theme's own animation; flip in the rest.
    const revealEls = [...document.querySelectorAll('.content-area .insight-card, .content-area .panel')]
      .concat([...document.querySelectorAll('.content-area .row > div > .stat-card')].filter(el => !el.closest('.stat-grid')));
    bindReveal(revealEls);
    bindMachine();
  });
})();
