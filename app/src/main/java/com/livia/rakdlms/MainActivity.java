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
                mainHandler.postDelayed(() -> injectDspScript(view), 500L);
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
                "        masterGain: null, filters: null, eq32Nodes: null, eqLrL: null, eqLrR: null, limiterNode: null, audioHooked: false," +
                "        peakHold: 0" +
                "      };" +
                "    }" +
                "    var st = window.__LIVIA_DSP_STATE__;" +

                "    function fmtDb(v){ var n = Number(v || 0); return (n > 0 ? '+' : '') + n.toFixed(1) + ' dB'; }" +
                "    function fmtHz(f){ return f >= 1000 ? ((f / 1000).toFixed(f % 1000 === 0 ? 0 : 1) + 'k') : String(f); }" +
                "    function dbToLin(db){ return Math.pow(10, Number(db || 0) / 20); }" +

                "    function createVerticalFader(cfg){" +
                "      var minV = cfg.min, maxV = cfg.max, stepV = cfg.step || 0.5;" +
                "      var lenPx = cfg.length || 84, knobH = cfg.knobH || 18, knobW = cfg.knobW || 24;" +
                "      var curVal = Number(cfg.value || 0);" +

                "      var box = document.createElement('div');" +
                "      box.style.cssText = 'position:relative;height:' + lenPx + 'px;width:' + (knobW + 14) + 'px;display:flex;align-items:center;justify-content:center;touch-action:none;user-select:none;';" +

                "      var track = document.createElement('div');" +
                "      track.style.cssText = 'position:relative;width:4px;height:' + (lenPx - 10) + 'px;background:#070a0e;border:1px solid #2b3545;border-radius:2px;';" +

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
                "        var usableH = (lenPx - 10) - knobH;" +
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

                "    function applyAudioParams(){" +
                "      try {" +
                "        if (st.ctx && st.ctx.state === 'suspended') { st.ctx.resume(); }" +
                "        if (!st.ctx) return;" +
                "        var now = st.ctx.currentTime;" +
                "        var tc = 0.012;" +
                "        if (st.masterGain) {" +
                "          var allMuted = st.muted.SUB && st.muted.LOW && st.muted.MID && st.muted.HIGH;" +
                "          var mTarget = allMuted ? 0 : dbToLin(st.masterDb);" +
                "          st.masterGain.gain.setTargetAtTime(mTarget, now, tc);" +
                "        }" +
                "        if (st.filters) {" +
                "          var names = ['SUB','LOW','MID','HIGH'];" +
                "          for (var i = 0; i < names.length; i++) {" +
                "            var k = names[i];" +
                "            if (st.filters[k]) {" +
                "              var gVal = st.muted[k] ? -30 : Number(st.chDb[k] || 0);" +
                "              st.filters[k].gain.setTargetAtTime(gVal, now, tc);" +
                "            }" +
                "          }" +
                "        }" +
                "        if (st.eq32Nodes) {" +
                "          for (var b = 0; b < st.eq32Nodes.length; b++) {" +
                "            if (st.eq32Nodes[b]) {" +
                "              st.eq32Nodes[b].gain.setTargetAtTime(Number(st.eq32Db[b] || 0), now, tc);" +
                "            }" +
                "          }" +
                "        }" +
                "        if (st.eqLrL && st.eqLrR) {" +
                "          var lrVal = Number(st.masterEqLrDb || 0);" +
                "          st.eqLrL.gain.setTargetAtTime(lrVal, now, tc);" +
                "          st.eqLrR.gain.setTargetAtTime(lrVal, now, tc);" +
                "        }" +
                "        if (st.limiterNode) {" +
                "          st.limiterNode.threshold.setTargetAtTime(st.limOn ? Number(st.limThreshDb) : 0.0, now, tc);" +
                "          st.limiterNode.ratio.setTargetAtTime(st.limOn ? 24.0 : 1.0, now, tc);" +
                "          st.limiterNode.attack.setTargetAtTime(st.limOn ? 0.002 : 0.01, now, tc);" +
                "          st.limiterNode.release.setTargetAtTime(st.limOn ? 0.06 : 0.1, now, tc);" +
                "        }" +
                "      } catch (e) {}" +
                "    }" +

                "    function findActiveMedia(){" +
                "      var els = document.querySelectorAll('video, audio');" +
                "      if (!els || !els.length) return null;" +
                "      for (var i = 0; i < els.length; i++) {" +
                "        var el = els[i];" +
                "        if (!el.paused && el.readyState >= 2) return el;" +
                "      }" +
                "      return els[0];" +
                "    }" +

                "    function tryHookAudio(){" +
                "      try {" +
                "        var vid = findActiveMedia();" +
                "        if (!vid) return;" +
                "        if (vid === st.connectedEl && st.audioHooked) { applyAudioParams(); return; }" +
                "        var AudioCtx = window.AudioContext || window.webkitAudioContext;" +
                "        if (!AudioCtx) return;" +
                "        if (!st.ctx) st.ctx = new AudioCtx();" +
                "        if (st.ctx.state === 'suspended') { st.ctx.resume(); }" +
                "        var src = st.ctx.createMediaElementSource(vid);" +
                "        var fSub = st.ctx.createBiquadFilter(); fSub.type = 'lowshelf'; fSub.frequency.value = 85; fSub.gain.value = st.chDb.SUB || 0;" +
                "        var fLow = st.ctx.createBiquadFilter(); fLow.type = 'peaking'; fLow.frequency.value = 220; fLow.Q.value = 1.1; fLow.gain.value = st.chDb.LOW || 0;" +
                "        var fMid = st.ctx.createBiquadFilter(); fMid.type = 'peaking'; fMid.frequency.value = 1350; fMid.Q.value = 1.05; fMid.gain.value = st.chDb.MID || 0;" +
                "        var fHigh = st.ctx.createBiquadFilter(); fHigh.type = 'highshelf'; fHigh.frequency.value = 5500; fHigh.gain.value = st.chDb.HIGH || 0;" +
                "        var prev = fHigh;" +
                "        src.connect(fSub); fSub.connect(fLow); fLow.connect(fMid); fMid.connect(fHigh);" +
                "        var eqNodes = [];" +
                "        for (var i = 0; i < freqs32.length; i++) {" +
                "          var nd = st.ctx.createBiquadFilter();" +
                "          nd.type = (i === 0) ? 'lowshelf' : ((i === freqs32.length - 1) ? 'highshelf' : 'peaking');" +
                "          nd.frequency.value = freqs32[i];" +
                "          nd.Q.value = 4.5;" +
                "          nd.gain.value = st.eq32Db[i] || 0;" +
                "          prev.connect(nd); prev = nd; eqNodes.push(nd);" +
                "        }" +
                "        var splitter = st.ctx.createChannelSplitter(2);" +
                "        var eqL = st.ctx.createBiquadFilter(); eqL.type = 'peaking'; eqL.frequency.value = 1000; eqL.Q.value = 0.65; eqL.gain.value = st.masterEqLrDb || 0;" +
                "        var eqR = st.ctx.createBiquadFilter(); eqR.type = 'peaking'; eqR.frequency.value = 1000; eqR.Q.value = 0.65; eqR.gain.value = st.masterEqLrDb || 0;" +
                "        var merger = st.ctx.createChannelMerger(2);" +
                "        prev.connect(splitter); splitter.connect(eqL, 0); splitter.connect(eqR, 1); eqL.connect(merger, 0, 0); eqR.connect(merger, 0, 1);" +
                "        var mGain = st.ctx.createGain(); mGain.gain.value = dbToLin(st.masterDb);" +
                "        var comp = st.ctx.createDynamicsCompressor();" +
                "        comp.threshold.value = st.limOn ? st.limThreshDb : 0;" +
                "        comp.knee.value = 2; comp.ratio.value = st.limOn ? 24 : 1; comp.attack.value = 0.002; comp.release.value = 0.06;" +
                "        var an = st.ctx.createAnalyser(); an.fftSize = 512; an.smoothingTimeConstant = 0.65;" +
                "        merger.connect(mGain); mGain.connect(comp); comp.connect(an); an.connect(st.ctx.destination);" +
                "        st.filters = { SUB: fSub, LOW: fLow, MID: fMid, HIGH: fHigh };" +
                "        st.eq32Nodes = eqNodes; st.eqLrL = eqL; st.eqLrR = eqR; st.limiterNode = comp; st.masterGain = mGain;" +
                "        st.analyser = an; st.dataArr = new Uint8Array(an.frequencyBinCount); st.connectedEl = vid; st.audioHooked = true;" +
                "        applyAudioParams();" +
                "      } catch (e) {}" +
                "    }" +

                "    function readSignal(bandIdx){" +
                "      tryHookAudio();" +
                "      var vid = findActiveMedia();" +
                "      var playing = vid && !vid.paused && !vid.muted && vid.readyState >= 2;" +
                "      if (st.analyser && st.dataArr && playing) {" +
                "        st.analyser.getByteFrequencyData(st.dataArr);" +
                "        var ranges = [[0, 6], [6, 18], [18, 65], [65, 160]];" +
                "        var rng = ranges[bandIdx] || [6, 40];" +
                "        var sum = 0, cnt = 0;" +
                "        for (var k = rng[0]; k < rng[1] && k < st.dataArr.length; k++) { sum += st.dataArr[k]; cnt++; }" +
                "        return Math.min(1.15, (cnt ? (sum / cnt) / 255 : 0) * 1.6);" +
                "      }" +
                "      if (playing) {" +
                "        var t = Date.now() / 120;" +
                "        return Math.max(0.1, Math.min(0.95, 0.45 + 0.3 * Math.sin(t + bandIdx * 1.35) + 0.18 * Math.cos(t * 1.8 - bandIdx)));" +
                "      }" +
                "      return 0.02;" +
                "    }" +

                "    function readEq32Signal(idx){" +
                "      var vid = findActiveMedia();" +
                "      var playing = vid && !vid.paused && !vid.muted && vid.readyState >= 2;" +
                "      if (st.analyser && st.dataArr && playing) {" +
                "        var bin = Math.min(st.dataArr.length - 1, Math.floor((idx / 32) * (st.dataArr.length * 0.85)));" +
                "        return Math.min(1.15, ((st.dataArr[bin] || 0) / 255) * 1.55);" +
                "      }" +
                "      if (playing) {" +
                "        var t = Date.now() / 115;" +
                "        return Math.max(0.08, Math.min(0.95, 0.4 + 0.32 * Math.sin(t + idx * 0.45) + 0.2 * Math.cos(t * 1.6 - idx * 0.3)));" +
                "      }" +
                "      return 0.02;" +
                "    }" +

                "    function applyLimiterCap(pct){" +
                "      if (!st.limOn) return pct;" +
                "      var cap = Math.max(25, Math.min(97, 100 + (Number(st.limThreshDb) * 3.8)));" +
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

                "    function updateVertVu(cells, pct){" +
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
                "    drawer.style.cssText = 'display:' + (st.open ? 'block' : 'none') + ';background:#10141a;border-top:2px solid #f5b041;padding:10px;max-height:58vh;overflow-y:auto;';" +

                "    var topBusGrid = document.createElement('div');" +
                "    topBusGrid.style.cssText = 'display:grid;grid-template-columns:repeat(3,1fr);gap:6px;margin-bottom:8px;';" +

                "    var mCard = document.createElement('div'); mCard.style.cssText = 'background:#181e27;border:1px solid #2b3442;border-radius:5px;padding:5px;text-align:center;display:flex;flex-direction:column;align-items:center;';" +
                "    var mHdr = document.createElement('div'); mHdr.style.cssText = 'width:100%;display:flex;justify-content:space-between;align-items:center;margin-bottom:2px;';" +
                "    var mLbl = document.createElement('span'); mLbl.textContent = 'MASTER'; mLbl.style.cssText = 'font-size:10px;font-weight:bold;color:#f5b041;';" +
                "    var mClip = document.createElement('span'); mClip.textContent = 'CLIP'; mClip.style.cssText = 'background:#2a1818;color:#f87171;border:1px solid #991b1b;border-radius:2px;padding:0 3px;font-size:8px;font-weight:bold;';" +
                "    mHdr.appendChild(mLbl); mHdr.appendChild(mClip);" +
                "    var mDbTxt = document.createElement('div'); mDbTxt.textContent = fmtDb(st.masterDb); mDbTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:4px;';" +
                "    var mArea = document.createElement('div'); mArea.style.cssText = 'width:100%;height:86px;display:flex;justify-content:center;align-items:center;background:#10151d;border:1px solid #232c3a;border-radius:4px;margin-bottom:5px;';" +
                "    var cfMaster = createVerticalFader({ min:-12, max:12, step:0.5, length:80, knobH:18, knobW:24, value:st.masterDb, onChange:function(v){ st.masterDb = v; mDbTxt.textContent = fmtDb(v); applyAudioParams(); } });" +
                "    mArea.appendChild(cfMaster.el);" +
                "    var mMeterBg = document.createElement('div'); mMeterBg.style.cssText = 'width:100%;height:6px;background:#090c10;border:1px solid #263040;border-radius:2px;overflow:hidden;';" +
                "    var mMeterFill = document.createElement('div'); mMeterFill.style.cssText = 'height:100%;width:15%;background:#22c55e;';" +
                "    mMeterBg.appendChild(mMeterFill); mCard.appendChild(mHdr); mCard.appendChild(mDbTxt); mCard.appendChild(mArea); mCard.appendChild(mMeterBg);" +

                "    var limCard = document.createElement('div'); limCard.style.cssText = 'background:#181e27;border:1px solid #2b3442;border-radius:5px;padding:5px;text-align:center;display:flex;flex-direction:column;align-items:center;';" +
                "    var limLbl = document.createElement('div'); limLbl.style.cssText = 'font-size:10px;font-weight:bold;color:#38bdf8;margin-bottom:2px;';" +
                "    var limDbTxt = document.createElement('div'); limDbTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:4px;';" +
                "    var limArea = document.createElement('div'); limArea.style.cssText = 'width:100%;height:86px;display:flex;justify-content:center;align-items:center;background:#10151d;border:1px solid #232c3a;border-radius:4px;margin-bottom:5px;';" +
                "    var limBtn = document.createElement('button'); limBtn.type = 'button'; limBtn.style.cssText = 'width:100%;color:#fff;border:none;border-radius:3px;padding:3px 0;font-size:10px;font-weight:bold;';" +
                "    function syncLimUi(){ limLbl.textContent = st.limOn ? 'LIMITER' : 'BYPASS'; limDbTxt.textContent = fmtDb(st.limThreshDb); limBtn.textContent = st.limOn ? 'ON' : 'OFF'; limBtn.style.background = st.limOn ? '#16a34a' : '#4b5563'; }" +
                "    var cfLim = createVerticalFader({ min:-18, max:0, step:0.5, length:80, knobH:18, knobW:24, value:st.limThreshDb, onChange:function(v){ st.limThreshDb = v; syncLimUi(); applyAudioParams(); } });" +
                "    limArea.appendChild(cfLim.el);" +
                "    syncLimUi();" +
                "    limBtn.onclick = function(){ st.limOn = !st.limOn; syncLimUi(); applyAudioParams(); };" +
                "    limCard.appendChild(limLbl); limCard.appendChild(limDbTxt); limCard.appendChild(limArea); limCard.appendChild(limBtn);" +

                "    var lrCard = document.createElement('div'); lrCard.style.cssText = 'background:#181e27;border:1px solid #2b3442;border-radius:5px;padding:5px;text-align:center;display:flex;flex-direction:column;align-items:center;';" +
                "    var lrLbl = document.createElement('div'); lrLbl.textContent = 'MASTER EQ LR'; lrLbl.style.cssText = 'font-size:10px;font-weight:bold;color:#f5b041;margin-bottom:2px;';" +
                "    var lrDbTxt = document.createElement('div'); lrDbTxt.textContent = fmtDb(st.masterEqLrDb); lrDbTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:4px;';" +
                "    var lrRow = document.createElement('div'); lrRow.style.cssText = 'width:100%;height:86px;display:flex;justify-content:center;align-items:center;gap:4px;background:#10151d;border:1px solid #232c3a;border-radius:4px;margin-bottom:5px;';" +
                "    var cfLr = createVerticalFader({ min:-12, max:12, step:0.5, length:80, knobH:18, knobW:22, value:st.masterEqLrDb, onChange:function(v){ st.masterEqLrDb = v; lrDbTxt.textContent = fmtDb(v); applyAudioParams(); } });" +
                "    function makeVertVu(tagStr){" +
                "      var colWrap = document.createElement('div'); colWrap.style.cssText = 'display:flex;flex-direction:column;align-items:center;height:78px;';" +
                "      var tEl = document.createElement('span'); tEl.textContent = tagStr; tEl.style.cssText = 'font-size:7px;font-weight:bold;color:#94a3b8;margin-bottom:1px;';" +
                "      var barCol = document.createElement('div'); barCol.style.cssText = 'flex:1;width:6px;display:flex;flex-direction:column-reverse;gap:1px;background:#080b10;padding:1px;border-radius:2px;';" +
                "      var segs = []; for (var s = 0; s < 12; s++) { var led = document.createElement('div'); led.style.cssText = 'flex:1;width:100%;border-radius:1px;background:#141a23;'; barCol.appendChild(led); segs.push(led); }" +
                "      colWrap.appendChild(tEl); colWrap.appendChild(barCol); return { el: colWrap, segs: segs };" +
                "    }" +
                "    var vuL = makeVertVu('L'), vuR = makeVertVu('R');" +
                "    lrRow.appendChild(cfLr.el); lrRow.appendChild(vuL.el); lrRow.appendChild(vuR.el);" +
                "    var lrFoot = document.createElement('div'); lrFoot.textContent = 'L / R VU'; lrFoot.style.cssText = 'font-size:9px;color:#94a3b8;padding:3px 0;';" +
                "    lrCard.appendChild(lrLbl); lrCard.appendChild(lrDbTxt); lrCard.appendChild(lrRow); lrCard.appendChild(lrFoot);" +

                "    topBusGrid.appendChild(mCard); topBusGrid.appendChild(limCard); topBusGrid.appendChild(lrCard);" +
                "    drawer.appendChild(topBusGrid);" +

                "    var chRow = document.createElement('div'); chRow.style.cssText = 'display:grid;grid-template-columns:repeat(4,1fr);gap:6px;margin-bottom:8px;';" +
                "    var chs = ['SUB','LOW','MID','HIGH'], chEls = {};" +
                "    for (var i = 0; i < chs.length; i++) {" +
                "      var name = chs[i];" +
                "      var cBox = document.createElement('div'); cBox.style.cssText = 'background:#181e27;border:1px solid #2b3442;border-radius:5px;padding:5px;text-align:center;display:flex;flex-direction:column;align-items:center;';" +
                "      var hdr = document.createElement('div'); hdr.style.cssText = 'width:100%;display:flex;justify-content:space-between;align-items:center;margin-bottom:2px;';" +
                "      var cLbl = document.createElement('span'); cLbl.textContent = name; cLbl.style.cssText = 'font-size:10px;font-weight:bold;color:#f5b041;';" +
                "      var cClip = document.createElement('span'); cClip.textContent = 'CLIP'; cClip.style.cssText = 'background:#2a1818;color:#f87171;border:1px solid #991b1b;border-radius:2px;padding:0 3px;font-size:8px;font-weight:bold;';" +
                "      hdr.appendChild(cLbl); hdr.appendChild(cClip);" +
                "      var cDbTxt = document.createElement('div'); cDbTxt.textContent = fmtDb(st.chDb[name] || 0); cDbTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:4px;';" +
                "      var faderArea = document.createElement('div'); faderArea.style.cssText = 'width:100%;height:86px;display:flex;justify-content:center;align-items:center;background:#10151d;border:1px solid #232c3a;border-radius:4px;margin-bottom:5px;';" +
                "      var cBtn = document.createElement('button'); cBtn.type = 'button';" +
                "      var isMuted = !!st.muted[name]; cBtn.textContent = isMuted ? 'MUTE' : 'ON'; cBtn.style.cssText = 'width:100%;background:' + (isMuted ? '#dc2626' : '#16a34a') + ';color:#fff;border:none;border-radius:3px;padding:3px 0;font-size:10px;font-weight:bold;';" +
                "      (function(chKey, dbEl, btnRef, areaEl){" +
                "        var cf = createVerticalFader({ min:-12, max:12, step:0.5, length:80, knobH:18, knobW:24, value:st.chDb[chKey] || 0, onChange:function(v){ st.chDb[chKey] = v; dbEl.textContent = fmtDb(v); applyAudioParams(); } });" +
                "        areaEl.appendChild(cf.el);" +
                "        btnRef.onclick = function(){ var nextMute = !st.muted[chKey]; st.muted[chKey] = nextMute; btnRef.textContent = nextMute ? 'MUTE' : 'ON'; btnRef.style.background = nextMute ? '#dc2626' : '#16a34a'; applyAudioParams(); };" +
                "      })(name, cDbTxt, cBtn, faderArea);" +
                "      var meterBg = document.createElement('div'); meterBg.style.cssText = 'width:100%;height:6px;background:#090c10;border:1px solid #263040;border-radius:2px;overflow:hidden;margin-bottom:5px;';" +
                "      var meterFill = document.createElement('div'); meterFill.style.cssText = 'height:100%;width:10%;background:#22c55e;';" +
                "      meterBg.appendChild(meterFill); cBox.appendChild(hdr); cBox.appendChild(cDbTxt); cBox.appendChild(faderArea); cBox.appendChild(meterBg); cBox.appendChild(cBtn); chRow.appendChild(cBox);" +
                "      chEls[name] = { fill: meterFill, clip: cClip };" +
                "    }" +
                "    drawer.appendChild(chRow);" +

                "    var eqBox = document.createElement('div'); eqBox.style.cssText = 'background:#161c26;border:1px solid #2b3442;border-radius:5px;padding:6px 8px;';" +
                "    var eqTop = document.createElement('div'); eqTop.style.cssText = 'display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;';" +
                "    var eqTitle = document.createElement('span'); eqTitle.textContent = 'EQUALIZER 32 CHANNEL + LED VU'; eqTitle.style.cssText = 'font-size:10px;font-weight:bold;color:#f5b041;';" +
                "    var eqScroll = document.createElement('div'); eqScroll.style.cssText = 'display:flex;gap:5px;overflow-x:auto;padding-bottom:4px;';" +
                "    var eqSetters = [], eqLabels = [], eqVuCols = [];" +
                "    for (var b = 0; b < freqs32.length; b++) {" +
                "      (function(idx){" +
                "        var bandCard = document.createElement('div'); bandCard.style.cssText = 'min-width:44px;background:#10151d;border:1px solid #232c3a;border-radius:4px;padding:4px 3px;text-align:center;display:flex;flex-direction:column;align-items:center;';" +
                "        var hzTxt = document.createElement('div'); hzTxt.textContent = fmtHz(freqs32[idx]); hzTxt.style.cssText = 'font-size:8px;font-weight:bold;color:#94a3b8;margin-bottom:2px;';" +
                "        var dbLbl = document.createElement('div'); dbLbl.textContent = (st.eq32Db[idx] || 0).toFixed(0); dbLbl.style.cssText = 'font-size:8px;color:#f5b041;margin-bottom:3px;';" +
                "        var ctrlRow = document.createElement('div'); ctrlRow.style.cssText = 'display:flex;align-items:center;justify-content:center;gap:3px;height:74px;';" +
                "        var cfBand = createVerticalFader({ min:-12, max:12, step:0.5, length:74, knobH:14, knobW:18, value:st.eq32Db[idx] || 0, onChange:function(v){ st.eq32Db[idx] = v; dbLbl.textContent = (v > 0 ? '+' : '') + v.toFixed(0); applyAudioParams(); } });" +
                "        var vuCol = document.createElement('div'); vuCol.style.cssText = 'display:flex;flex-direction:column-reverse;gap:1.5px;width:6px;height:68px;background:#080b10;padding:1.5px;border-radius:2px;border:1px solid #1e2633;';" +
                "        var chSegs = []; for (var s = 0; s < 10; s++) { var led = document.createElement('div'); led.style.cssText = 'flex:1;width:100%;border-radius:1px;background:#141a23;'; vuCol.appendChild(led); chSegs.push(led); }" +
                "        ctrlRow.appendChild(cfBand.el); ctrlRow.appendChild(vuCol); bandCard.appendChild(hzTxt); bandCard.appendChild(dbLbl); bandCard.appendChild(ctrlRow); eqScroll.appendChild(bandCard);" +
                "        eqSetters.push(cfBand.setValue); eqLabels.push(dbLbl); eqVuCols.push(chSegs);" +
                "      })(b);" +
                "    }" +
                "    var flatBtn = document.createElement('button'); flatBtn.type = 'button'; flatBtn.textContent = 'FLAT 32'; flatBtn.style.cssText = 'background:#263040;color:#f3f4f6;border:none;border-radius:3px;padding:2px 6px;font-size:9px;font-weight:bold;';" +
                "    flatBtn.onclick = function(){ for (var k = 0; k < st.eq32Db.length; k++) { st.eq32Db[k] = 0; if (eqSetters[k]) eqSetters[k](0); if (eqLabels[k]) eqLabels[k].textContent = '0'; } applyAudioParams(); };" +
                "    eqTop.appendChild(eqTitle); eqTop.appendChild(flatBtn); eqBox.appendChild(eqTop); eqBox.appendChild(eqScroll); drawer.appendChild(eqBox);" +

                "    var bar = document.createElement('div'); bar.id = 'livia-rak-dlms'; bar.style.cssText = 'display:flex;justify-content:space-between;align-items:center;background:#151920;color:#f5b041;border-top:2px solid #f5b041;padding:7px 10px;font-size:11px;font-weight:bold;';" +
                "    var title = document.createElement('span'); title.textContent = 'LIVIA RAK DLMS';" +
                "    var btn = document.createElement('button'); btn.type = 'button'; btn.textContent = st.open ? 'TUTUP RACK' : 'BUKA RACK'; btn.style.cssText = 'background:#f5b041;color:#111827;border:none;border-radius:4px;padding:4px 9px;font-size:11px;font-weight:bold;';" +
                "    btn.onclick = function(){ st.open = drawer.style.display !== 'block'; drawer.style.display = st.open ? 'block' : 'none'; btn.textContent = st.open ? 'TUTUP RACK' : 'BUKA RACK'; applyAudioParams(); };" +
                "    bar.appendChild(title); bar.appendChild(btn); wrap.appendChild(drawer); wrap.appendChild(bar); root.appendChild(wrap);" +

                "    if (!window.__LIVIA_METER_TIMER__) {" +
                "      window.__LIVIA_METER_TIMER__ = setInterval(function(){" +
                "        var masterScale = dbToLin(st.masterDb) * dbToLin(st.masterEqLrDb * 0.6);" +
                "        var masterSig = (readSignal(0) * 0.35 + readSignal(1) * 0.35 + readSignal(2) * 0.3);" +
                "        var masterPct = masterSig * masterScale * 88;" +
                "        setMeter(mMeterFill, mClip, masterPct);" +
                "        updateVertVu(vuL.segs, masterPct * (0.95 + 0.07 * Math.sin(Date.now() / 105)));" +
                "        updateVertVu(vuR.segs, masterPct * (0.95 + 0.07 * Math.cos(Date.now() / 120)));" +
                "        var weights = [1.3, 1.1, 1.0, 0.92];" +
                "        for (var j = 0; j < chs.length; j++) {" +
                "          var kName = chs[j], ref = chEls[kName];" +
                "          if (!ref) continue;" +
                "          if (st.muted[kName]) { setMeter(ref.fill, ref.clip, 0); }" +
                "          else { setMeter(ref.fill, ref.clip, readSignal(j) * masterScale * dbToLin(st.chDb[kName] || 0) * weights[j] * 88); }" +
                "        }" +
                "        for (var e = 0; e < eqVuCols.length; e++) {" +
                "          updateVertVu(eqVuCols[e], readEq32Signal(e) * masterScale * dbToLin(st.eq32Db[e] || 0) * 88);" +
                "        }" +
                "      }, 75);" +
                "    }" +
                "  } catch (err) {}" +
                "})();";
            view.evaluateJavascript(jsCode, null);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
