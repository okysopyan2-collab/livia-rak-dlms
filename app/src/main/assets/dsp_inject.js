(function () {
  if (window.__LIVIA_RAK_DLMS__) return;
  window.__LIVIA_RAK_DLMS__ = true;

  const AudioCtx = window.AudioContext || window.webkitAudioContext;
  const ctx = new AudioCtx();

  const hpf = ctx.createBiquadFilter();
  hpf.type = 'highpass';
  hpf.frequency.value = 30;

  const subShelf = ctx.createBiquadFilter();
  subShelf.type = 'lowshelf';
  subShelf.frequency.value = 60;
  subShelf.gain.value = 0;

  const lowShelf = ctx.createBiquadFilter();
  lowShelf.type = 'lowshelf';
  lowShelf.frequency.value = 140;
  lowShelf.gain.value = 0;

  const midPeak = ctx.createBiquadFilter();
  midPeak.type = 'peaking';
  midPeak.frequency.value = 1000;
  midPeak.Q.value = 1.4;
  midPeak.gain.value = 0;

  const highShelf = ctx.createBiquadFilter();
  highShelf.type = 'highshelf';
  highShelf.frequency.value = 8000;
  highShelf.gain.value = 0;

  const limiter = ctx.createDynamicsCompressor();
  limiter.threshold.value = 0;
  limiter.knee.value = 0;
  limiter.ratio.value = 20;
  limiter.attack.value = 0.002;
  limiter.release.value = 0.12;

  const masterGain = ctx.createGain();
  masterGain.gain.value = 1.0;

  let isBypass = false;
  let audioSource = null;

  function rebuildChain() {
    if (!audioSource) return;
    try {
      audioSource.disconnect();
      hpf.disconnect();
      subShelf.disconnect();
      lowShelf.disconnect();
      midPeak.disconnect();
      highShelf.disconnect();
      limiter.disconnect();
      masterGain.disconnect();

      if (isBypass) {
        audioSource.connect(ctx.destination);
      } else {
        audioSource.connect(hpf);
        hpf.connect(subShelf);
        subShelf.connect(lowShelf);
        lowShelf.connect(midPeak);
        midPeak.connect(highShelf);
        highShelf.connect(limiter);
        limiter.connect(masterGain);
        masterGain.connect(ctx.destination);
      }
    } catch (err) {
      console.error('Livia Rak DLMS chain error:', err);
    }
  }

  function hookYouTubeVideo(video) {
    if (!video || video.dataset.liviaHooked) return;
    try {
      audioSource = ctx.createMediaElementSource(video);
      video.dataset.liviaHooked = 'true';
      rebuildChain();

      video.addEventListener('play', () => {
        if (ctx.state === 'suspended') ctx.resume();
      });
    } catch (err) {
      console.error('Hook video gagal:', err);
    }
  }

  const observer = new MutationObserver(() => {
    const vid = document.querySelector('video');
    if (vid) hookYouTubeVideo(vid);
  });
  observer.observe(document.documentElement, { childList: true, subtree: true });

  const style = document.createElement('style');
  style.textContent = `
    #livia-rak-dlms {
      position: fixed;
      left: 0;
      right: 0;
      bottom: 0;
      z-index: 999999;
      background: linear-gradient(180deg, #1b2028 0%, #111419 100%);
      border-top: 2px solid #394352;
      color: #eef2f7;
      font-family: sans-serif;
      padding: 8px 8px 12px;
      box-shadow: 0 -8px 22px rgba(0,0,0,0.75);
      user-select: none;
    }
    .livia-rack-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 4px 6px 8px;
      margin-bottom: 6px;
      border-bottom: 1px solid #28303b;
      font-size: 12px;
    }
    .livia-rack-brand {
      display: flex;
      align-items: center;
      gap: 7px;
      font-weight: 800;
      letter-spacing: 0.7px;
      color: #f5b041;
    }
    .livia-rack-led {
      width: 8px;
      height: 8px;
      border-radius: 50%;
      background: #4cd964;
      box-shadow: 0 0 8px #4cd964;
    }
    .livia-rack-led.bypassed {
      background: #e74c3c;
      box-shadow: 0 0 8px #e74c3c;
    }
    .livia-btn {
      background: #232a35;
      color: #fff;
      border: 1px solid #3f4a5a;
      border-radius: 5px;
      padding: 4px 10px;
      font-size: 11px;
      font-weight: 700;
    }
    .livia-btn.active {
      background: #c0392b;
      border-color: #e74c3c;
    }
    .livia-fader-row {
      display: flex;
      justify-content: flex-start;
      align-items: center;
      gap: 6px;
      overflow-x: auto;
      padding-bottom: 2px;
      touch-action: pan-x;
    }
    .livia-strip {
      flex: 0 0 auto;
      display: flex;
      flex-direction: column;
      align-items: center;
      width: 58px;
      background: #161a21;
      border: 1px solid #252c37;
      border-radius: 7px;
      padding: 6px 3px;
    }
    .livia-label {
      font-size: 10px;
      font-weight: 800;
      color: #9aa7b8;
      margin-bottom: 2px;
    }
    .livia-label.sub-tag {
      color: #f5b041;
    }
    .livia-label.lim-tag {
      color: #ff6b6b;
    }
    .livia-val {
      font-size: 10px;
      font-weight: 700;
      color: #4cd964;
      margin-bottom: 6px;
      min-height: 14px;
    }
    .livia-track {
      position: relative;
      width: 34px;
      height: 132px;
      background: #0b0d11;
      border: 1px solid #2b3340;
      border-radius: 6px;
      touch-action: none;
    }
    .livia-slot {
      position: absolute;
      left: 50%;
      top: 12px;
      bottom: 12px;
      width: 4px;
      transform: translateX(-50%);
      background: #232934;
      border-radius: 2px;
    }
    .livia-zero-line {
      position: absolute;
      left: 4px;
      right: 4px;
      top: 50%;
      height: 1px;
      transform: translateY(-50%);
      background: rgba(245, 176, 65, 0.5);
      pointer-events: none;
    }
    .livia-cap {
      position: absolute;
      left: 3px;
      right: 3px;
      height: 22px;
      background: linear-gradient(180deg, #5a6576 0%, #2d3440 48%, #181d24 52%, #3d4654 100%);
      border: 1px solid #828fa3;
      border-radius: 3px;
      box-shadow: 0 2px 6px rgba(0,0,0,0.75);
      pointer-events: none;
    }
    .livia-cap::after {
      content: "";
      position: absolute;
      left: 4px;
      right: 4px;
      top: 50%;
      height: 2px;
      transform: translateY(-50%);
      background: #f5b041;
    }
  `;
  document.head.appendChild(style);

  function createVerticalFader({ label, tagClass = '', min, max, initial, unit, snapZero = false, onChange }) {
    const strip = document.createElement('div');
    strip.className = 'livia-strip';

    const lbl = document.createElement('div');
    lbl.className = `livia-label ${tagClass}`.trim();
    lbl.textContent = label;

    const valText = document.createElement('div');
    valText.className = 'livia-val';

    const track = document.createElement('div');
    track.className = 'livia-track';

    const slot = document.createElement('div');
    slot.className = 'livia-slot';

    const zeroLine = document.createElement('div');
    zeroLine.className = 'livia-zero-line';
    if (min >= 0 || max <= 0) {
      zeroLine.style.display = 'none';
    }

    const cap = document.createElement('div');
    cap.className = 'livia-cap';

    track.appendChild(slot);
    track.appendChild(zeroLine);
    track.appendChild(cap);
    strip.appendChild(lbl);
    strip.appendChild(valText);
    strip.appendChild(track);

    let currentVal = initial;
    const capHeight = 22;

    function applySnapZero(val) {
      if (!snapZero || min >= 0 || max <= 0) return val;
      const range = max - min;
      const threshold = range * 0.035;
      return Math.abs(val) <= threshold ? 0 : val;
    }

    function updateFromValue(val, triggerCallback = true) {
      const clamped = Math.max(min, Math.min(max, val));
      currentVal = applySnapZero(clamped);

      const ratio = (currentVal - min) / (max - min);
      const usableHeight = track.clientHeight - capHeight;
      const topPx = (1 - ratio) * usableHeight;
      cap.style.top = `${topPx}px`;

      const formatted =
        unit === 'Hz'
          ? `${Math.round(currentVal)}Hz`
          : `${currentVal > 0 && unit === 'dB' ? '+' : ''}${currentVal.toFixed(1)}${unit}`;
      valText.textContent = formatted;

      if (triggerCallback && typeof onChange === 'function') {
        onChange(currentVal);
      }
    }

    let dragging = false;
    let startY = 0;
    let startVal = initial;

    track.addEventListener('pointerdown', (e) => {
      e.preventDefault();
      dragging = true;
      startY = e.clientY;
      startVal = currentVal;
      track.setPointerCapture(e.pointerId);
      if (ctx.state === 'suspended') ctx.resume();

      const capRect = cap.getBoundingClientRect();
      if (e.clientY < capRect.top || e.clientY > capRect.bottom) {
        const rect = track.getBoundingClientRect();
        const usableHeight = rect.height - capHeight;
        const relY = Math.max(0, Math.min(usableHeight, e.clientY - rect.top - capHeight / 2));
        const ratio = 1 - relY / usableHeight;
        startVal = min + ratio * (max - min);
        startY = e.clientY;
        updateFromValue(startVal, true);
      }
    });

    track.addEventListener('pointermove', (e) => {
      if (!dragging) return;
      const rect = track.getBoundingClientRect();
      const usableHeight = Math.max(1, rect.height - capHeight);
      const deltaY = startY - e.clientY;
      const deltaVal = (deltaY / usableHeight) * (max - min);
      updateFromValue(startVal + deltaVal, true);
    });

    const stopDrag = (e) => {
      if (!dragging) return;
      dragging = false;
      if (track.hasPointerCapture(e.pointerId)) {
        track.releasePointerCapture(e.pointerId);
      }
    };

    track.addEventListener('pointerup', stopDrag);
    track.addEventListener('pointercancel', stopDrag);

    track.addEventListener('dblclick', () => {
      updateFromValue(initial, true);
    });

    requestAnimationFrame(() => updateFromValue(initial, true));
    return strip;
  }

  const panel = document.createElement('div');
  panel.id = 'livia-rak-dlms';

  const header = document.createElement('div');
  header.className = 'livia-rack-header';

  const brand = document.createElement('div');
  brand.className = 'livia-rack-brand';

  const led = document.createElement('span');
  led.className = 'livia-rack-led';

  const title = document.createElement('span');
  title.textContent = 'LIVIA RAK DLMS';

  brand.appendChild(led);
  brand.appendChild(title);

  const actions = document.createElement('div');
  actions.style.display = 'flex';
  actions.style.gap = '6px';

  const bypassBtn = document.createElement('button');
  bypassBtn.className = 'livia-btn';
  bypassBtn.textContent = 'BYPASS';
  bypassBtn.addEventListener('click', () => {
    isBypass = !isBypass;
    bypassBtn.classList.toggle('active', isBypass);
    bypassBtn.textContent = isBypass ? 'BYPASSED' : 'BYPASS';
    led.classList.toggle('bypassed', isBypass);
    rebuildChain();
  });

  const toggleBtn = document.createElement('button');
  toggleBtn.className = 'livia-btn';
  toggleBtn.textContent = 'HIDE';

  const row = document.createElement('div');
  row.className = 'livia-fader-row';

  let isHidden = false;
  toggleBtn.addEventListener('click', () => {
    isHidden = !isHidden;
    row.style.display = isHidden ? 'none' : 'flex';
    toggleBtn.textContent = isHidden ? 'SHOW' : 'HIDE';
  });

  actions.appendChild(bypassBtn);
  actions.appendChild(toggleBtn);
  header.appendChild(brand);
  header.appendChild(actions);

  row.appendChild(
    createVerticalFader({
      label: 'HPF',
      min: 20,
      max: 250,
      initial: 30,
      unit: 'Hz',
      onChange: (v) => {
        hpf.frequency.setTargetAtTime(v, ctx.currentTime, 0.015);
      },
    })
  );

  row.appendChild(
    createVerticalFader({
      label: 'SUB',
      tagClass: 'sub-tag',
      min: -12,
      max: 12,
      initial: 0,
      unit: 'dB',
      snapZero: true,
      onChange: (v) => {
        subShelf.gain.setTargetAtTime(v, ctx.currentTime, 0.015);
      },
    })
  );

  row.appendChild(
    createVerticalFader({
      label: 'LOW',
      min: -12,
      max: 12,
      initial: 0,
      unit: 'dB',
      snapZero: true,
      onChange: (v) => {
        lowShelf.gain.setTargetAtTime(v, ctx.currentTime, 0.015);
      },
    })
  );

  row.appendChild(
    createVerticalFader({
      label: 'MID',
      min: -12,
      max: 12,
      initial: 0,
      unit: 'dB',
      snapZero: true,
      onChange: (v) => {
        midPeak.gain.setTargetAtTime(v, ctx.currentTime, 0.015);
      },
    })
  );

  row.appendChild(
    createVerticalFader({
      label: 'HIGH',
      min: -12,
      max: 12,
      initial: 0,
      unit: 'dB',
      snapZero: true,
      onChange: (v) => {
        highShelf.gain.setTargetAtTime(v, ctx.currentTime, 0.015);
      },
    })
  );

  row.appendChild(
    createVerticalFader({
      label: 'LIM',
      tagClass: 'lim-tag',
      min: -24,
      max: 0,
      initial: 0,
      unit: 'dB',
      onChange: (v) => {
        limiter.threshold.setTargetAtTime(v, ctx.currentTime, 0.015);
      },
    })
  );

  row.appendChild(
    createVerticalFader({
      label: 'MASTER',
      min: -12,
      max: 6,
      initial: 0,
      unit: 'dB',
      snapZero: true,
      onChange: (v) => {
        const linear = Math.pow(10, v / 20);
        masterGain.gain.setTargetAtTime(linear, ctx.currentTime, 0.015);
      },
    })
  );

  panel.appendChild(header);
  panel.appendChild(row);
  document.body.appendChild(panel);
})();
