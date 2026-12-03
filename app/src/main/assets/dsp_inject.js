(function () {
  if (document.getElementById('livia-rak-dlms')) return;

  function mountRackUI() {
    if (document.getElementById('livia-rak-dlms')) return;
    var root = document.body || document.documentElement;
    if (!root) return;

    var oldBadge = document.getElementById('livia-test-badge');
    if (oldBadge && oldBadge.parentNode) oldBadge.parentNode.removeChild(oldBadge);

    var panel = document.createElement('div');
    panel.id = 'livia-rak-dlms';
    panel.style.cssText = [
      'position:fixed',
      'left:0',
      'right:0',
      'bottom:0',
      'z-index:2147483647',
      'background:linear-gradient(180deg,#1b2028 0%,#101318 100%)',
      'border-top:2px solid #f5b041',
      'color:#eef2f7',
      'font-family:sans-serif',
      'padding:6px 8px 10px',
      'box-shadow:0 -8px 22px rgba(0,0,0,0.9)',
      'user-select:none'
    ].join(';');

    var topBar = document.createElement('div');
    topBar.style.cssText = 'display:flex;justify-content:space-between;align-items:center;gap:6px;flex-wrap:wrap;margin-bottom:6px;';

    var title = document.createElement('div');
    title.textContent = 'LIVIA RAK DLMS';
    title.style.cssText = 'font-size:11px;font-weight:800;color:#f5b041;letter-spacing:0.5px;';

    var btnRow = document.createElement('div');
    btnRow.style.cssText = 'display:flex;gap:4px;flex-wrap:wrap;';

    var bodyArea = document.createElement('div');
    bodyArea.style.cssText = 'display:flex;gap:6px;overflow-x:auto;padding-bottom:2px;align-items:flex-end;';

    var tabs = ['32-EQ', 'PEQ', 'EFFECT', 'SUB/LIM', 'WARM VOCAL', 'FLAT', 'HIDE'];
    var hidden = false;

    tabs.forEach(function (label) {
      var b = document.createElement('button');
      b.textContent = label;
      b.style.cssText = 'background:#232a35;color:#fff;border:1px solid #465366;border-radius:4px;padding:3px 7px;font-size:9px;font-weight:700;';
      b.addEventListener('click', function () {
        if (label === 'HIDE') {
          hidden = !hidden;
          bodyArea.style.display = hidden ? 'none' : 'flex';
          b.textContent = hidden ? 'SHOW' : 'HIDE';
        } else {
          renderTabContent(label, bodyArea);
        }
      });
      btnRow.appendChild(b);
    });

    topBar.appendChild(title);
    topBar.appendChild(btnRow);
    panel.appendChild(topBar);
    panel.appendChild(bodyArea);
    root.appendChild(panel);

    renderTabContent('32-EQ', bodyArea);
    initAudioAndControls(panel, bodyArea);
  }

  function makeFaderCard(name, minVal, maxVal, initVal, unit, onChange) {
    var card = document.createElement('div');
    card.style.cssText = 'flex:0 0 auto;width:48px;background:#151920;border:1px solid #2b3340;border-radius:6px;padding:4px 3px;display:flex;flex-direction:column;align-items:center;gap:3px;';

    var lbl = document.createElement('div');
    lbl.textContent = name;
    lbl.style.cssText = 'font-size:8px;font-weight:800;color:#9aa7b8;white-space:nowrap;';

    var valTxt = document.createElement('div');
    valTxt.style.cssText = 'font-size:8px;font-weight:700;color:#4cd964;white-space:nowrap;';

    var range = document.createElement('input');
    range.type = 'range';
    range.min = String(minVal);
    range.max = String(maxVal);
    range.step = unit === 'Hz' ? '1' : '0.5';
    range.value = String(initVal);
    range.style.cssText = 'writing-mode:vertical-lr;direction:rtl;width:24px;height:86px;accent-color:#f5b041;';

    function updateLabel(v) {
      valTxt.textContent = unit === 'Hz'
        ? Math.round(v) + 'Hz'
        : (v > 0 && unit === 'dB' ? '+' : '') + Number(v).toFixed(1) + unit;
    }

    updateLabel(initVal);
    range.addEventListener('input', function () {
      var v = parseFloat(range.value);
      updateLabel(v);
      if (typeof onChange === 'function') onChange(v);
    });

    card.appendChild(lbl);
    card.appendChild(valTxt);
    card.appendChild(range);
    return { card: card, setValue: function (v) { range.value = String(v); updateLabel(v); if (typeof onChange === 'function') onChange(v); } };
  }

  var geqFreqs = [
    20, 25, 31.5, 40, 50, 63, 80, 100,
    125, 160, 200, 250, 315, 400, 500, 630,
    800, 1000, 1250, 1600, 2000, 2500, 3150, 4000,
    5000, 6300, 8000, 10000, 12500, 16000, 18000, 20000
  ];

  var dspState = {
    geqGains: geqFreqs.map(function () { return 0; }),
    hpf: 32,
    sub: 1.5,
    lim: -1,
    master: 0,
    fxMix: 0,
    delayMs: 280,
    reverb: 25,
    setters: {}
  };

  function applyWarmVocal() {
    var curve = {
      80: 1.5, 100: 2.0, 125: 2.0, 160: 1.5,
      250: -1.0, 315: -1.5, 400: -1.0,
      1250: 1.0, 1600: 1.5, 2000: 1.5, 2500: 1.0,
      3150: -0.5, 4000: -0.5,
      8000: 1.5, 10000: 2.0, 12500: 2.5, 16000: 3.0, 18000: 2.5, 20000: 2.0
    };
    geqFreqs.forEach(function (f, idx) {
      var g = curve[f] || 0;
      dspState.geqGains[idx] = g;
      if (dspState.setters['geq_' + idx]) dspState.setters['geq_' + idx](g);
      if (dspState.geqFilters && dspState.geqFilters[idx] && dspState.ctx) {
        dspState.geqFilters[idx].gain.setTargetAtTime(g, dspState.ctx.currentTime, 0.025);
      }
    });
  }

  function applyFlat() {
    geqFreqs.forEach(function (_, idx) {
      dspState.geqGains[idx] = 0;
      if (dspState.setters['geq_' + idx]) dspState.setters['geq_' + idx](0);
      if (dspState.geqFilters && dspState.geqFilters[idx] && dspState.ctx) {
        dspState.geqFilters[idx].gain.setTargetAtTime(0, dspState.ctx.currentTime, 0.025);
      }
    });
  }

  function renderTabContent(tabName, container) {
    container.innerHTML = '';
    dspState.setters = {};

    if (tabName === 'WARM VOCAL') {
      applyWarmVocal();
      renderTabContent('32-EQ', container);
      return;
    }
    if (tabName === 'FLAT') {
      applyFlat();
      renderTabContent('32-EQ', container);
      return;
    }

    if (tabName === '32-EQ') {
      geqFreqs.forEach(function (freq, idx) {
        var label = freq >= 1000 ? (freq / 1000) + 'k' : String(freq);
        var fader = makeFaderCard(label, -12, 12, dspState.geqGains[idx], 'dB', function (v) {
          dspState.geqGains[idx] = v;
          if (dspState.geqFilters && dspState.geqFilters[idx] && dspState.ctx) {
            dspState.geqFilters[idx].gain.setTargetAtTime(v, dspState.ctx.currentTime, 0.025);
          }
        });
        dspState.setters['geq_' + idx] = fader.setValue;
        container.appendChild(fader.card);
      });
    } else if (tabName === 'SUB/LIM') {
      var hpfF = makeFaderCard('HPF', 20, 250, dspState.hpf, 'Hz', function (v) {
        dspState.hpf = v;
        if (dspState.hpfNode && dspState.ctx) dspState.hpfNode.frequency.setTargetAtTime(v, dspState.ctx.currentTime, 0.025);
      });
      var subF = makeFaderCard('SUB', -12, 12, dspState.sub, 'dB', function (v) {
        dspState.sub = v;
        if (dspState.subNode && dspState.ctx) dspState.subNode.gain.setTargetAtTime(v, dspState.ctx.currentTime, 0.025);
      });
      var limF = makeFaderCard('LIM', -24, 0, dspState.lim, 'dB', function (v) {
        dspState.lim = v;
        if (dspState.limNode && dspState.ctx) dspState.limNode.threshold.setTargetAtTime(v, dspState.ctx.currentTime, 0.025);
      });
      container.appendChild(hpfF.card);
      container.appendChild(subF.card);
      container.appendChild(limF.card);
    } else {
      var mixF = makeFaderCard('FX MIX', 0, 100, dspState.fxMix, '%', function (v) {
        dspState.fxMix = v;
        if (dspState.fxGain && dspState.ctx) dspState.fxGain.gain.setTargetAtTime(v / 100, dspState.ctx.currentTime, 0.025);
      });
      var dlyF = makeFaderCard('DELAY', 50, 900, dspState.delayMs, 'ms', function (v) {
        dspState.delayMs = v;
        if (dspState.delayNode && dspState.ctx) dspState.delayNode.delayTime.setTargetAtTime(v / 1000, dspState.ctx.currentTime, 0.025);
      });
      var revF = makeFaderCard('REVERB', 0, 100, dspState.reverb, '%', function (v) {
        dspState.reverb = v;
        if (dspState.revGain && dspState.ctx) dspState.revGain.gain.setTargetAtTime(v / 100, dspState.ctx.currentTime, 0.025);
      });
      container.appendChild(mixF.card);
      container.appendChild(dlyF.card);
      container.appendChild(revF.card);
    }

    var masterF = makeFaderCard('MASTER', -24, 6, dspState.master, 'dB', function (v) {
      dspState.master = v;
      if (dspState.masterNode && dspState.ctx) dspState.masterNode.gain.setTargetAtTime(Math.pow(10, v / 20), dspState.ctx.currentTime, 0.025);
    });
    container.appendChild(masterF.card);
  }

  function initAudioAndControls() {
    try {
      var AudioCtx = window.AudioContext || window.webkitAudioContext;
      if (!AudioCtx) return;
      var ctx = new AudioCtx();
      dspState.ctx = ctx;

      var hpfNode = ctx.createBiquadFilter();
      hpfNode.type = 'highpass';
      hpfNode.frequency.value = dspState.hpf;
      dspState.hpfNode = hpfNode;

      var subNode = ctx.createBiquadFilter();
      subNode.type = 'lowshelf';
      subNode.frequency.value = 65;
      subNode.gain.value = dspState.sub;
      dspState.subNode = subNode;

      dspState.geqFilters = geqFreqs.map(function (freq, i) {
        var f = ctx.createBiquadFilter();
        f.type = 'peaking';
        f.frequency.value = freq;
        f.Q.value = 3.0;
        f.gain.value = dspState.geqGains[i] || 0;
        return f;
      });

      var limNode = ctx.createDynamicsCompressor();
      limNode.threshold.value = dspState.lim;
      limNode.ratio.value = 12;
      dspState.limNode = limNode;

      var delayNode = ctx.createDelay(2.0);
      delayNode.delayTime.value = dspState.delayMs / 1000;
      dspState.delayNode = delayNode;

      var revGain = ctx.createGain();
      revGain.gain.value = dspState.reverb / 100;
      dspState.revGain = revGain;

      var fxGain = ctx.createGain();
      fxGain.gain.value = dspState.fxMix / 100;
      dspState.fxGain = fxGain;

      var masterNode = ctx.createGain();
      masterNode.gain.value = Math.pow(10, dspState.master / 20);
      dspState.masterNode = masterNode;

      var hooked = false;
      function hookVideo() {
        if (hooked) return;
        var vid = document.querySelector('video');
        if (!vid) return;
        try {
          var src = ctx.createMediaElementSource(vid);
          var prev = src;
          prev.connect(hpfNode);
          hpfNode.connect(subNode);
          prev = subNode;
          dspState.geqFilters.forEach(function (flt) {
            prev.connect(flt);
            prev = flt;
          });
          prev.connect(limNode);
          limNode.connect(masterNode);
          masterNode.connect(ctx.destination);
          hooked = true;
          vid.addEventListener('play', function () {
            if (ctx.state === 'suspended') ctx.resume().catch(function () {});
          });
        } catch (_) {}
      }

      hookVideo();
      setInterval(function () {
        mountRackUI();
        hookVideo();
      }, 1500);
    } catch (_) {}
  }

  window.__LIVIA_ENSURE_MOUNT__ = mountRackUI;
  mountRackUI();
  setInterval(mountRackUI, 1500);
})();
