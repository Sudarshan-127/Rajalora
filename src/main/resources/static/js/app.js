(function () {
  var d = document;
  function $(s, c) { return (c || d).querySelector(s); }
  function $$(s, c) { return Array.prototype.slice.call((c || d).querySelectorAll(s)); }
  function toast(msg) {
    var t = d.createElement('div'); t.className = 'toast'; t.textContent = msg; d.body.appendChild(t);
    requestAnimationFrame(function () { t.classList.add('show'); });
    setTimeout(function () { t.classList.remove('show'); setTimeout(function () { t.remove(); }, 300); }, 2200);
  }

  // ----- side menu -----
  var drawer = $('#drawer'), overlay = $('#overlay');
  function setDrawer(open) {
    if (!drawer) return;
    drawer.classList.toggle('open', open);
    overlay.classList.toggle('open', open);
    d.body.classList.toggle('no-scroll', open);
  }
  $$('[data-open-drawer]').forEach(function (b) { b.addEventListener('click', function () { setDrawer(true); }); });
  $$('[data-close-drawer]').forEach(function (b) { b.addEventListener('click', function () { setDrawer(false); }); });

  // ----- hero slider -----
  var slides = $$('.slide');
  if (slides.length) {
    var idx = 0, timer, dotsBox = $('.dots'), dots = [];
    slides.forEach(function (_, k) {
      var b = d.createElement('button'); b.type = 'button'; b.setAttribute('aria-label', 'Slide ' + (k + 1));
      b.addEventListener('click', function () { show(k); start(); });
      dotsBox.appendChild(b); dots.push(b);
    });
    function show(n) {
      idx = (n + slides.length) % slides.length;
      slides.forEach(function (s, k) { s.classList.toggle('active', k === idx); });
      dots.forEach(function (b, k) { b.classList.toggle('on', k === idx); });
    }
    function stop() { clearInterval(timer); }
    function start() {
      stop();
      if (slides.length < 2 || matchMedia('(prefers-reduced-motion: reduce)').matches) return;
      timer = setInterval(function () { show(idx + 1); }, 5500);
    }
    var hero = $('.hero');
    $('.car-btn.prev').addEventListener('click', function () { show(idx - 1); start(); });
    $('.car-btn.next').addEventListener('click', function () { show(idx + 1); start(); });
    if (slides.length < 2) { $$('.car-btn').forEach(function (b) { b.hidden = true; }); dotsBox.hidden = true; }
    hero.addEventListener('mouseenter', stop); hero.addEventListener('mouseleave', start);
    var sx = null;
    hero.addEventListener('touchstart', function (e) { sx = e.touches[0].clientX; stop(); }, { passive: true });
    hero.addEventListener('touchend', function (e) {
      if (sx !== null) { var dx = e.changedTouches[0].clientX - sx; if (Math.abs(dx) > 40) show(idx + (dx < 0 ? 1 : -1)); }
      sx = null; start();
    });
    show(0); start();
  }

  // ----- reveal on scroll -----
  var rev = $$('.reveal');
  if ('IntersectionObserver' in window) {
    var io = new IntersectionObserver(function (es) {
      es.forEach(function (e) { if (e.isIntersecting) { e.target.classList.add('in'); io.unobserve(e.target); } });
    }, { threshold: 0.08 });
    rev.forEach(function (r) { io.observe(r); });
  } else { rev.forEach(function (r) { r.classList.add('in'); }); }

  // ----- image loading shimmer -----
  $$('.img-wrap img').forEach(function (img) {
    if (img.complete) return;
    var w = img.parentNode; w.classList.add('loading');
    function done() { w.classList.remove('loading'); }
    img.addEventListener('load', done); img.addEventListener('error', done);
  });

  // ----- product page: gallery, zoom, lightbox -----
  var main = $('#mainImage'), zoom = $('#zoom'), lb = $('#lightbox'), lbImg = $('#lbImg');
  function closeLb() { if (lb) lb.classList.remove('open'); }
  if (main) {
    $$('.thumbs-v img').forEach(function (t) {
      function pick() {
        main.src = t.src;
        $$('.thumbs-v img').forEach(function (x) { x.classList.remove('active'); });
        t.classList.add('active');
      }
      t.addEventListener('click', pick); t.addEventListener('mouseenter', pick);
    });
    zoom.addEventListener('mousemove', function (e) {
      var r = zoom.getBoundingClientRect();
      main.style.transformOrigin = ((e.clientX - r.left) / r.width * 100) + '% ' + ((e.clientY - r.top) / r.height * 100) + '%';
      main.classList.add('zoomed');
    });
    zoom.addEventListener('mouseleave', function () { main.classList.remove('zoomed'); });
    zoom.addEventListener('click', function () { lbImg.src = main.src; lb.classList.add('open'); });
    lb.addEventListener('click', closeLb);
  }
  d.addEventListener('keydown', function (e) { if (e.key === 'Escape') { setDrawer(false); closeLb(); } });

  // ----- share + back to top -----
  $$('[data-share]').forEach(function (b) {
    b.addEventListener('click', function () {
      if (navigator.share) { navigator.share({ title: d.title, url: location.href }).catch(function () {}); }
      else if (navigator.clipboard) { navigator.clipboard.writeText(location.href).then(function () { toast('Link copied'); }); }
    });
  });
  $$('[data-top]').forEach(function (b) {
    b.addEventListener('click', function () { window.scrollTo({ top: 0, behavior: 'smooth' }); });
  });

  // ----- category page: sort + filter -----
  var grid = $('#productGrid');
  if (grid) {
    var cards = $$('.card', grid), sort = $('#sort'), max = $('#maxPrice'), maxOut = $('#maxOut'),
        stock = $('#inStock'), count = $('#count'), none = $('#noMatch'), box = $('#filters');
    if (box && matchMedia('(min-width: 900px)').matches) box.open = true;
    var top = Math.max.apply(null, cards.map(function (c) { return +c.dataset.price; }).concat([1]));
    max.max = top; max.value = top; max.step = Math.max(1, Math.round(top / 100));
    function fmt(n) { return '\u20B9' + Math.round(n).toLocaleString('en-IN'); }
    function apply() {
      var lim = +max.value, shown = 0;
      maxOut.textContent = fmt(lim);
      cards.forEach(function (c) {
        var ok = +c.dataset.price <= lim && (!stock.checked || +c.dataset.stock > 0);
        c.hidden = !ok; if (ok) shown++;
      });
      var m = sort.value;
      cards.slice().sort(function (a, b) {
        if (m === 'low') return a.dataset.price - b.dataset.price;
        if (m === 'high') return b.dataset.price - a.dataset.price;
        return b.dataset.id - a.dataset.id;
      }).forEach(function (c) { grid.appendChild(c); });
      count.textContent = shown + (shown === 1 ? ' item' : ' items');
      none.hidden = shown !== 0;
    }
    [sort, max, stock].forEach(function (el) { el.addEventListener('input', apply); });
    apply();
  }
})();
