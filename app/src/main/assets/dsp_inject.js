(function () {
  if (window.__LIVIA_RAK_DLMS__) {
    if (typeof window.__LIVIA_ENSURE_MOUNT__ === 'function') {
      window.__LIVIA_ENSURE_MOUNT__();
    }
    return;
  }
  window.__LIVIA_RAK_DLMS__ = true;

  let ctx = null;
  let hpf = null;
  let subShelf = null;
  let limiter = null;
  let fxSendGain = null;
  let delayNode = null;
  let delayFeedback = null;
  let reverbConvolver = null;
  let reverbGain = null;
  let fxReturnGain = null;
  let masterGain = null;
  let masterAnalyser = null;
  let peqBands = [];
  let geqFilters = [];
  let audioReady = false;

  const geqFreqs = [
    20, 25, 31.5, 40, 50, 63, 80, 100,
    125, 160, 200, 250, 315, 400, 500, 630,
    800, 1000, 1250, 1600, 2000, 2500, 3150, 4000,
    5000, 6300, 8000, 10000, 12500, 16000, 18000, 20000
  ];

  const peqConfigs = [
    { name: 'P1', type: 'lowshelf',  freq: 120,   gain: 1.5,  q: 0.75 },
    { name: 'P2', type: 'peaking',   freq: 320,   gain: -1.5, q: 1.35 },
    { name: 'P3', type: 'peaking',   freq: 1800,  gain: 1.5,  q: 1.25 },
    { name: 'P4', type: 'highshelf', freq: 10000, gain: 2.0,  q: 0.7 },
  ];

  function buildImpulse(sampleRate, seconds = 1.6, decay = 2.5) {
    const length = Math.max(1, Math.floor(sampleRate * seconds));
    const impulse = ctx.createBuffer(2, length, sampleRate);
    for (let ch = 0; ch < 2; ch++) {
      const data = impulse.getChannelData(ch);
      for (let i = 0; i < length; i++) {
        const env = Math.pow(1 - i / length, decay);
        data[i] = (Math.random() * 2 - 1) * env;
      }
    }
    return impulse;
  }

  function initAudioEngine() {
    if (audioReady) return true;
    try {
      const AudioCtx = window.AudioContext || window.webkitAudioContext;
      if (!AudioCtx) return false;
      ctx = new AudioCtx();

      hpf = ctx.createBiquadFilter();
      hpf.type = 'highpass';
      hpf.frequency.value = 32;
      hpf.Q.value = 0.707;

      subShelf = ctx.createBiquadFilter();
      subShelf.type = 'lowshelf';
      subShelf.frequency.value = 65;
      subShelf.gain.value = 1.5;

      peqBands = peqConfigs.map((cfg) => {
        const node = ctx.createBiquadFilter();
        node.type = cfg.type;
        node.frequency.value = cfg.freq;
        node.Q.value = cfg.q;
        node.gain.value = cfg.gain;
        return { ...cfg, node };
      });

      geqFilters = geqFreqs.map((freq) => {
        const filter = ctx.createBiquadFilter();
        filter.type = 'peaking';
        filter.frequency.value = freq;
        filter.Q.value = 3.0;
        filter.gain.value = 0;
        return { freq, filter };
      });

      limiter = ctx.createDynamicsCompressor();
      limiter.threshold.value = -1;
      limiter.knee.value = 6;
      limiter.ratio.value = 12;
      limiter.attack.value = 0.005;
      limiter.release.value = 0.22;

      fxSendGain = ctx.createGain();
      fxSendGain.gain.value = 0.0;

      delayNode = ctx.createDelay(2.0);
      delayNode.delayTime.value = 0.28;

      delayFeedback = ctx.createGain();
      delayFeedback.gain.value = 0.35;

      reverbConvolver = ctx.createConvolver();
      reverbConvolver.buffer = buildImpulse(ctx.sampleRate, 1.6, 2.4);

      reverbGain = ctx.createGain();
      reverbGain.gain.value = 0.25;

      fxReturnGain = ctx.createGain();
      fxReturnGain.gain.value = 0.0;

      masterGain = ctx.createGain();
      masterGain.gain.value = 1.0;

      masterAnalyser = ctx.createAnalyser();
      masterAnalyser.fftSize = 2048;
      masterAnalyser.smoothingTimeConstant = 0.8;

      audioReady = true;
      return true;
    } catch (e) {
      return false;
    }
  }

  function resumeCtx() {
    if (!initAudioEngine()) return;
    if (ctx && ctx.state === 'suspended') {
      ctx.resume().catch(() => {});
    }
  }

  let isBypass = false;
  let fxEnabled = true;
  let audioSource = null;

  function disconnectAll() {
    [
      audioSource, hpf, subShelf,
      ...peqBands.map((b) => b.node),
      ...geqFilters.map((g) => g.filter),
      limiter, fxSendGain, delayNode, delayFeedback,
      reverbConvolver, reverbGain, fxReturnGain,
      masterGain, masterAnalyser
    ].forEach((n) => {
      if (n) {
        try { n.disconnect(); } catch (_) {}
      }
    });
  }

  function rebuildChain() {
    if (!audioReady || !audioSource) return;
    try {
      disconnectAll();

      if (isBypass) {
        audioSource.connect(masterGain);
        masterGain.connect(masterAnalyser);
        masterAnalyser.connect(ctx.destination);
        return;
      }

      audioSource.connect(hpf);
      hpf.connect(subShelf);

      let prev = subShelf;
      for (const b of peqBands) {
        prev.connect(b.node);
        prev = b.node;
      }

      for (const g of geqFilters) {
        prev.connect(g.filter);
        prev = g.filter;
      }

      prev.connect(limiter);
      limiter.connect(masterGain);

      if (fxEnabled) {
        limiter.connect(fxSendGain);
        fxSendGain.connect(delayNode);
        delayNode.connect(delayFeedback);
        delayFeedback.connect(delayNode);
        delayNode.connect(fxReturnGain);

        fxSendGain.connect(reverbConvolver);
        reverbConvolver.connect(reverbGain);
        reverbGain.connect(fxReturnGain);

        fxReturnGain.connect(masterGain);
      }

      masterGain.connect(masterAnalyser);
      masterAnalyser.connect(ctx.destination);
    } catch (_) {}
  }

  function hookYouTubeVideo(video) {
    if (!video || video.dataset.liviaHooked) return;
    if (!initAudioEngine()) return;
    try {
      audioSource = ctx.createMediaElementSource(video);
      video.dataset.liviaHooked = 'true';
      rebuildChain();
      video.addEventListener('play', () => resumeCtx());
    } catch (_) {}
  }

  const style = document.createElement('style');
  style.id = 'livia-rak-dlms-style';
  style.textContent = `
    #livia-rak-dlms {
      position: fixed;
      left: 0;
      right: 0;
      bottom: 0;
      z-index: 2147483647;
      background: linear-gradient(180deg, #1b2028 0%, #101318 100%);
      border-top: 2px solid #394352;
      color: #eef2f7;
      font-family: sans-serif;
      padding: 6px 6px 9px;
      box-shadow: 0 -8px 22px rgba(0,0,0,0.85);
      user-select: none;
    }
    .livia-top-bar {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 4px;
      padding-bottom: 5px;
      margin-bottom: 5px;
      border-bottom: 1px solid #28303b;
      flex-wrap: wrap;
    }
    .livia-brand {
      display: flex;
      align-items: center;
      gap: 5px;
      font-size: 11px;
      font-weight: 800;
      color: #f5b041;
      letter-spacing: 0.5px;
    }
    .livia-led {
      width: 8px;
      height: 8px;
      border-radius: 50%;
      background: #4cd964;
      box-shadow: 0 0 8px #4cd964;
    }
    .livia-led.bypassed {
      background: #e74c3c;
      box-shadow: 0 0 8px #e74c3c;
    }
    .livia-tabs {
      display: flex;
      gap: 3px;
      flex-wrap: wrap;
    }
    .livia-tab {
      background: #1c222b;
      color: #b7c3d1;
      border: 1px solid #303947;
      border-radius: 4px;
      padding: 3px 6px;
      font-size: 9px;
      font-weight: 700;
    }
    .livia-tab.active {
      background: #f5b041;
      color: #111419;
      border-color: #f5b041;
    }
    .livia-gr-mini {
      display: flex;
      align-items: center;
      gap: 4px;
      background: #0c0f14;
      border: 1px solid #27303d;
      border-radius: 4px;
      padding: 2px 5px;
      font-size: 9px;
      color: #ffd166;
      font-weight: 700;
    }
    .livia-gr-bar {
      width: 36px;
      height: 6px;
      background: #1a2029;
      border-radius: 2px;
      overflow: hidden;
      position: relative;
    }
    .livia-gr-fill {
      position: absolute;
      right: 0;
      top: 0;
      bottom: 0;
      width: 0%;
      background: linear-gradient(90deg, #f39c12, #ff4757);
    }
    .livia-btn {
      background: #232a35;
      color: #fff;
      border: 1px solid #3f4a5a;
      border-radius: 4px;
      padding: 3px 6px;
      font-size: 9px;
      font-weight: 700;
    }
    .livia-btn.active {
      background: #c0392b;
      border-color: #e74c3c;
    }
    .livia-main-grid {
      display: flex;
      align-items: stretch;
      gap: 6px;
    }
    .livia-work-area {
      flex: 1;
      min-width: 0;
    }
    .livia-scroll-row {
      display: flex;
      align-items: center;
      gap: 4px;
      overflow-x: auto;
      padding-bottom: 2px;
      touch-action: pan-x;
    }
    .livia-strip {
      flex: 0 0 auto;
      display: flex;
      flex-direction: column;
      align-items: center;
      width: 46px;
      background: #151920;
      border: 1px solid #252c37;
      border-radius: 6px;
      padding: 4px 2px;
    }
    .livia-strip.master-strip {
      width: 58px;
      background: #191e27;
      border-color: #465366;
    }
    .livia-lbl {
      font-size: 8px;
      font-weight: 800;
      color: #9aa7b8;
      margin-bottom: 1px;
      white-space: nowrap;
    }
    .livia-val {
      font-size: 8px;
      font-weight: 700;
      color: #4cd964;
      margin-bottom: 4px;
      min-height: 11px;
      white-space: nowrap;
    }
    .livia-fader-box {
      display: flex;
      align-items: center;
      gap: 3px;
    }
    .livia-vu {
      position: relative;
      width: 5px;
      height: 108px;
      background: #090b0e;
      border: 1px solid #232a35;
      border-radius: 2px;
      overflow: hidden;
    }
    .livia-vu-fill {
      position: absolute;
      left: 0;
      right: 0;
      bottom: 0;
      height: 0%;
      background: linear-gradient(to top, #2ecc71 0%, #2ecc71 65%, #f1c40f 82%, #e74c3c 100%);
      transition: height 50ms linear;
    }
    .livia-track {
      position: relative;
      width: 26px;
      height: 108px;
      background: #0b0d11;
      border: 1px solid #2b3340;
      border-radius: 5px;
      touch-action: none;
    }
    .livia-master-track {
      width: 32px;
    }
    .livia-slot {
      position: absolute;
      left: 50%;
      top: 10px;
      bottom: 10px;
      width: 3px;
      transform: translateX(-50%);
      background: #232934;
    }
    .livia-zero {
      position: absolute;
      left: 3px;
      right: 3px;
      top: 50%;
      height: 1px;
      transform: translateY(-50%);
      background: rgba(245, 176, 65, 0.55);
      pointer-events: none;
    }
    .livia-cap {
      position: absolute;
      left: 2px;
      right: 2px;
      height: 20px;
      background: linear-gradient(180deg, #5c687a 0%, #2d3440 48%, #171c23 52%, #3d4654 100%);
      border: 1px solid #8896ab;
      border-radius: 3px;
      pointer-events: none;
    }
    .livia-cap::after {
      content: "";
      position: absolute;
      left: 3px;
      right: 3px;
      top: 50%;
      height: 2px;
      transform: translateY(-50%);
      background: #f5b041;
    }
    .livia-peq-card {
      flex: 0 0 auto;
      display: flex;
      flex-direction: column;
      gap: 5px;
      min-width: 112px;
      background: #151920;
      border: 1px solid #27303d;
      border-radius: 6px;
      padding: 6px;
    }
    .livia-peq-title {
      font-size: 10px;
      font-weight: 800;
      color: #f5b041;
      display: flex;
      justify-content: space-between;
    }
    .livia-mini-row {
      display: flex;
      flex-direction: column;
      gap: 2px;
      font-size: 9px;
      color: #b7c3d1;
    }
    .livia-range {
      width: 100%;
      accent-color: #f5b041;
    }
    .livia-fx-panel {
      display: flex;
      gap: 6px;
      overflow-x: auto;
      padding-bottom: 2px;
    }
    .livia-fx-card {
      flex: 0 0 auto;
      min-width: 136px;
      background: #151920;
      border: 1px solid #27303d;
      border-radius: 6px;
      padding: 6px;
      display: flex;
      flex-direction: column;
      gap: 5px;
    }
  `;

  function formatFreq(hz) {
    return hz >= 1000 ? `${(hz / 1000).toFixed(hz % 1000 === 0 ? 0 : 1)}k` : `${Math.round(hz)}`;
  }

  function createVerticalFader({ label, min, max, initial, unit, snapZero = false, isMaster = false, onChange }) {
    const strip = document.createElement('div');
    strip.className = `livia-strip ${isMaster ? 'master-strip' : ''}`.trim();

    const lbl = document.createElement('div');
    lbl.className = 'livia-lbl';
    lbl.style.color = isMaster ? '#f5b041' : '#9aa7b8';
    lbl.textContent = label;

    const valEl = document.createElement('div');
    valEl.className = 'livia-val';

    const box = document.createElement('div');
    box.className = 'livia-fader-box';

    const vu = document.createElement('div');
    vu.className = 'livia-vu';
    const vuFill = document.createElement('div');
    vuFill.className = 'livia-vu-fill';
    vu.appendChild(vuFill);

    const track = document.createElement('div');
    track.className = `livia-track ${isMaster ? 'livia-master-track' : ''}`.trim();

    const slot = document.createElement('div');
    slot.className = 'livia-slot';

    const zero = document.createElement('div');
    zero.className = 'livia-zero';
    if (min >= 0 || max <= 0) zero.style.display = 'none';

    const cap = document.createElement('div');
    cap.className = 'livia-cap';

    track.appendChild(slot);
    track.appendChild(zero);
    track.appendChild(cap);

    box.appendChild(vu);
    box.appendChild(track);
    strip.appendChild(lbl);
    strip.appendChild(valEl);
    strip.appendChild(box);

    let currentVal = initial;
    const capH = 20;

    function snap(v) {
      if (!snapZero || min >= 0 || max <= 0) return v;
      const th = (max - min) * 0.035;
      return Math.abs(v) <= th ? 0 : v;
    }

    function setVal(v, fire = true) {
      currentVal = snap(Math.max(min, Math.min(max, v)));
      const ratio = (currentVal - min) / (max - min);
      const usable = Math.max(1, (track.clientHeight || 108) - capH);
      cap.style.top = `${(1 - ratio) * usable}px`;

      valEl.textContent =
        unit === 'Hz'
          ? `${Math.round(currentVal)}Hz`
          : `${currentVal > 0 && unit === 'dB' ? '+' : ''}${currentVal.toFixed(1)}${unit}`;

      if (fire && typeof onChange === 'function') onChange(currentVal);
    }

    let dragging = false;
    let startY = 0;
    let startV = initial;

    track.addEventListener('pointerdown', (e) => {
      e.preventDefault();
      dragging = true;
      startY = e.clientY;
      startV = currentVal;
      track.setPointerCapture(e.pointerId);
      resumeCtx();

      const capRect = cap.getBoundingClientRect();
      if (e.clientY < capRect.top || e.clientY > capRect.bottom) {
        const rect = track.getBoundingClientRect();
        const usable = Math.max(1, rect.height - capH);
        const relY = Math.max(0, Math.min(usable, e.clientY - rect.top - capH / 2));
        startV = min + (1 - relY / usable) * (max - min);
        startY = e.clientY;
        setVal(startV, true);
      }
    });

    track.addEventListener('pointermove', (e) => {
      if (!dragging) return;
      const rect = track.getBoundingClientRect();
      const usable = Math.max(1, rect.height - capH);
      const deltaV = ((startY - e.clientY) / usable) * (max - min);
      setVal(startV + deltaV, true);
    });

    const endDrag = (e) => {
      if (!dragging) return;
      dragging = false;
      if (track.hasPointerCapture(e.pointerId)) track.releasePointerCapture(e.pointerId);
    };

    track.addEventListener('pointerup', endDrag);
    track.addEventListener('pointercancel', endDrag);
    track.addEventListener('dblclick', () => setVal(initial, true));

    requestAnimationFrame(() => setVal(initial, true));

    return { strip, vuFill, setVal, refreshCap: () => setVal(currentVal, false) };
  }

  const panel = document.createElement('div');
  panel.id = 'livia-rak-dlms';

  const topBar = document.createElement('div');
  topBar.className = 'livia-top-bar';

  const brand = document.createElement('div');
  brand.className = 'livia-brand';
  const led = document.createElement('span');
  led.className = 'livia-led';
  const title = document.createElement('span');
  title.textContent = 'LIVIA RAK DLMS';
  brand.appendChild(led);
  brand.appendChild(title);

  const tabs = document.createElement('div');
  tabs.className = 'livia-tabs';
  const tabNames = [
    { id: 'geq32', label: '32-EQ' },
    { id: 'peq',   label: 'PEQ' },
    { id: 'fx',    label: 'EFFECT' },
    { id: 'dlms',  label: 'SUB/LIM' },
  ];
  const tabButtons = {};

  const grMini = document.createElement('div');
  grMini.className = 'livia-gr-mini';
  const grLbl = document.createElement('span');
  grLbl.textContent = 'LIM GR';
  const grBar = document.createElement('div');
  grBar.className = 'livia-gr-bar';
  const grFill = document.createElement('div');
  grFill.className = 'livia-gr-fill';
  grBar.appendChild(grFill);
  const grTxt = document.createElement('span');
  grTxt.textContent = '0.0dB';
  grMini.appendChild(grLbl);
  grMini.appendChild(grBar);
  grMini.appendChild(grTxt);

  const ctrlGroup = document.createElement('div');
  ctrlGroup.style.display = 'flex';
  ctrlGroup.style.gap = '3px';
  ctrlGroup.style.flexWrap = 'wrap';

  const warmVocalBtn = document.createElement('button');
  warmVocalBtn.className = 'livia-btn';
  warmVocalBtn.textContent = 'WARM VOCAL';

  const flatBtn = document.createElement('button');
  flatBtn.className = 'livia-btn';
  flatBtn.textContent = 'FLAT';

  const bypassBtn = document.createElement('button');
  bypassBtn.className = 'livia-btn';
  bypassBtn.textContent = 'BYPASS';
  bypassBtn.addEventListener('click', () => {
    resumeCtx();
    isBypass = !isBypass;
    bypassBtn.classList.toggle('active', isBypass);
    led.classList.toggle('bypassed', isBypass);
    rebuildChain();
  });

  const hideBtn = document.createElement('button');
  hideBtn.className = 'livia-btn';
  hideBtn.textContent = 'HIDE';

  ctrlGroup.appendChild(warmVocalBtn);
  ctrlGroup.appendChild(flatBtn);
  ctrlGroup.appendChild(bypassBtn);
  ctrlGroup.appendChild(hideBtn);

  topBar.appendChild(brand);
  topBar.appendChild(tabs);
  topBar.appendChild(grMini);
  topBar.appendChild(ctrlGroup);

  const mainGrid = document.createElement('div');
  mainGrid.className = 'livia-main-grid';

  const workArea = document.createElement('div');
  workArea.className = 'livia-work-area';

  const geqView = document.createElement('div');
  geqView.className = 'livia-scroll-row';
  const geqVuList = [];

  geqFreqs.forEach((freq, idx) => {
    const f = createVerticalFader({
      label: formatFreq(freq),
      min: -12,
      max: 12,
      initial: 0,
      unit: 'dB',
      snapZero: true,
      onChange: (v) => {
        if (audioReady && geqFilters[idx] && ctx) {
          geqFilters[idx].filter.gain.setTargetAtTime(v, ctx.currentTime, 0.025);
        }
      },
    });
    geqView.appendChild(f.strip);
    geqVuList.push({ freq, vuFill: f.vuFill, setVal: f.setVal, refreshCap: f.refreshCap });
  });

  const peqView = document.createElement('div');
  peqView.className = 'livia-scroll-row';

  peqConfigs.forEach((cfg, idx) => {
    const card = document.createElement('div');
    card.className = 'livia-peq-card';

    const initGainTxt = `${cfg.gain > 0 ? '+' : ''}${cfg.gain.toFixed(1)}dB`;
    const head = document.createElement('div');
    head.className = 'livia-peq-title';
    head.innerHTML = `<span>${cfg.name} (${cfg.type.toUpperCase()})</span><span style="color:#4cd964;">${initGainTxt}</span>`;
    const gainReadout = head.children[1];

    const gRow = document.createElement('div');
    gRow.className = 'livia-mini-row';
    const gLbl = document.createElement('span');
    gLbl.textContent = `GAIN: ${initGainTxt}`;
    const gInput = document.createElement('input');
    gInput.type = 'range';
    gInput.className = 'livia-range';
    gInput.min = '-12';
    gInput.max = '12';
    gInput.step = '0.5';
    gInput.value = String(cfg.gain);
    gInput.addEventListener('input', () => {
      const val = parseFloat(gInput.value);
      if (audioReady && peqBands[idx] && ctx) {
        peqBands[idx].node.gain.setTargetAtTime(val, ctx.currentTime, 0.025);
      }
      const txt = `${val > 0 ? '+' : ''}${val.toFixed(1)}dB`;
      gLbl.textContent = `GAIN: ${txt}`;
      gainReadout.textContent = txt;
    });
    gRow.appendChild(gLbl);
    gRow.appendChild(gInput);

    const fRow = document.createElement('div');
    fRow.className = 'livia-mini-row';
    const fLbl = document.createElement('span');
    fLbl.textContent = `FREQ: ${cfg.freq}Hz`;
    const fInput = document.createElement('input');
    fInput.type = 'range';
    fInput.className = 'livia-range';
    fInput.min = '30';
    fInput.max = '16000';
    fInput.step = '10';
    fInput.value = String(cfg.freq);
    fInput.addEventListener('input', () => {
      const val = parseFloat(fInput.value);
      if (audioReady && peqBands[idx] && ctx) {
        peqBands[idx].node.frequency.setTargetAtTime(val, ctx.currentTime, 0.025);
      }
      fLbl.textContent = `FREQ: ${Math.round(val)}Hz`;
    });
    fRow.appendChild(fLbl);
    fRow.appendChild(fInput);

    const qRow = document.createElement('div');
    qRow.className = 'livia-mini-row';
    const qLbl = document.createElement('span');
    qLbl.textContent = `Q: ${cfg.q.toFixed(1)}`;
    const qInput = document.createElement('input');
    qInput.type = 'range';
    qInput.className = 'livia-range';
    qInput.min = '0.4';
    qInput.max = '8.0';
    qInput.step = '0.1';
    qInput.value = String(cfg.q);
    qInput.addEventListener('input', () => {
      const val = parseFloat(qInput.value);
      if (audioReady && peqBands[idx] && ctx) {
        peqBands[idx].node.Q.setTargetAtTime(val, ctx.currentTime, 0.025);
      }
      qLbl.textContent = `Q: ${val.toFixed(1)}`;
    });
    qRow.appendChild(qLbl);
    qRow.appendChild(qInput);

    card.appendChild(head);
    card.appendChild(gRow);
    card.appendChild(fRow);
    card.appendChild(qRow);
    peqView.appendChild(card);
  });

  const fxView = document.createElement('div');
  fxView.className = 'livia-fx-panel';

  const fxCard = document.createElement('div');
  fxCard.className = 'livia-fx-card';

  const fxTop = document.createElement('div');
  fxTop.style.display = 'flex';
  fxTop.style.justifyContent = 'space-between';
  fxTop.style.alignItems = 'center';

  const fxTitle = document.createElement('span');
  fxTitle.style.fontSize = '10px';
  fxTitle.style.fontWeight = '800';
  fxTitle.style.color = '#f5b041';
  fxTitle.textContent = 'FX RACK';

  const fxOnBtn = document.createElement('button');
  fxOnBtn.className = 'livia-btn';
  fxOnBtn.textContent = 'FX ON';
  fxOnBtn.addEventListener('click', () => {
    resumeCtx();
    fxEnabled = !fxEnabled;
    fxOnBtn.textContent = fxEnabled ? 'FX ON' : 'FX OFF';
    fxOnBtn.classList.toggle('active', !fxEnabled);
    rebuildChain();
  });

  fxTop.appendChild(fxTitle);
  fxTop.appendChild(fxOnBtn);

  function makeSlider(labelText, min, max, step, init, fmt, onVal) {
    const wrap = document.createElement('div');
    wrap.className = 'livia-mini-row';
    const l = document.createElement('span');
    l.textContent = `${labelText}: ${fmt(init)}`;
    const inp = document.createElement('input');
    inp.type = 'range';
    inp.className = 'livia-range';
    inp.min = String(min);
    inp.max = String(max);
    inp.step = String(step);
    inp.value = String(init);
    inp.addEventListener('input', () => {
      const v = parseFloat(inp.value);
      l.textContent = `${labelText}: ${fmt(v)}`;
      onVal(v);
    });
    wrap.appendChild(l);
    wrap.appendChild(inp);
    return wrap;
  }

  fxCard.appendChild(fxTop);
  fxCard.appendChild(
    makeSlider('FX MIX', 0, 100, 1, 0, (v) => `${Math.round(v)}%`, (v) => {
      if (!audioReady || !ctx) return;
      const wet = v / 100;
      fxSendGain.gain.setTargetAtTime(wet, ctx.currentTime, 0.025);
      fxReturnGain.gain.setTargetAtTime(wet * 0.85, ctx.currentTime, 0.025);
    })
  );
  fxCard.appendChild(
    makeSlider('DELAY', 50, 900, 10, 280, (v) => `${Math.round(v)}ms`, (v) => {
      if (!audioReady || !ctx) return;
      delayNode.delayTime.setTargetAtTime(v / 1000, ctx.currentTime, 0.025);
    })
  );
  fxCard.appendChild(
    makeSlider('FEEDBACK', 0, 80, 1, 35, (v) => `${Math.round(v)}%`, (v) => {
      if (!audioReady || !ctx) return;
      delayFeedback.gain.setTargetAtTime(v / 100, ctx.currentTime, 0.025);
    })
  );
  fxCard.appendChild(
    makeSlider('REVERB', 0, 100, 1, 25, (v) => `${Math.round(v)}%`, (v) => {
      if (!audioReady || !ctx) return;
      reverbGain.gain.setTargetAtTime(v / 100, ctx.currentTime, 0.025);
    })
  );
  fxView.appendChild(fxCard);

  const dlmsView = document.createElement('div');
  dlmsView.className = 'livia-scroll-row';

  const hpfFader = createVerticalFader({
    label: 'HPF',
    min: 20,
    max: 250,
    initial: 32,
    unit: 'Hz',
    onChange: (v) => {
      if (audioReady && hpf && ctx) hpf.frequency.setTargetAtTime(v, ctx.currentTime, 0.025);
    },
  });
  const subFader = createVerticalFader({
    label: 'SUB',
    min: -12,
    max: 12,
    initial: 1.5,
    unit: 'dB',
    snapZero: true,
    onChange: (v) => {
      if (audioReady && subShelf && ctx) subShelf.gain.setTargetAtTime(v, ctx.currentTime, 0.025);
    },
  });
  const limFader = createVerticalFader({
    label: 'LIM',
    min: -24,
    max: 0,
    initial: -1,
    unit: 'dB',
    onChange: (v) => {
      if (audioReady && limiter && ctx) limiter.threshold.setTargetAtTime(v, ctx.currentTime, 0.025);
    },
  });

  dlmsView.appendChild(hpfFader.strip);
  dlmsView.appendChild(subFader.strip);
  dlmsView.appendChild(limFader.strip);

  const warmVocalCurve = {
    80: 1.5,
    100: 2.0,
    125: 2.0,
    160: 1.5,
    250: -1.0,
    315: -1.5,
    400: -1.0,
    1250: 1.0,
    1600: 1.5,
    2000: 1.5,
    2500: 1.0,
    3150: -0.5,
    4000: -0.5,
    8000: 1.5,
    10000: 2.0,
    12500: 2.5,
    16000: 3.0,
    18000: 2.5,
    20000: 2.0,
  };

  warmVocalBtn.addEventListener('click', () => {
    resumeCtx();
    geqVuList.forEach((item) => {
      const target = warmVocalCurve[item.freq] || 0;
      item.setVal(target, true);
    });
    hpfFader.setVal(32, true);
    subFader.setVal(1.5, true);
    limFader.setVal(-1.0, true);
  });

  flatBtn.addEventListener('click', () => {
    resumeCtx();
    geqVuList.forEach((item) => item.setVal(0, true));
    hpfFader.setVal(30, true);
    subFader.setVal(0, true);
    limFader.setVal(-1.0, true);
  });

  const views = { geq32: geqView, peq: peqView, fx: fxView, dlms: dlmsView };

  function switchTab(id) {
    Object.keys(views).forEach((k) => {
      views[k].style.display = k === id ? 'flex' : 'none';
      if (tabButtons[k]) tabButtons[k].classList.toggle('active', k === id);
    });
  }

  tabNames.forEach((t) => {
    const btn = document.createElement('button');
    btn.className = 'livia-tab';
    btn.textContent = t.label;
    btn.addEventListener('click', () => switchTab(t.id));
    tabButtons[t.id] = btn;
    tabs.appendChild(btn);
  });

  workArea.appendChild(geqView);
  workArea.appendChild(peqView);
  workArea.appendChild(fxView);
  workArea.appendChild(dlmsView);
  switchTab('geq32');

  const masterFader = createVerticalFader({
    label: 'MASTER',
    min: -24,
    max: 6,
    initial: 0,
    unit: 'dB',
    snapZero: true,
    isMaster: true,
    onChange: (v) => {
      if (audioReady && masterGain && ctx) {
        const linear = Math.pow(10, v / 20);
        masterGain.gain.setTargetAtTime(linear, ctx.currentTime, 0.025);
      }
    },
  });

  mainGrid.appendChild(workArea);
  mainGrid.appendChild(masterFader.strip);

  let hidden = false;
  hideBtn.addEventListener('click', () => {
    hidden = !hidden;
    mainGrid.style.display = hidden ? 'none' : 'flex';
    hideBtn.textContent = hidden ? 'SHOW' : 'HIDE';
  });

  panel.appendChild(topBar);
  panel.appendChild(mainGrid);

  function ensureRackMounted() {
    try {
      if (!document.getElementById('livia-rak-dlms-style') && document.head) {
        document.head.appendChild(style);
      }
      if (!document.getElementById('livia-rak-dlms') && document.body) {
        document.body.appendChild(panel);
        geqVuList.forEach((f) => f.refreshCap());
        hpfFader.refreshCap();
        subFader.refreshCap();
        limFader.refreshCap();
        masterFader.refreshCap();
      }
    } catch (_) {}
  }

  window.__LIVIA_ENSURE_MOUNT__ = ensureRackMounted;
  ensureRackMounted();

  try {
    const observer = new MutationObserver(() => {
      ensureRackMounted();
      const vid = document.querySelector('video');
      if (vid) hookYouTubeVideo(vid);
    });
    observer.observe(document.documentElement || document.body, { childList: true, subtree: true });
  } catch (_) {}

  function updateMeters() {
    ensureRackMounted();

    if (!hidden && audioReady && audioSource && ctx && ctx.state === 'running' && masterAnalyser) {
      const bins = new Uint8Array(masterAnalyser.frequencyBinCount);
      masterAnalyser.getByteFrequencyData(bins);
      const nyquist = ctx.sampleRate / 2;
      const binWidth = nyquist / bins.length;

      let totalEnergy = 0;
      for (let i = 0; i < geqVuList.length; i++) {
        const item = geqVuList[i];
        const centerIdx = Math.max(0, Math.min(bins.length - 1, Math.round(item.freq / binWidth)));
        const span = Math.max(1, Math.round(centerIdx * 0.15));
        let sum = 0;
        let cnt = 0;
        for (let k = Math.max(0, centerIdx - span); k <= Math.min(bins.length - 1, centerIdx + span); k++) {
          sum += bins[k];
          cnt++;
        }
        const avg = cnt > 0 ? (sum / cnt) / 255 : 0;
        const gainVal = geqFilters[i] ? geqFilters[i].filter.gain.value : 0;
        const gainFactor = Math.pow(10, gainVal / 20);
        const pct = Math.min(100, avg * gainFactor * 145);
        item.vuFill.style.height = `${pct.toFixed(1)}%`;
        totalEnergy += avg;
      }

      const masterAvg = (totalEnergy / geqVuList.length) * Math.max(0, masterGain ? masterGain.gain.value : 1);
      const masterPct = Math.min(100, masterAvg * 175);
      masterFader.vuFill.style.height = `${masterPct.toFixed(1)}%`;

      const gr = limiter && typeof limiter.reduction === 'number' ? Math.min(0, limiter.reduction) : 0;
      const grAbs = Math.abs(gr);
      grFill.style.width = `${Math.min(100, (grAbs / 18) * 100).toFixed(1)}%`;
      grTxt.textContent = `${gr.toFixed(1)}dB`;
    } else {
      for (const item of geqVuList) item.vuFill.style.height = '0%';
      masterFader.vuFill.style.height = '0%';
      grFill.style.width = '0%';
      grTxt.textContent = '0.0dB';
    }

    requestAnimationFrame(updateMeters);
  }

  requestAnimationFrame(updateMeters);
})();
