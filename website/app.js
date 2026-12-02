(() => {
  const THEMES = ['midnight', 'daylight', 'amoled'];
  const THEME_LABELS = { midnight: 'Midnight', daylight: 'Daylight', amoled: 'AMOLED' };
  const STORAGE_KEY = 'antigravity-web-theme';

  const root = document.documentElement;
  const themeBtn = document.getElementById('theme-toggle');
  const themeLabel = document.getElementById('theme-label');

  function applyTheme(theme) {
    const next = THEMES.includes(theme) ? theme : 'midnight';
    root.setAttribute('data-theme', next);
    if (themeLabel) themeLabel.textContent = THEME_LABELS[next];
    try {
      localStorage.setItem(STORAGE_KEY, next);
    } catch (_) {}
  }

  applyTheme(root.getAttribute('data-theme') || 'midnight');

  if (themeBtn) {
    themeBtn.addEventListener('click', () => {
      const current = root.getAttribute('data-theme') || 'midnight';
      const idx = THEMES.indexOf(current);
      const next = THEMES[(idx + 1) % THEMES.length];
      applyTheme(next);
    });
  }

  // Mobile navigation
  const mobileBtn = document.getElementById('mobile-menu-btn');
  const mobileNav = document.getElementById('mobile-nav');
  if (mobileBtn && mobileNav) {
    mobileBtn.addEventListener('click', () => {
      const expanded = mobileBtn.getAttribute('aria-expanded') === 'true';
      mobileBtn.setAttribute('aria-expanded', String(!expanded));
      mobileNav.hidden = expanded;
    });
    mobileNav.querySelectorAll('a').forEach((link) => {
      link.addEventListener('click', () => {
        mobileBtn.setAttribute('aria-expanded', 'false');
        mobileNav.hidden = true;
      });
    });
  }

  // Gallery filtering + lightbox
  const filterBtns = Array.from(document.querySelectorAll('.filter-bar .filter-btn'));
  const shotCards = Array.from(document.querySelectorAll('.shot-card'));
  const lightbox = document.getElementById('lightbox');
  const lightboxImg = document.getElementById('lightbox-img');
  const lightboxCaption = document.getElementById('lightbox-caption');
  const lightboxClose = document.getElementById('lightbox-close');
  const lightboxPrev = document.getElementById('lightbox-prev');
  const lightboxNext = document.getElementById('lightbox-next');

  let activeIndex = -1;

  function visibleShots() {
    return shotCards.filter((card) => !card.hidden);
  }

  function openLightbox(index) {
    const shots = visibleShots();
    if (!shots.length || !lightbox || !lightboxImg || !lightboxCaption) return;
    activeIndex = (index + shots.length) % shots.length;
    const card = shots[activeIndex];
    const img = card.querySelector('img');
    const title = card.querySelector('figcaption strong')?.textContent || '';
    const sub = card.querySelector('figcaption span')?.textContent || '';
    lightboxImg.src = img ? img.src : '';
    lightboxImg.alt = img ? img.alt : '';
    lightboxCaption.textContent = sub ? `${title} — ${sub}` : title;
    lightbox.hidden = false;
    document.body.style.overflow = 'hidden';
  }

  function closeLightbox() {
    if (!lightbox) return;
    lightbox.hidden = true;
    document.body.style.overflow = '';
    activeIndex = -1;
  }

  filterBtns.forEach((btn) => {
    btn.addEventListener('click', () => {
      const filter = btn.getAttribute('data-filter') || 'all';
      filterBtns.forEach((b) => b.classList.toggle('active', b === btn));
      shotCards.forEach((card) => {
        const match = filter === 'all' || card.getAttribute('data-category') === filter;
        card.hidden = !match;
      });
    });
  });

  shotCards.forEach((card) => {
    const activate = () => {
      const idx = visibleShots().indexOf(card);
      if (idx >= 0) openLightbox(idx);
    };
    card.addEventListener('click', activate);
    card.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        activate();
      }
    });
  });

  if (lightboxClose) lightboxClose.addEventListener('click', closeLightbox);
  if (lightboxPrev) lightboxPrev.addEventListener('click', () => openLightbox(activeIndex - 1));
  if (lightboxNext) lightboxNext.addEventListener('click', () => openLightbox(activeIndex + 1));
  if (lightbox) {
    lightbox.addEventListener('click', (e) => {
      if (e.target === lightbox) closeLightbox();
    });
  }
  document.addEventListener('keydown', (e) => {
    if (!lightbox || lightbox.hidden) return;
    if (e.key === 'Escape') closeLightbox();
    if (e.key === 'ArrowLeft') openLightbox(activeIndex - 1);
    if (e.key === 'ArrowRight') openLightbox(activeIndex + 1);
  });

  // Dynamic version & changelog loader from ./version.json
  const headerVersion = document.getElementById('header-version');
  const heroVersion = document.getElementById('hero-version-text');
  const tabStable = document.getElementById('tab-stable');
  const tabBeta = document.getElementById('tab-beta');
  const changelogVersion = document.getElementById('changelog-version');
  const changelogCode = document.getElementById('changelog-code');
  const changelogList = document.getElementById('changelog-list');

  let versionData = null;

  function renderChangelog(channel) {
    if (!versionData || !changelogVersion || !changelogCode || !changelogList) return;
    const entry = channel === 'beta' && versionData.beta ? versionData.beta : versionData;
    const name = entry.version_name || 'Unknown';
    const code = entry.version_code ? `Version code: ${entry.version_code}` : '';
    const items = Array.isArray(entry.changelog) ? entry.changelog : [];

    changelogVersion.textContent = `v${name}`;
    changelogCode.textContent = code;
    changelogList.textContent = '';

    items.forEach((line) => {
      const li = document.createElement('li');
      li.textContent = String(line);
      changelogList.appendChild(li);
    });

    if (tabStable) tabStable.classList.toggle('active', channel !== 'beta');
    if (tabBeta) tabBeta.classList.toggle('active', channel === 'beta');
  }

  if (tabStable) tabStable.addEventListener('click', () => renderChangelog('stable'));
  if (tabBeta) tabBeta.addEventListener('click', () => renderChangelog('beta'));

  fetch('./version.json', { cache: 'no-cache' })
    .then((res) => (res.ok ? res.json() : null))
    .then((data) => {
      if (!data) return;
      versionData = data;
      if (headerVersion && data.version_name) {
        headerVersion.textContent = `v${data.version_name}`;
      }
      if (heroVersion && data.version_name) {
        const betaText = data.beta?.version_name ? ` · Beta v${data.beta.version_name}` : '';
        heroVersion.textContent = `Stable v${data.version_name}${betaText} · Android 7.0+`;
      }
      if (tabStable && data.version_name) {
        tabStable.textContent = `Stable (v${data.version_name})`;
      }
      if (tabBeta) {
        if (data.beta?.version_name) {
          tabBeta.textContent = `Beta (v${data.beta.version_name})`;
        } else {
          tabBeta.hidden = true;
        }
      }
      renderChangelog('stable');
    })
    .catch(() => {
      if (changelogList) {
        changelogList.textContent = '';
        const li = document.createElement('li');
        li.textContent = 'Check Releases on GitHub for full release notes.';
        changelogList.appendChild(li);
      }
    });
})();
