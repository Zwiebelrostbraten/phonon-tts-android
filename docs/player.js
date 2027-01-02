(() => {
  const tracks = [...document.querySelectorAll(".track")];
  const [playBtn, seek, range, clock] = ["play", "seek", "range", "clock"].map((id) => document.getElementById(id));
  const items = tracks.map((el) => ({ audio: el.querySelector("audio"), btn: el.querySelector("button.voice") })).filter((x) => x.audio && x.btn);
  if (!items.length || !playBtn || !seek || !range || !clock) return;
  const language = document.getElementById('language');
  const groups = [...document.querySelectorAll('.voices')];
  const quotes = [...document.querySelectorAll('.transcript blockquote')];
  const model = document.getElementById('model');
  const chooseLanguage = () => {
    const options = groups.filter(group => group.dataset.lang === language.value)
      .map(group => new Option(group.dataset.model, group.dataset.model));
    model.replaceChildren(...options);
    model.disabled = options.length === 1;
    switchGroup();
  };
  const switchGroup = (keepVoice = false) => {
    const slot = keepVoice ? current % 4 : 0;
    items[current].audio.pause();
    items[current].audio.currentTime = 0;
    setPlaying(false);
    groups.forEach(group => { group.hidden = group.dataset.lang !== language.value || group.dataset.model !== model.value; });
    quotes.forEach(quote => { quote.hidden = quote.lang !== language.value; });
    select(tracks.findIndex(track => !track.closest('.voices').hidden) + slot);
  };
  let current = 0, rafId = 0, failed = false;

  const fmt = (sec) => {
    if (!Number.isFinite(sec) || sec < 0) return "0:00";
    const s = Math.floor(sec);
    return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`;
  };

  const render = (syncRange = true) => {
    const { currentTime: t, duration: d } = items[current].audio;
    const pct = Number.isFinite(d) && d > 0 ? Math.min(100, Math.max(0, (t / d) * 100)) : 0;
    if (syncRange) range.value = String(Math.round(pct * 10));
    seek.style.setProperty("--position", `${pct.toFixed(2)}%`);
    clock.textContent = `${fmt(t)} / ${fmt(d)}`;
    range.setAttribute("aria-valuetext", `${fmt(t)} / ${fmt(d)}`);
  };

  const setPlaying = (playing) => {
    playBtn.dataset.playing = String(playing);
    playBtn.setAttribute("aria-label", playBtn.dataset[playing ? "pause" : "play"] || (playing ? "Pause" : "Play"));
    cancelAnimationFrame(rafId);
    if (!playing) return;
    const tick = () => { render(); if (!items[current].audio.paused) rafId = requestAnimationFrame(tick); };
    rafId = requestAnimationFrame(tick);
  };

  const select = (index) => {
    current = index;
    document.body.dataset.voice = tracks[index].dataset.id;
    const path = new URL(`wave-${tracks[index].dataset.id}.svg`, items[index].audio.src);
    seek.style.setProperty('--wave', `url("${path.href}")`);
    items[index].audio.preload = "metadata";
    items.forEach(({ btn }, i) => btn.setAttribute("aria-pressed", String(i === index)));
    render();
  };

  const fallback = () => {
    if (failed) return;
    failed = true;
    language.hidden = model.hidden = true;
    [...groups, ...quotes].forEach(el => { el.hidden = false; });
    cancelAnimationFrame(rafId);
    playBtn.hidden = seek.hidden = true;
    delete playBtn.dataset.playing;
    delete document.body.dataset.voice;
    items.forEach(({ audio, btn }) => { audio.pause(); audio.controls = true; btn.hidden = true; });
  };

  playBtn.addEventListener("click", () => {
    const { audio } = items[current];
    audio.paused ? audio.play().catch(e => { if (e.name !== "AbortError") fallback(); }) : audio.pause();
  });

  range.addEventListener("input", () => {
    const { audio } = items[current];
    if (!Number.isFinite(audio.duration) || audio.duration <= 0) return;
    audio.currentTime = (Number(range.value) / 1000) * audio.duration;
    render(false);
  });

  items.forEach(({ audio, btn }, i) => {
    audio.removeAttribute("controls");
    btn.hidden = false;
    btn.addEventListener("click", () => {
      if (i !== current) {
        items[current].audio.pause();
        items[current].audio.currentTime = 0;
        select(i);
      }
      audio.currentTime = 0;
      audio.play().catch(e => { if (e.name !== "AbortError") fallback(); });
    });
    for (const ev of ["play", "pause", "ended", "timeupdate", "loadedmetadata", "durationchange"]) {
      audio.addEventListener(ev, () => {
        if (failed || i !== current) return;
        if (ev === "play" || ev === "pause" || ev === "ended") setPlaying(ev === "play");
        render();
      });
    }
    audio.addEventListener("error", fallback, true);

  });

  if (items.some(({audio}) => audio.error)) fallback();
  if (!failed) {
    playBtn.hidden = seek.hidden = false;
    setPlaying(false);
    language.hidden = model.hidden = false;
    language.addEventListener('change', chooseLanguage);
    model.addEventListener('change', () => switchGroup(true));
    chooseLanguage();
  }
})();
