package com.livia.rakdlms;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setUserAgentString(
            "Mozilla/5.0 (Linux; Android 10; Mobile) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
        );

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                mainHandler.removeCallbacksAndMessages(null);
                mainHandler.postDelayed(() -> injectDspScript(view), 600L);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }
        });

        webView.loadUrl("https://m.youtube.com");
    }

    private void injectDspScript(WebView view) {
        if (view == null) return;
        try {
            String jsCode =
                "(function(){" +
                "  try {" +
                "    var root = document.body || document.documentElement;" +
                "    if (!root || document.getElementById('livia-rack-root')) return;" +
                "    var freqs32 = [20,25,31.5,40,50,63,80,100,125,160,200,250,315,400,500,630,800,1000,1250,1600,2000,2500,3150,4000,5000,6300,8000,10000,12500,16000,18000,20000];" +
                "    var eqInit = [];" +
                "    for (var z = 0; z < 32; z++) eqInit.push(0);" +
                "    if (!window.__LIVIA_DSP_STATE__) {" +
                "      window.__LIVIA_DSP_STATE__ = {" +
                "        masterDb: 0, masterEqLrDb: 0, limOn: true, limThreshDb: -2.0, open: false," +
                "        muted: { SUB:false, LOW:false, MID:false, HIGH:false }," +
                "        chDb: { SUB:0, LOW:0, MID:0, HIGH:0 }," +
                "        eq32Db: eqInit," +
                "        analyser: null, dataArr: null, connectedEl: null, ctx: null," +
                "        masterGain: null, filters: null, eq32Nodes: null, eqLrL: null, eqLrR: null, limiterNode: null, audioHooked: false" +
                "      };" +
                "    }" +
                "    var st = window.__LIVIA_DSP_STATE__;" +

                "    function fmtDb(v){ var n = Number(v || 0); return (n > 0 ? '+' : '') + n.toFixed(1) + ' dB'; }" +
                "    function fmtHz(f){ return f >= 1000 ? ((f / 1000).toFixed(f % 1000 === 0 ? 0 : 1) + 'k') : String(f); }" +
                "    function dbToLin(db){ return Math.pow(10, Number(db || 0) / 20); }" +

                "    function createConsoleFader(cfg){" +
                "      var minV = cfg.min, maxV = cfg.max, stepV = cfg.step || 0.5;" +
                "      var heightPx = cfg.height || 82, knobH = cfg.knobH || 18, knobW = cfg.knobW || 22;" +
                "      var curVal = Number(cfg.value || 0);" +
                "      var box = document.createElement('div');" +
                "      box.style.cssText = 'position:relative;height:' + heightPx + 'px;width:' + (knobW + 14) + 'px;display:flex;align-items:center;justify-content:center;touch-action:none;user-select:none;';" +
                "      var track = document.createElement('div');" +
                "      track.style.cssText = 'position:relative;width:4px;height:' + (heightPx - 10) + 'px;background:#070a0e;border:1px solid #2b3545;border-radius:2px;';" +
                "      var zeroLine = document.createElement('div');" +
                "      zeroLine.style.cssText = 'position:absolute;left:-4px;right:-4px;top:50%;height:1px;background:#f5b041;pointer-events:none;';" +
                "      track.appendChild(zeroLine);" +
                "      var knob = document.createElement('div');" +
                "      knob.style.cssText = 'position:absolute;left:50%;transform:translateX(-50%);width:' + knobW + 'px;height:' + knobH + 'px;border-radius:3px;background:#6b7280;border:1px solid #1f2937;box-shadow:0 2px 3px #000000;display:flex;align-items:center;justify-content:center;pointer-events:none;';" +
                "      var indLine = document.createElement('div');" +
                "      indLine.style.cssText = 'width:82%;height:2px;background:#f8fafc;border-radius:1px;';" +
                "      knob.appendChild(indLine); track.appendChild(knob); box.appendChild(track);" +

                "      function clampStep(v){" +
                "        var c = Math.max(minV, Math.min(maxV, v));" +
                "        var s = Math.round(c / stepV) * stepV;" +
                "        return Math.max(minV, Math.min(maxV, Number(s.toFixed(2))));" +
                "      }" +
                "      function renderPos(v){" +
                "        curVal = clampStep(v);" +
                "        var ratio = (curVal - minV) / (maxV - minV);" +
                "        var usableH = (heightPx - 10) - knobH;" +
                "        knob.style.top = Math.round((1 - ratio) * usableH) + 'px';" +
                "      }" +
                "      function setFromClientY(clientY){" +
                "        var rect = track.getBoundingClientRect();" +
                "        var usableH = rect.height - knobH;" +
                "        var relY = clientY - rect.top - (knobH / 2);" +
                "        var clampedY = Math.max(0, Math.min(usableH, relY));" +
                "        var ratio = 1 - (clampedY / (usableH || 1));" +
                "        var nextVal = clampStep(minV + ratio * (maxV - minV));" +
                "        if (nextVal !== curVal) { renderPos(nextVal); if (typeof cfg.onChange === 'function') cfg.onChange(curVal); }" +
                "      }" +
                "      box.addEventListener('touchstart', function(ev){ if (ev.cancelable) ev.preventDefault(); if (ev.touches && ev.touches.length) setFromClientY(ev.touches[0].clientY); }, { passive: false });" +
                "      box.addEventListener('touchmove', function(ev){ if (ev.cancelable) ev.preventDefault(); if (ev.touches && ev.touches.length) setFromClientY(ev.touches[0].clientY); }, { passive: false });" +
                "      renderPos(curVal);" +
                "      return { el: box, setValue: renderPos };" +
                "    }" +

                "    function createHorizKnobFader(cfg){" +
                "      var minV = cfg.min, maxV = cfg.max, stepV = cfg.step || 0.5;" +
                "      var widthPx = cfg.width || 160, knobW = cfg.knobW || 24, knobH = cfg.knobH || 18;" +
                "      var accentColor = cfg.accent || '#f5b041';" +
                "      var curVal = Number(cfg.value || 0);" +
                "      var box = document.createElement('div');" +
                "      box.style.cssText = 'position:relative;flex:1;min-width:' + widthPx + 'px;height:' + (knobH + 10) + 'px;display:flex;align-items:center;justify-content:center;touch-action:none;user-select:none;';" +
                "      var track = document.createElement('div');" +
                "      track.style.cssText = 'position:relative;width:100%;height:4px;background:#070a0e;border:1px solid #2b3545;border-radius:2px;';" +
                "      var zeroMark = document.createElement('div');" +
                "      zeroMark.style.cssText = 'position:absolute;top:-4px;bottom:-4px;left:50%;width:1px;background:' + accentColor + ';pointer-events:none;';" +
                "      track.appendChild(zeroMark);" +
                "      var knob = document.createElement('div');" +
                "      knob.style.cssText = 'position:absolute;top:50%;transform:translateY(-50%);width:' + knobW + 'px;height:' + knobH + 'px;border-radius:3px;background:#6b7280;border:1px solid #1f2937;box-shadow:0 2px 3px #000000;display:flex;align-items:center;justify-content:center;pointer-events:none;';" +
                "      var vLine = document.createElement('div');" +
                "      vLine.style.cssText = 'height:78%;width:2px;background:#f8fafc;border-radius:1px;';" +
                "      knob.appendChild(vLine); track.appendChild(knob); box.appendChild(track);" +

                "      function clampStep(v){" +
                "        var c = Math.max(minV, Math.min(maxV, v));" +
                "        var s = Math.round(c / stepV) * stepV;" +
                "        return Math.max(minV, Math.min(maxV, Number(s.toFixed(2))));" +
                "      }" +
                "      function renderPos(v){" +
                "        curVal = clampStep(v);" +
                "        var ratio = (curVal - minV) / (maxV - minV);" +
                "        var usableW = Math.max(1, track.clientWidth - knobW);" +
                "        knob.style.left = Math.round(ratio * usableW) + 'px';" +
                "      }" +
                "      function setFromClientX(clientX){" +
                "        var rect = track.getBoundingClientRect();" +
                "        var usableW = Math.max(1, rect.width - knobW);" +
                "        var relX = clientX - rect.left - (knobW / 2);" +
                "        var clampedX = Math.max(0, Math.min(usableW, relX));" +
                "        var ratio = clampedX / usableW;" +
                "        var nextVal = clampStep(minV + ratio * (maxV - minV));" +
                "        if (nextVal !== curVal) { renderPos(nextVal); if (typeof cfg.onChange === 'function') cfg.onChange(curVal); }" +
                "      }" +
                "      box.addEventListener('touchstart', function(ev){ if (ev.cancelable) ev.preventDefault(); if (ev.touches && ev.touches.length) setFromClientX(ev.touches[0].clientX); }, { passive: false });" +
                "      box.addEventListener('touchmove', function(ev){ if (ev.cancelable) ev.preventDefault(); if (ev.touches && ev.touches.length) setFromClientX(ev.touches[0].clientX); }, { passive: false });" +
                "      setTimeout(function(){ renderPos(curVal); }, 30);" +
                "      return { el: box, setValue: renderPos };" +
                "    }" +

                "    function applyAudioParams(){" +
                "      try {" +
                "        if (st.ctx && st.ctx.state === 'suspended') st.ctx.resume();" +
                "        if (st.masterGain && st.ctx) {" +
                "          var anySoloActive = !(st.muted.SUB && st.muted.LOW && st.muted.MID && st.muted.HIGH);" +
                "          st.masterGain.gain.setTargetAtTime(anySoloActive ? dbToLin(st.masterDb) : 0, st.ctx.currentTime, 0.02);" +
                "        }" +
                "        if (st.filters && st.ctx) {" +
                "          var names = ['SUB','LOW','MID','HIGH'];" +
                "          for (var i = 0; i < names.length; i++) {" +
                "            var k = names[i];" +
                "            if (st.filters[k]) st.filters[k].gain.setTargetAtTime(st.muted[k] ? (k === 'SUB' ? -24 : -36) : (st.chDb[k] || 0), st.ctx.currentTime, 0.02);" +
                "          }" +
                "        }" +
                "        if (st.eq32Nodes && st.ctx) {" +
                "          for (var b = 0; b < st.eq32Nodes.length; b++) {" +
                "            if (st.eq32Nodes[b]) st.eq32Nodes[b].gain.setTargetAtTime(st.eq32Db[b] || 0, st.ctx.currentTime, 0.02);" +
                "          }" +
                "        }" +
                "        if (st.eqLrL && st.eqLrR && st.ctx) {" +
                "          st.eqLrL.gain.setTargetAtTime(st.masterEqLrDb || 0, st.ctx.currentTime, 0.02);" +
                "          st.eqLrR.gain.setTargetAtTime(st.masterEqLrDb || 0, st.ctx.currentTime, 0.02);" +
                "        }" +
                "        if (st.limiterNode && st.ctx) {" +
                "          st.limiterNode.threshold.setTargetAtTime(st.limOn ? Number(st.limThreshDb) : 0.0, st.ctx.currentTime, 0.02);" +
                "          st.limiterNode.ratio.setTargetAtTime(st.limOn ? 20.0 : 1.0, st.ctx.currentTime, 0.02);" +
                "        }" +
                "      } catch (e) {}" +
                "    }" +

                "    function tryHookAudio(){" +
                "      try {" +
                "        var vid = document.querySelector('video, audio');" +
                "        if (!vid) return;" +
                "        if (vid === st.connectedEl && st.audioHooked) { applyAudioParams(); return; }" +
                "        var AudioCtx = window.AudioContext || window.webkitAudioContext;" +
                "        if (!AudioCtx) return;" +
                "        if (!st.ctx) st.ctx = new AudioCtx();" +
                "        if (st.ctx.state === 'suspended') st.ctx.resume();" +
                "        var src = st.ctx.createMediaElementSource(vid);" +
                "        var fSub = st.ctx.createBiquadFilter(); fSub.type = 'lowshelf'; fSub.frequency.value = 95; fSub.gain.value = 0;" +
                "        var fLow = st.ctx.createBiquadFilter(); fLow.type = 'lowshelf'; fLow.frequency.value = 240; fLow.gain.value = 0;" +
                "        var fMid = st.ctx.createBiquadFilter(); fMid.type = 'peaking'; fMid.frequency.value = 1200; fMid.Q.value = 1.0; fMid.gain.value = 0;" +
                "        var fHigh = st.ctx.createBiquadFilter(); fHigh.type = 'highshelf'; fHigh.frequency.value = 4800; fHigh.gain.value = 0;" +
                "        var prev = fHigh;" +
                "        src.connect(fSub); fSub.connect(fLow); fLow.connect(fMid); fMid.connect(fHigh);" +
                "        var eqNodes = [];" +
                "        for (var i = 0; i < freqs32.length; i++) {" +
                "          var nd = st.ctx.createBiquadFilter(); nd.type = 'peaking'; nd.frequency.value = freqs32[i]; nd.Q.value = 4.2; nd.gain.value = st.eq32Db[i] || 0;" +
                "          prev.connect(nd); prev = nd; eqNodes.push(nd);" +
                "        }" +
                "        var splitter = st.ctx.createChannelSplitter(2);" +
                "        var eqL = st.ctx.createBiquadFilter(); eqL.type = 'peaking'; eqL.frequency.value = 1000; eqL.Q.value = 0.7; eqL.gain.value = st.masterEqLrDb || 0;" +
                "        var eqR = st.ctx.createBiquadFilter(); eqR.type = 'peaking'; eqR.frequency.value = 1000; eqR.Q.value = 0.7; eqR.gain.value = st.masterEqLrDb || 0;" +
                "        var merger = st.ctx.createChannelMerger(2);" +
                "        prev.connect(splitter); splitter.connect(eqL, 0); splitter.connect(eqR, 1); eqL.connect(merger, 0, 0); eqR.connect(merger, 0, 1);" +
                "        var mGain = st.ctx.createGain(); mGain.gain.value = dbToLin(st.masterDb);" +
                "        var comp = st.ctx.createDynamicsCompressor(); comp.threshold.value = st.limOn ? st.limThreshDb : 0; comp.knee.value = 3; comp.ratio.value = st.limOn ? 20 : 1; comp.attack.value = 0.003; comp.release.value = 0.08;" +
                "        var an = st.ctx.createAnalyser(); an.fftSize = 256;" +
                "        merger.connect(mGain); mGain.connect(comp); comp.connect(an); an.connect(st.ctx.destination);" +
                "        st.filters = { SUB: fSub, LOW: fLow, MID: fMid, HIGH: fHigh };" +
                "        st.eq32Nodes = eqNodes; st.eqLrL = eqL; st.eqLrR = eqR; st.limiterNode = comp; st.masterGain = mGain;" +
                "        st.analyser = an; st.dataArr = new Uint8Array(an.frequencyBinCount); st.connectedEl = vid; st.audioHooked = true;" +
                "        applyAudioParams();" +
                "      } catch (e) {}" +
                "    }" +

                "    function readSignal(bandIdx){" +
                "      tryHookAudio();" +
                "      var vid = document.querySelector('video, audio');" +
                "      var playing = vid && !vid.paused && !vid.muted && vid.readyState > 2;" +
                "      if (st.analyser && st.dataArr && playing) {" +
                "        st.analyser.getByteFrequencyData(st.dataArr);" +
                "        var start = bandIdx * 10, sum = 0, cnt = 0;" +
                "        for (var k = start; k < start + 10 && k < st.dataArr.length; k++) { sum += st.dataArr[k]; cnt++; }" +
                "        return Math.min(1, (cnt ? (sum / cnt) / 255 : 0) * 1.45);" +
                "      }" +
                "      if (playing) {" +
                "        var t = Date.now() / 140;" +
                "        return Math.max(0.08, Math.min(0.95, 0.42 + 0.32 * Math.sin(t + bandIdx * 1.3) + 0.18 * Math.cos(t * 1.7 - bandIdx)));" +
                "      }" +
                "      return 0.03;" +
                "    }" +

                "    function readEq32Signal(idx){" +
                "      var vid = document.querySelector('video, audio');" +
                "      var playing = vid && !vid.paused && !vid.muted && vid.readyState > 2;" +
                "      if (st.analyser && st.dataArr && playing) {" +
                "        var bin = Math.min(st.dataArr.length - 1, Math.floor((idx / 32) * (st.dataArr.length * 0.85)));" +
                "        return Math.min(1, ((st.dataArr[bin] || 0) / 255) * 1.4);" +
                "      }" +
                "      if (playing) {" +
                "        var t = Date.now() / 130;" +
                "        return Math.max(0.06, Math.min(0.95, 0.38 + 0.32 * Math.sin(t + idx * 0.45) + 0.2 * Math.cos(t * 1.5 - idx * 0.3)));" +
                "      }" +
                "      return 0.02;" +
                "    }" +

                "    function applyLimiterCap(pct){" +
                "      if (!st.limOn) return pct;" +
                "      var cap = Math.max(25, Math.min(98, 100 + (Number(st.limThreshDb) * 3.5)));" +
                "      return pct > cap ? cap : pct;" +
                "    }" +

                "    function setMeter(barEl, clipEl, levelPct){" +
                "      if (!barEl || !clipEl) return;" +
                "      var p = Math.max(0, Math.min(100, Math.round(applyLimiterCap(levelPct))));" +
                "      barEl.style.width = p + '%';" +
                "      if (p >= 92) { barEl.style.background = '#ef4444'; clipEl.style.background = '#ef4444'; clipEl.style.color = '#ffffff'; }" +
                "      else if (p >= 72) { barEl.style.background = '#f59e0b'; clipEl.style.background = '#2a1818'; clipEl.style.color = '#f87171'; }" +
                "      else { barEl.style.background = '#22c55e'; clipEl.style.background = '#2a1818'; clipEl.style.color = '#f87171'; }" +
                "    }" +

                "    function updateLedVu(cells, pct){" +
                "      if (!cells || !cells.length) return;" +
                "      var p = Math.max(0, Math.min(100, applyLimiterCap(pct)));" +
                "      var activeCount = Math.round((p / 100) * cells.length);" +
                "      for (var i = 0; i < cells.length; i++) {" +
                "        var on = i < activeCount;" +
                "        var ratio = i / cells.length;" +
                "        cells[i].style.background = on ? (ratio >= 0.8 ? '#ef4444' : (ratio >= 0.6 ? '#f59e0b' : '#22c55e')) : '#141a23';" +
                "      }" +
                "    }" +

                "    var wrap = document.createElement('div');" +
                "    wrap.id = 'livia-rack-root';" +
                "    wrap.style.cssText = 'position:fixed;left:0;right:0;bottom:0;z-index:2147483647;font-family:sans-serif;color:#f3f4f6;';" +

                "    var drawer = document.createElement('div');" +
                "    drawer.id = 'livia-rack-drawer';" +
                "    drawer.style.cssText = 'display:' + (st.open ? 'block' : 'none') + ';background:#10141a;border-top:2px solid #f5b041;padding:10px;max-height:56vh;overflow-y:auto;';" +

                "    var mRow = document.createElement('div');" +
                "    mRow.style.cssText = 'display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:6px;font-size:11px;font-weight:bold;';" +
                "    var mTxt = document.createElement('span'); mTxt.textContent = 'MASTER: ' + fmtDb(st.masterDb);" +
                "    var mClip = document.createElement('span'); mClip.textContent = 'CLIP'; mClip.style.cssText = 'background:#2a1818;color:#f87171;border:1px solid #ef4444;border-radius:3px;padding:1px 5px;font-size:9px;';" +
                "    var mKnob = createHorizKnobFader({ min:-12, max:12, step:0.5, width:130, knobW:24, knobH:18, accent:'#f5b041', value:st.masterDb, onChange:function(v){ st.masterDb = v; mTxt.textContent = 'MASTER: ' + fmtDb(v); applyAudioParams(); } });" +
                "    mRow.appendChild(mTxt); mRow.appendChild(mKnob.el); mRow.appendChild(mClip); drawer.appendChild(mRow);" +

                "    var mMeterBg = document.createElement('div'); mMeterBg.style.cssText = 'height:7px;background:#090c10;border:1px solid #263040;border-radius:3px;overflow:hidden;margin-bottom:8px;';" +
                "    var mMeterFill = document.createElement('div'); mMeterFill.style.cssText = 'height:100%;width:15%;background:#22c55e;';" +
                "    mMeterBg.appendChild(mMeterFill); drawer.appendChild(mMeterBg);" +

                "    var limBox = document.createElement('div'); limBox.style.cssText = 'background:#161c26;border:1px solid #2b3442;border-radius:5px;padding:6px 8px;margin-bottom:8px;';" +
                "    var limTop = document.createElement('div'); limTop.style.cssText = '
