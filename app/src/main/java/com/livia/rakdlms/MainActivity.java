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
import org.json.JSONArray;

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
                "    if (!root) return;" +
                "    var freqs32 = [20,25,31.5,40,50,63,80,100,125,160,200,250,315,400,500,630,800,1000,1250,1600,2000,2500,3150,4000,5000,6300,8000,10000,12500,16000,18000,20000];" +
                "    if (!window.__LIVIA_DSP_STATE__) {" +
                "      var eqInit = [];" +
                "      for (var z = 0; z < 32; z++) eqInit.push(0);" +
                "      window.__LIVIA_DSP_STATE__ = {" +
                "        masterDb: 0," +
                "        masterEqLrDb: 0," +
                "        limOn: true," +
                "        limThreshDb: -2.0," +
                "        open: false," +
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
                "      var minV = cfg.min;" +
                "      var maxV = cfg.max;" +
                "      var stepV = cfg.step || 0.5;" +
                "      var heightPx = cfg.height || 82;" +
                "      var knobH = cfg.knobH || 18;" +
                "      var knobW = cfg.knobW || 22;" +
                "      var showScale = !!cfg.showScale;" +
                "      var curVal = Number(cfg.value || 0);" +

                "      var box = document.createElement('div');" +
                "      box.style.cssText = 'position:relative;height:' + heightPx + 'px;width:' + (showScale ? '44px' : (knobW + 10) + 'px') + ';display:flex;align-items:center;justify-content:center;touch-action:none;user-select:none;';" +

                "      if (showScale) {" +
                "        var ticksLeft = document.createElement('div');" +
                "        ticksLeft.style.cssText = 'position:absolute;left:1px;top:6px;bottom:6px;width:12px;display:flex;flex-direction:column;justify-content:space-between;font-size:7px;line-height:1;color:#94a3b8;pointer-events:none;';" +
                "        ticksLeft.innerHTML = '<span>+12</span><span>0</span><span>-12</span>';" +
                "        box.appendChild(ticksLeft);" +
                "      }" +

                "      var track = document.createElement('div');" +
                "      track.style.cssText = 'position:relative;width:4px;height:' + (heightPx - 10) + 'px;background:#070a0e;border:1px solid #2b3545;border-radius:2px;';" +

                "      var zeroLine = document.createElement('div');" +
                "      zeroLine.style.cssText = 'position:absolute;left:-4px;right:-4px;top:50%;height:1px;background:#f5b041;opacity:0.8;pointer-events:none;';" +
                "      track.appendChild(zeroLine);" +

                "      var knob = document.createElement('div');" +
                "      knob.style.cssText = 'position:absolute;left:50%;transform:translateX(-50%);width:' + knobW + 'px;height:' + knobH + 'px;border-radius:3px;background:#6b7280;border:1px solid #1f2937;box-shadow:0 2px 3px #000000;display:flex;align-items:center;justify-content:center;cursor:pointer;pointer-events:none;';" +

                "      var indLine = document.createElement('div');" +
                "      indLine.style.cssText = 'width:82%;height:2px;background:#f8fafc;border-radius:1px;';" +
                "      knob.appendChild(indLine);" +
                "      track.appendChild(knob);" +
                "      box.appendChild(track);" +

                "      function clampStep(v){" +
                "        var c = Math.max(minV, Math.min(maxV, v));" +
                "        var s = Math.round(c / stepV) * stepV;" +
                "        return Math.max(minV, Math.min(maxV, Number(s.toFixed(2))));" +
                "      }" +

                "      function renderPos(v){" +
                "        curVal = clampStep(v);" +
                "        var ratio = (curVal - minV) / (maxV - minV);" +
                "        var usableH = (heightPx - 10) - knobH;" +
                "        var topPx = Math.round((1 - ratio) * usableH);" +
                "        knob.style.top = topPx + 'px';" +
                "      }" +

                "      function setFromClientY(clientY){" +
                "        var rect = track.getBoundingClientRect();" +
                "        var usableH = rect.height - knobH;" +
                "        var relY = clientY - rect.top - (knobH / 2);" +
                "        var clampedY = Math.max(0, Math.min(usableH, relY));" +
                "        var ratio = 1 - (clampedY / (usableH || 1));" +
                "        var raw = minV + ratio * (maxV - minV);" +
                "        var nextVal = clampStep(raw);" +
                "        if (nextVal !== curVal) {" +
                "          renderPos(nextVal);" +
                "          if (typeof cfg.onChange === 'function') cfg.onChange(curVal);" +
                "        }" +
                "      }" +

                "      box.addEventListener('touchstart', function(ev){" +
                "        if (ev.cancelable) ev.preventDefault();" +
                "        if (ev.touches && ev.touches.length) setFromClientY(ev.touches[0].clientY);" +
                "      }, { passive: false });" +

                "      box.addEventListener('touchmove', function(ev){" +
                "        if (ev.cancelable) ev.preventDefault();" +
                "        if (ev.touches && ev.touches.length) setFromClientY(ev.touches[0].clientY);" +
                "      }, { passive: false });" +

                "      box.addEventListener('mousedown', function(ev){" +
                "        ev.preventDefault();" +
                "        setFromClientY(ev.clientY);" +
                "        function onMove(mEv){ setFromClientY(mEv.clientY); }" +
                "        function onUp(){ document.removeEventListener('mousemove', onMove); document.removeEventListener('mouseup', onUp); }" +
                "        document.addEventListener('mousemove', onMove);" +
                "        document.addEventListener('mouseup', onUp);" +
                "      });" +

                "      renderPos(curVal);" +
                "      return { el: box, setValue: renderPos };" +
                "    }" +

                "    function applyAudioParams(){" +
                "      try {" +
                "        if (st.ctx && st.ctx.state === 'suspended') { st.ctx.resume(); }" +
                "        if (st.masterGain && st.ctx) {" +
                "          var anySoloActive = !(st.muted.SUB && st.muted.LOW && st.muted.MID && st.muted.HIGH);" +
                "          var mVal = anySoloActive ? dbToLin(st.masterDb) : 0;" +
                "          st.masterGain.gain.setTargetAtTime(mVal, st.ctx.currentTime, 0.02);" +
                "        }" +
                "        if (st.filters && st.ctx) {" +
                "          var names = ['SUB','LOW','MID','HIGH'];" +
                "          for (var i = 0; i < names.length; i++) {" +
                "            var k = names[i];" +
                "            if (st.filters[k]) {" +
                "              var targetGain = st.muted[k] ? (k === 'SUB' ? -24 : -36) : (st.chDb[k] || 0);" +
                "              st.filters[k].gain.setTargetAtTime(targetGain, st.ctx.currentTime, 0.02);" +
                "            }" +
                "          }" +
                "        }" +
                "        if (st.eq32Nodes && st.ctx) {" +
                "          for (var b = 0; b < st.eq32Nodes.length; b++) {" +
                "            if (st.eq32Nodes[b]) {" +
                "              st.eq32Nodes[b].gain.setTargetAtTime(st.eq32Db[b] || 0, st.ctx.currentTime, 0.02);" +
                "            }" +
                "          }" +
                "        }" +
                "        if (st.eqLrL && st.eqLrR && st.ctx) {" +
                "          st.eqLrL.gain.setTargetAtTime(st.masterEqLrDb || 0, st.ctx.currentTime, 0.02);" +
                "          st.eqLrR.gain.setTargetAtTime(st.masterEqLrDb || 0, st.ctx.currentTime, 0.02);" +
                "        }" +
                "        if (st.limiterNode && st.ctx) {" +
                "          var thr = st.limOn ? Number(st.limThreshDb) : 0.0;" +
                "          var ratio = st.limOn ? 20.0 : 1.0;" +
                "          st.limiterNode.threshold.setTargetAtTime(thr, st.ctx.currentTime, 0.02);" +
                "          st.limiterNode.ratio.setTargetAtTime(ratio, st.ctx.currentTime, 0.02);" +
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
                "          var nd = st.ctx.createBiquadFilter();" +
                "          nd.type = 'peaking';" +
                "          nd.frequency.value = freqs32[i];" +
                "          nd.Q.value = 4.2;" +
                "          nd.gain.value = st.eq32Db[i] || 0;" +
                "          prev.connect(nd);" +
                "          prev = nd;" +
                "          eqNodes.push(nd);" +
                "        }" +

                "        var splitter = st.ctx.createChannelSplitter(2);" +
                "        var eqL = st.ctx.createBiquadFilter(); eqL.type = 'peaking'; eqL.frequency.value = 1000; eqL.Q.value = 0.7; eqL.gain.value = st.masterEqLrDb || 0;" +
                "        var eqR = st.ctx.createBiquadFilter(); eqR.type = 'peaking'; eqR.frequency.value = 1000; eqR.Q.value = 0.7; eqR.gain.value = st.masterEqLrDb || 0;" +
                "        var merger = st.ctx.createChannelMerger(2);" +

                "        prev.connect(splitter);" +
                "        splitter.connect(eqL, 0);" +
                "        splitter.connect(eqR, 1);" +
                "        eqL.connect(merger, 0, 0);" +
                "        eqR.connect(merger, 0, 1);" +

                "        var mGain = st.ctx.createGain(); mGain.gain.value = dbToLin(st.masterDb);" +
                "        var comp = st.ctx.createDynamicsCompressor();" +
                "        comp.threshold.value = st.limOn ? st.limThreshDb : 0;" +
                "        comp.knee.value = 3;" +
                "        comp.ratio.value = st.limOn ? 20 : 1;" +
                "        comp.attack.value = 0.003;" +
                "        comp.release.value = 0.08;" +

                "        var an = st.ctx.createAnalyser(); an.fftSize = 256;" +

                "        merger.connect(mGain);" +
                "        mGain.connect(comp);" +
                "        comp.connect(an);" +
                "        an.connect(st.ctx.destination);" +

                "        st.filters = { SUB: fSub, LOW: fLow, MID: fMid, HIGH: fHigh };" +
                "        st.eq32Nodes = eqNodes;" +
                "        st.eqLrL = eqL;" +
                "        st.eqLrR = eqR;" +
                "        st.limiterNode = comp;" +
                "        st.masterGain = mGain;" +
                "        st.analyser = an;" +
                "        st.dataArr = new Uint8Array(an.frequencyBinCount);" +
                "        st.connectedEl = vid;" +
                "        st.audioHooked = true;" +
                "        applyAudioParams();" +
                "      } catch (e) {}" +
                "    }" +

                "    function readSignal(bandIdx){" +
                "      tryHookAudio();" +
                "      var vid = document.querySelector('video, audio');" +
                "      var playing = vid && !vid.paused && !vid.muted && vid.readyState > 2;" +
                "      if (st.analyser && st.dataArr && playing) {" +
                "        st.analyser.getByteFrequencyData(st.dataArr);" +
                "        var start = bandIdx * 10;" +
                "        var sum = 0, cnt = 0;" +
                "        for (var k = start; k < start + 10 && k < st.dataArr.length; k++) { sum += st.dataArr[k]; cnt++; }" +
                "        var avg = cnt ? (sum / cnt) / 255 : 0;" +
                "        return Math.min(1, avg * 1.45);" +
                "      }" +
                "      if (playing) {" +
                "        var t = Date.now() / 140;" +
                "        var w = 0.42 + 0.32 * Math.sin(t + bandIdx * 1.3) + 0.18 * Math.cos(t * 1.7 - bandIdx);" +
                "        return Math.max(0.08, Math.min(0.95, w));" +
                "      }" +
                "      return 0.03;" +
                "    }" +

                "    function readEq32Signal(idx){" +
                "      var vid = document.querySelector('video, audio');" +
                "      var playing = vid && !vid.paused && !vid.muted && vid.readyState > 2;" +
                "      if (st.analyser && st.dataArr && playing) {" +
                "        var bin = Math.min(st.dataArr.length - 1, Math.floor((idx / 32) * (st.dataArr.length * 0.85)));" +
                "        var v = (st.dataArr[bin] || 0) / 255;" +
                "        return Math.min(1, v * 1.4);" +
                "      }" +
                "      if (playing) {" +
                "        var t = Date.now() / 130;" +
                "        var w = 0.38 + 0.32 * Math.sin(t + idx * 0.45) + 0.2 * Math.cos(t * 1.5 - idx * 0.3);" +
                "        return Math.max(0.06, Math.min(0.95, w));" +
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
                "      if (p >= 92) {" +
                "        barEl.style.background = '#ef4444';" +
                "        clipEl.style.background = '#ef4444';" +
                "        clipEl.style.color = '#ffffff';" +
                "      } else if (p >= 72) {" +
                "        barEl.style.background = '#f59e0b';" +
                "        clipEl.style.background = '#2a1818';" +
                "        clipEl.style.color = '#f87171';" +
                "      } else {" +
                "        barEl.style.background = '#22c55e';" +
                "        clipEl.style.background = '#2a1818';" +
                "        clipEl.style.color = '#f87171';" +
                "      }" +
                "    }" +

                "    function updateLedVu(cells, pct){" +
                "      if (!cells || !cells.length) return;" +
                "      var p = Math.max(0, Math.min(100, applyLimiterCap(pct)));" +
                "      var activeCount = Math.round((p / 100) * cells.length);" +
                "      for (var i = 0; i < cells.length; i++) {" +
                "        var on = i < activeCount;" +
                "        var ratio = i / cells.length;" +
                "        var colorOn = ratio >= 0.8 ? '#ef4444' : (ratio >= 0.6 ? '#f59e0b' : '#22c55e');" +
                "        cells[i].style.background = on ? colorOn : '#141a23';" +
                "      }" +
                "    }" +

                "    if (!document.getElementById('livia-rack-root')) {" +
                "      var wrap = document.createElement('div');" +
                "      wrap.id = 'livia-rack-root';" +
                "      wrap.style.cssText = 'position:fixed;left:0;right:0;bottom:0;z-index:2147483647;font-family:sans-serif;color:#f3f4f6;';" +

                "      var drawer = document.createElement('div');" +
                "      drawer.id = 'livia-rack-drawer';" +
                "      drawer.style.cssText = 'display:' + (st.open ? 'block' : 'none') + ';background:#10141a;border-top:2px solid #f5b041;padding:10px;max-height:56vh;overflow-y:auto;';" +

                "      var mRow = document.createElement('div');" +
                "      mRow.style.cssText = 'display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:6px;font-size:11px;font-weight:bold;';" +
                "      var mTxt = document.createElement('span');" +
                "      mTxt.textContent = 'MASTER: ' + fmtDb(st.masterDb);" +
                "      var mClip = document.createElement('span');" +
                "      mClip.textContent = 'CLIP';" +
                "      mClip.style.cssText = 'background:#2a1818;color:#f87171;border:1px solid #ef4444;border-radius:3px;padding:1px 5px;font-size:9px;';" +
                "      var mSl = document.createElement('input');" +
                "      mSl.type = 'range'; mSl.min = '-12'; mSl.max = '12'; mSl.step = '0.5'; mSl.value = String(st.masterDb);" +
                "      mSl.style.cssText = 'flex:1;accent-color:#f5b041;';" +
                "      mSl.oninput = function(){" +
                "        var v = parseFloat(mSl.value) || 0;" +
                "        st.masterDb = v;" +
                "        mTxt.textContent = 'MASTER: ' + fmtDb(v);" +
                "        applyAudioParams();" +
                "      };" +
                "      mRow.appendChild(mTxt); mRow.appendChild(mSl); mRow.appendChild(mClip);" +
                "      drawer.appendChild(mRow);" +

                "      var mMeterBg = document.createElement('div');" +
                "      mMeterBg.style.cssText = 'height:7px;background:#090c10;border:1px solid #263040;border-radius:3px;overflow:hidden;margin-bottom:8px;';" +
                "      var mMeterFill = document.createElement('div');" +
                "      mMeterFill.style.cssText = 'height:100%;width:15%;background:#22c55e;transition:width 70ms linear;';" +
                "      mMeterBg.appendChild(mMeterFill);" +
                "      drawer.appendChild(mMeterBg);" +

                "      var limBox = document.createElement('div');" +
                "      limBox.style.cssText = 'background:#161c26;border:1px solid #2b3442;border-radius:5px;padding:6px 8px;margin-bottom:8px;';" +
                "      var limTop = document.createElement('div');" +
                "      limTop.style.cssText = 'display:flex;justify-content:space-between;align-items:center;gap:6px;margin-bottom:4px;font-size:10px;font-weight:bold;';" +
                "      var limLbl = document.createElement('span');" +
                "      limLbl.textContent = 'LIMITER THR: ' + fmtDb(st.limThreshDb);" +
                "      limLbl.style.color = '#38bdf8';" +
                "      var limBtn = document.createElement('button');" +
                "      limBtn.type = 'button';" +
                "      function syncLimUi(){" +
                "        limBtn.textContent = st.limOn ? 'LIMITER ON' : 'BYPASS';" +
                "        limBtn.style.background = st.limOn ? '#16a34a' : '#4b5563';" +
                "        limBtn.style.color = '#ffffff';" +
                "        limLbl.textContent = (st.limOn ? 'LIMITER THR: ' : 'BYPASS THR: ') + fmtDb(st.limThreshDb);" +
                "      }" +
                "      limBtn.style.cssText = 'border:none;border-radius:3px;padding:3px 7px;font-size:9px;font-weight:bold;cursor:pointer;';" +
                "      syncLimUi();" +
                "      limBtn.onclick = function(){" +
                "        st.limOn = !st.limOn;" +
                "        syncLimUi();" +
                "        applyAudioParams();" +
                "      };" +
                "      var limSl = document.createElement('input');" +
                "      limSl.type = 'range'; limSl.min = '-18'; limSl.max = '0'; limSl.step = '0.5'; limSl.value = String(st.limThreshDb);" +
                "      limSl.style.cssText = 'width:100%;accent-color:#38bdf8;';" +
                "      limSl.oninput = function(){" +
                "        st.limThreshDb = parseFloat(limSl.value) || 0;" +
                "        syncLimUi();" +
                "        applyAudioParams();" +
                "      };" +
                "      limTop.appendChild(limLbl); limTop.appendChild(limBtn);" +
                "      limBox.appendChild(limTop); limBox.appendChild(limSl);" +
                "      drawer.appendChild(limBox);" +

                "      var chRow = document.createElement('div');" +
                "      chRow.style.cssText = 'display:grid;grid-template-columns:repeat(4,1fr);gap:6px;margin-bottom:8px;';" +
                "      var chs = ['SUB','LOW','MID','HIGH'];" +
                "      var chEls = {};" +
                "      for (var i = 0; i < chs.length; i++) {" +
                "        var name = chs[i];" +
                "        var cBox = document.createElement('div');" +
                "        cBox.style.cssText = 'background:#181e27;border:1px solid #2b3442;border-radius:5px;padding:5px;text-align:center;display:flex;flex-direction:column;align-items:center;';" +

                "        var hdr = document.createElement('div');" +
                "        hdr.style.cssText = 'width:100%;display:flex;justify-content:space-between;align-items:center;margin-bottom:2px;';" +
                "        var cLbl = document.createElement('span');" +
                "        cLbl.textContent = name;" +
                "        cLbl.style.cssText = 'font-size:10px;font-weight:bold;color:#f5b041;';" +
                "        var cClip = document.createElement('span');" +
                "        cClip.textContent = 'CLIP';" +
                "        cClip.style.cssText = 'background:#2a1818;color:#f87171;border:1px solid #991b1b;border-radius:2px;padding:0 3px;font-size:8px;font-weight:bold;';" +
                "        hdr.appendChild(cLbl); hdr.appendChild(cClip);" +

                "        var cDbTxt = document.createElement('div');" +
                "        cDbTxt.textContent = fmtDb(st.chDb[name] || 0);" +
                "        cDbTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:4px;';" +

                "        var faderArea = document.createElement('div');" +
                "        faderArea.style.cssText = 'width:100%;height:92px;display:flex;justify-content:center;align-items:center;background:#10151d;border:1px solid #232c3a;border-radius:4px;margin-bottom:5px;padding:2px 0;box-sizing:border-box;';" +

                "        var cBtn = document.createElement('button');" +
                "        cBtn.type = 'button';" +
                "        var isMuted = !!st.muted[name];" +
                "        cBtn.textContent = isMuted ? 'MUTE' : 'ON';" +
                "        cBtn.style.cssText = 'width:100%;background:' + (isMuted ? '#dc2626' : '#16a34a') + ';color:#fff;border:none;border-radius:3px;padding:3px 0;font-size:10px;font-weight:bold;';" +

                "        (function(chKey, dbEl, btnRef, areaEl){" +
                "          var cf = createConsoleFader({" +
                "            min: -12, max: 12, step: 0.5, height: 86, knobH: 18, knobW: 24, showScale: true," +
                "            value: st.chDb[chKey] || 0," +
                "            onChange: function(v){" +
                "              st.chDb[chKey] = v;" +
                "              dbEl.textContent = fmtDb(v);" +
                "              applyAudioParams();" +
                "            }" +
                "          });" +
                "          areaEl.appendChild(cf.el);" +
                "          btnRef.onclick = function(){" +
                "            var nextMute = !st.muted[chKey];" +
                "            st.muted[chKey] = nextMute;" +
                "            btnRef.textContent = nextMute ? 'MUTE' : 'ON';" +
                "            btnRef.style.background = nextMute ? '#dc2626' : '#16a34a';" +
                "            applyAudioParams();" +
                "          };" +
                "        })(name, cDbTxt, cBtn, faderArea);" +

                "        var meterBg = document.createElement('div');" +
                "        meterBg.style.cssText = 'width:100%;height:6px;background:#090c10;border:1px solid #263040;border-radius:2px;overflow:hidden;margin-bottom:5px;';" +
                "        var meterFill = document.createElement('div');" +
                "        meterFill.style.cssText = 'height:100%;width:10%;background:#22c55e;transition:width 70ms linear;';" +
                "        meterBg.appendChild(meterFill);" +

                "        cBox.appendChild(hdr);" +
                "        cBox.appendChild(cDbTxt);" +
                "        cBox.appendChild(faderArea);" +
                "        cBox.appendChild(meterBg);" +
                "        cBox.appendChild(cBtn);" +
                "        chRow.appendChild(cBox);" +
                "        chEls[name] = { fill: meterFill, clip: cClip };" +
                "      }" +
                "      drawer.appendChild(chRow);" +

                "      var lrBox = document.createElement('div');" +
                "      lrBox.style.cssText = 'background:#161c26;border:1px solid #2b3442;border-radius:5px;padding:6px 8px;margin-bottom:8px;';" +
                "      var lrHead = document.createElement('div');" +
                "      lrHead.style.cssText = 'display:flex;justify-content:space-between;align-items:center;font-size:10px;font-weight:bold;margin-bottom:4px;';" +
                "      var lrTitle = document.createElement('span');" +
                "      lrTitle.textContent = 'MASTER EQ LR';" +
                "      lrTitle.style.color = '#f5b041';" +
                "      var lrVal = document.createElement('span');" +
                "      lrVal.textContent = fmtDb(st.masterEqLrDb);" +
                "      lrVal.style.color = '#e2e8f0';" +
                "      lrHead.appendChild(lrTitle); lrHead.appendChild(lrVal);" +

                "      var lrSl = document.createElement('input');" +
                "      lrSl.type = 'range'; lrSl.min = '-12'; lrSl.max = '12'; lrSl.step = '0.5'; lrSl.value = String(st.masterEqLrDb);" +
                "      lrSl.style.cssText = 'width:100%;accent-color:#f5b041;margin-bottom:6px;';" +
                "      lrSl.oninput = function(){" +
                "        st.masterEqLrDb = parseFloat(lrSl.value) || 0;" +
                "        lrVal.textContent = fmtDb(st.masterEqLrDb);" +
                "        applyAudioParams();" +
                "      };" +

                "      function makeLedRow(labelStr){" +
                "        var row = document.createElement('div');" +
                "        row.style.cssText = 'display:flex;align-items:center;gap:5px;margin-bottom:3px;';" +
                "        var tag = document.createElement('span');" +
                "        tag.textContent = labelStr;" +
                "        tag.style.cssText = 'width:12px;font-size:9px;font-weight:bold;color:#94a3b8;';" +
                "        var strip = document.createElement('div');" +
                "        strip.style.cssText = 'flex:1;display:grid;grid-template-columns:repeat(16,1fr);gap:2px;background:#090c10;padding:3px;border-radius:3px;border:1px solid #222b38;';" +
                "        var segs = [];" +
                "        for (var s = 0; s < 16; s++) {" +
                "          var cell = document.createElement('div');" +
                "          cell.style.cssText = 'height:6px;border-radius:1px;background:#141a23;transition:background 60ms linear;';" +
                "          strip.appendChild(cell);" +
                "          segs.push(cell);" +
                "        }" +
                "        row.appendChild(tag); row.appendChild(strip);" +
                "        return { row: row, segs: segs };" +
                "      }" +
                "      var vuL = makeLedRow('L');" +
                "      var vuR = makeLedRow('R');" +
                "      lrBox.appendChild(lrHead); lrBox.appendChild(lrSl); lrBox.appendChild(vuL.row); lrBox.appendChild(vuR.row);" +
                "      drawer.appendChild(lrBox);" +

                "      var eqBox = document.createElement('div');" +
                "      eqBox.style.cssText = 'background:#161c26;border:1px solid #2b3442;border-radius:5px;padding:6px 8px;';" +
                "      var eqTop = document.createElement('div');" +
                "      eqTop.style.cssText = 'display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;';" +
                "      var eqTitle = document.createElement('span');" +
                "      eqTitle.textContent = 'EQUALIZER 32 CHANNEL + LED VU';" +
                "      eqTitle.style.cssText = 'font-size:10px;font-weight:bold;color:#f5b041;';" +
                "      var eqScroll = document.createElement('div');" +
                "      eqScroll.style.cssText = 'display:flex;gap:5px;overflow-x:auto;padding-bottom:4px;-webkit-overflow-scrolling:touch;';" +

                "      var eqSetters = [];" +
                "      var eqLabels = [];" +
                "      var eqVuCols = [];" +
                "      for (var b = 0; b < freqs32.length; b++) {" +
                "        (function(idx){" +
                "          var bandCard = document.createElement('div');" +
                "          bandCard.style.cssText = 'min-width:44px;background:#10151d;border:1px solid #232c3a;border-radius:4px;padding:4px 3px;text-align:center;display:flex;flex-direction:column;align-items:center;';" +
                "          var hzTxt = document.createElement('div');" +
                "          hzTxt.textContent = fmtHz(freqs32[idx]);" +
                "          hzTxt.style.cssText = 'font-size:8px;font-weight:bold;color:#94a3b8;margin-bottom:2px;';" +
                "          var dbLbl = document.createElement('div');" +
                "          dbLbl.textContent = (st.eq32Db[idx] || 0).toFixed(0);" +
                "          dbLbl.style.cssText = 'font-size:8px;color:#f5b041;margin-bottom:3px;';" +

                "          var ctrlRow = document.createElement('div');" +
                "          ctrlRow.style.cssText = 'display:flex;align-items:center;justify-content:center;gap:3px;height:74px;';" +

                "          var cfBand = createConsoleFader({" +
                "            min: -12, max: 12, step: 0.5, height: 74, knobH: 14, knobW: 18, showScale: false," +
                "            value: st.eq32Db[idx] || 0," +
                "            onChange: function(v){" +
                "              st.eq32Db[idx] = v;" +
                "              dbLbl.textContent = (v > 0 ? '+' : '') + v.toFixed(0);" +
                "              applyAudioParams();" +
                "            }" +
                "          });" +

                "          var vuCol = document.createElement('div');" +
                "          vuCol.style.cssText = 'display:flex;flex-direction:column-reverse;gap:1.5px;width:6px;height:68px;background:#080b10;padding:1.5px;border-radius:2px;border:1px solid #1e2633;';" +
                "          var chSegs = [];" +
                "          for (var s = 0; s < 10; s++) {" +
                "            var led = document.createElement('div');" +
                "            led.style.cssText = 'flex:1;width:100%;border-radius:1px;background:#141a23;transition:background 60ms linear;';" +
                "            vuCol.appendChild(led);" +
                "            chSegs.push(led);" +
                "          }" +

                "          ctrlRow.appendChild(cfBand.el);" +
                "          ctrlRow.appendChild(vuCol);" +
                "          bandCard.appendChild(hzTxt); bandCard.appendChild(dbLbl); bandCard.appendChild(ctrlRow);" +
                "          eqScroll.appendChild(bandCard);" +
                "          eqSetters.push(cfBand.setValue);" +
                "          eqLabels.push(dbLbl);" +
                "          eqVuCols.push(chSegs);" +
                "        })(b);" +
                "      }" +

                "      var flatBtn = document.createElement('button');" +
                "      flatBtn.type = 'button';" +
                "      flatBtn.textContent = 'FLAT 32';" +
                "      flatBtn.style.cssText = 'background:#263040;color:#f3f4f6;border:none;border-radius:3px;padding:2px 6px;font-size:9px;font-weight:bold;cursor:pointer;';" +
                "      flatBtn.onclick = function(){" +
                "        for (var k = 0; k < st.eq32Db.length; k++) {" +
                "          st.eq32Db[k] = 0;" +
                "          if (eqSetters[k]) eqSetters[k](0);" +
                "          if (eqLabels[k]) eqLabels[k].textContent = '0';" +
                "        }" +
                "        applyAudioParams();" +
                "      };" +

                "      eqTop.appendChild(eqTitle); eqTop.appendChild(flatBtn);" +
                "      eqBox.appendChild(eqTop); eqBox.appendChild(eqScroll);" +
                "      drawer.appendChild(eqBox);" +

                "      var bar = document.createElement('div');" +
                "      bar.id = 'livia-rak-dlms';" +
                "      bar.style.cssText = 'display:flex;justify-content:space-between;align-items:center;background:#151920;color:#f5b041;border-top:2px solid #f5b041;padding:7px 10px;font-size:11px;font-weight:bold;';" +
                "      var title = document.createElement('span');" +
                "      title.textContent = 'LIVIA RAK DLMS';" +
                "      var btn = document.createElement('button');" +
                "      btn.type = 'button';" +
                "      btn.textContent = st.open ? 'TUTUP RACK' : 'BUKA RACK';" +
                "      btn.style.cssText = 'background:#f5b041;color:#111827;border:none;border-radius:4px;padding:4px 9px;font-size:11px;font-weight:bold;';" +
                "      btn.onclick = function(){" +
                "        st.open = drawer.style.display !== 'block';" +
                "        drawer.style.display = st.open ? 'block' : 'none';" +
                "        btn.textContent = st.open ? 'TUTUP RACK' : 'BUKA RACK';" +
                "      };" +
                "      bar.appendChild(title); bar.appendChild(btn);" +

                "      wrap.appendChild(drawer); wrap.appendChild(bar);" +
                "      root.appendChild(wrap);" +

                "      if (!window.__LIVIA_METER_TIMER__) {" +
                "        window.__LIVIA_METER_TIMER__ = setInterval(function(){" +
                "          var masterScale = dbToLin(st.masterDb) * dbToLin(st.masterEqLrDb * 0.5);" +
                "          var baseSig = readSignal(1);" +
                "          var masterPct = baseSig * masterScale * 85;" +
                "          setMeter(mMeterFill, mClip, masterPct);" +
                "          updateLedVu(vuL.segs, masterPct * (0.94 + 0.08 * Math.sin(Date.now() / 110)));" +
                "          updateLedVu(vuR.segs, masterPct * (0.94 + 0.08 * Math.cos(Date.now() / 125)));" +
                "          var weights = [1.25, 1.05, 1.0, 0.9];" +
                "          for (var j = 0; j < chs.length; j++) {" +
                "            var kName = chs[j];" +
                "            var ref = chEls[kName];" +
                "            if (!ref) continue;" +
                "            if (st.muted[kName]) {" +
                "              setMeter(ref.fill, ref.clip, 0);" +
                "            } else {" +
                "              var chScale = dbToLin(st.chDb[kName] || 0);" +
                "              var chLvl = readSignal(j) * masterScale * chScale * weights[j] * 85;" +
                "              setMeter(ref.fill, ref.clip, chLvl);" +
                "            }" +
                "          }" +
                "          for (var e = 0; e < eqVuCols.length; e++) {" +
                "            var bandScale = dbToLin(st.eq32Db[e] || 0);" +
                "            var bandPct = readEq32Signal(e) * masterScale * bandScale * 85;" +
                "            updateLedVu(eqVuCols[e], bandPct);" +
                "          }" +
                "        }, 85);" +
                "      }" +
                "    }" +
                "  } catch (err) {}" +
                "})();";

            JSONArray arr = new JSONArray();
            arr.put(jsCode);
            view.evaluateJavascript("(function(){ try { (0, eval)(" + arr.toString() + "[0]); } catch(e) {} })();", null);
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
