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
                "    var ways6 = ['SUB1','SUB2','LOW','LMID','HMID','HIGH'];" +
                "    var defHz = { SUB1:55, SUB2:95, LOW:180, LMID:650, HMID:2800, HIGH:8000 };" +
                "    var hzOpts = {" +
                "      SUB1:[40,55,70]," +
                "      SUB2:[80,95,120]," +
                "      LOW:[150,180,240]," +
                "      LMID:[450,650,900]," +
                "      HMID:[2000,2800,4000]," +
                "      HIGH:[6000,8000,11000]" +
                "    };" +
                "    var freqs32 = [20,25,31.5,40,50,63,80,100,125,160,200,250,315,400,500,630,800,1000,1250,1600,2000,2500,3150,4000,5000,6300,8000,10000,12500,16000,18000,20000];" +
                "    var smoothEq32 = [0,0,0,0.5,1,1,0.5,0.5,1,1,0,-1,-1.5,-1,0,0.5,1,1,1.5,1.5,1,1.5,2,2,1.5,1.5,2,1.5,1,0.5,0,-0.5];" +
                "    var eqInit = smoothEq32.slice();" +
                "    if (!window.__LIVIA_DSP_STATE__) {" +
                "      window.__LIVIA_DSP_STATE__ = {" +
                "        gainDb: 0, masterDb: 0, masterEqLrDb: 0, limOn: true, limThreshDb: -3.5, open: false," +
                "        efxOn: true, echoPct: 12, widePct: 18," +
                "        bbeOn: true, loContourPct: 35, processPct: 35," +
                "        muted: { SUB1:false, SUB2:false, LOW:false, LMID:false, HMID:false, HIGH:false }," +
                "        chDb: { SUB1:0, SUB2:0, LOW:0, LMID:0, HMID:0, HIGH:0 }," +
                "        xoverHz: { SUB1:55, SUB2:95, LOW:180, LMID:650, HMID:2800, HIGH:8000 }," +
                "        eq32Db: eqInit," +
                "        analyser: null, dataArr: null, connectedEl: null, ctx: null," +
                "        inputGain: null, masterGain: null, filters: null, eq32Nodes: null, eqLrL: null, eqLrR: null, limiterNode: null," +
                "        echoWet: null, echoFb: null, echoDelay: null, wideWetL: null, wideWetR: null, wideDelayL: null, wideDelayR: null," +
                "        bbeLoShelf: null, bbeLoDelay: null, bbeLoWet: null, bbeHiShelf: null, bbeMidClarity: null," +
                "        audioHooked: false" +
                "      };" +
                "    }" +
                "    var st = window.__LIVIA_DSP_STATE__;" +
                "    if (typeof st.efxOn !== 'boolean') st.efxOn = true;" +
                "    if (typeof st.echoPct !== 'number') st.echoPct = 12;" +
                "    if (typeof st.widePct !== 'number') st.widePct = 18;" +
                "    if (typeof st.bbeOn !== 'boolean') st.bbeOn = true;" +
                "    if (typeof st.loContourPct !== 'number') st.loContourPct = 35;" +
                "    if (typeof st.processPct !== 'number') st.processPct = 35;" +

                "    function fmtDb(v){ var n = Number(v || 0); return (n > 0 ? '+' : '') + n.toFixed(1) + ' dB'; }" +
                "    function fmtHz(f){ return f >= 1000 ? ((f / 1000).toFixed(f % 1000 === 0 ? 0 : 1) + 'k') : String(f); }" +
                "    function dbToLin(db){ return Math.pow(10, Number(db || 0) / 20); }" +
                "    function softGainToLin(db){" +
                "      var n = Number(db || 0);" +
                "      if (n <= -23.5) return 0.002;" +
                "      if (n <= 0) return Math.pow(10, n / 20);" +
                "      return Math.pow(10, (n * 0.78) / 20);" +
                "    }" +

                "    function createVerticalFader(cfg){" +
                "      var minV = cfg.min, maxV = cfg.max, stepV = cfg.step || 0.5;" +
                "      var lenPx = cfg.length || 84, knobH = cfg.knobH || 18, knobW = cfg.knobW || 24;" +
                "      var curVal = Number(cfg.value || 0);" +

                "      var box = document.createElement('div');" +
                "      box.style.cssText = 'position:relative;height:' + lenPx + 'px;width:' + (knobW + 10) + 'px;display:flex;align-items:center;justify-content:center;touch-action:none;user-select:none;';" +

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

                "    function makeVertVuCol(count, heightPx, widthPx){" +
                "      var col = document.createElement('div');" +
                "      col.style.cssText = 'display:flex;flex-direction:column-reverse;gap:1.5px;width:' + (widthPx || 6) + 'px;height:' + (heightPx || 74) + 'px;background:#080b10;padding:1.5px;border-radius:2px;border:1px solid #1e2633;box-sizing:border-box;';" +
                "      var segs = [];" +
                "      for (var s = 0; s < count; s++) {" +
                "        var led = document.createElement('div');" +
                "        led.style.cssText = 'flex:1;width:100%;border-radius:1px;background:#141a23;';" +
                "        col.appendChild(led); segs.push(led);" +
                "      }" +
                "      return { el: col, segs: segs };" +
                "    }" +

                "    function applyAudioParams(){" +
                "      try {" +
                "        if (st.ctx && st.ctx.state === 'suspended') { st.ctx.resume(); }" +
                "        if (!st.ctx) return;" +
                "        var now = st.ctx.currentTime;" +
                "        var tcFast = 0.008, tc = 0.016;" +
                "        if (st.inputGain) st.inputGain.gain.setTargetAtTime(softGainToLin(st.gainDb), now, tcFast);" +
                "        if (st.masterGain) {" +
                "          var allMuted = true;" +
                "          for (var m = 0; m < ways6.length; m++) { if (!st.muted[ways6[m]]) { allMuted = false; break; } }" +
                "          st.masterGain.gain.setTargetAtTime(allMuted ? 0.0005 : softGainToLin(st.masterDb), now, tcFast);" +
                "        }" +
                "        if (st.filters) {" +
                "          for (var i = 0; i < ways6.length; i++) {" +
                "            var k = ways6[i], fNode = st.filters[k];" +
                "            if (fNode) {" +
                "              var hzVal = Number(st.xoverHz[k] || defHz[k]);" +
                "              var gVal = st.muted[k] ? -36 : Number(st.chDb[k] || 0);" +
                "              fNode.frequency.setTargetAtTime(hzVal, now, tc);" +
                "              fNode.gain.setTargetAtTime(gVal, now, tc);" +
                "            }" +
                "          }" +
                "        }" +
                "        if (st.eq32Nodes) {" +
                "          for (var b = 0; b < st.eq32Nodes.length; b++) {" +
                "            if (st.eq32Nodes[b]) st.eq32Nodes[b].gain.setTargetAtTime(Number(st.eq32Db[b] || 0), now, tc);" +
                "          }" +
                "        }" +
                "        if (st.eqLrL && st.eqLrR) {" +
                "          var lrVal = Number(st.masterEqLrDb || 0);" +
                "          st.eqLrL.gain.setTargetAtTime(lrVal, now, tc);" +
                "          st.eqLrR.gain.setTargetAtTime(lrVal, now, tc);" +
                "        }" +
                "        var loAmt = st.bbeOn ? (Math.max(0, Math.min(100, Number(st.loContourPct || 0))) / 100) : 0;" +
                "        var prAmt = st.bbeOn ? (Math.max(0, Math.min(100, Number(st.processPct || 0))) / 100) : 0;" +
                "        if (st.bbeLoShelf) st.bbeLoShelf.gain.setTargetAtTime(loAmt * 5.0, now, tc);" +
                "        if (st.bbeLoDelay) st.bbeLoDelay.delayTime.setTargetAtTime(0.002 + (loAmt * 0.0035), now, tc);" +
                "        if (st.bbeLoWet) st.bbeLoWet.gain.setTargetAtTime(loAmt * 0.25, now, tc);" +
                "        if (st.bbeMidClarity) st.bbeMidClarity.gain.setTargetAtTime(prAmt * 2.5, now, tc);" +
                "        if (st.bbeHiShelf) st.bbeHiShelf.gain.setTargetAtTime(prAmt * 4.5, now, tc);" +
                "        var echoAmt = st.efxOn ? (Math.max(0, Math.min(100, Number(st.echoPct || 0))) / 100) : 0;" +
                "        var wideAmt = st.efxOn ? (Math.max(0, Math.min(100, Number(st.widePct || 0))) / 100) : 0;" +
                "        if (st.echoWet) st.echoWet.gain.setTargetAtTime(echoAmt * 0.42, now, tc);" +
                "        if (st.echoFb) st.echoFb.gain.setTargetAtTime(Math.min(0.36, echoAmt * 0.32), now, tc);" +
                "        if (st.echoDelay) st.echoDelay.delayTime.setTargetAtTime(0.15 + (echoAmt * 0.13), now, tc);" +
                "        if (st.wideWetL && st.wideWetR) {" +
                "          st.wideWetL.gain.setTargetAtTime(wideAmt * 0.34, now, tc);" +
                "          st.wideWetR.gain.setTargetAtTime(wideAmt * 0.34, now, tc);" +
                "        }" +
                "        if (st.wideDelayL && st.wideDelayR) {" +
                "          st.wideDelayL.delayTime.setTargetAtTime(0.008 + (wideAmt * 0.010), now, tc);" +
                "          st.wideDelayR.delayTime.setTargetAtTime(0.015 + (wideAmt * 0.012), now, tc);" +
                "        }" +
                "        if (st.limiterNode) {" +
                "          st.limiterNode.threshold.setTargetAtTime(st.limOn ? Number(st.limThreshDb) : 0.0, now, tcFast);" +
                "          st.limiterNode.knee.setTargetAtTime(st.limOn ? 14.0 : 0.0, now, tcFast);" +
                "          st.limiterNode.ratio.setTargetAtTime(st.limOn ? 12.0 : 1.0, now, tcFast);" +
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
                "        var inGain = st.ctx.createGain(); inGain.gain.value = softGainToLin(st.gainDb);" +
                "        var fSub1 = st.ctx.createBiquadFilter(); fSub1.type = 'lowshelf'; fSub1.frequency.value = st.xoverHz.SUB1 || 55; fSub1.gain.value = st.chDb.SUB1 || 0;" +
                "        var fSub2 = st.ctx.createBiquadFilter(); fSub2.type = 'peaking'; fSub2.frequency.value = st.xoverHz.SUB2 || 95; fSub2.Q.value = 0.9; fSub2.gain.value = st.chDb.SUB2 || 0;" +
                "        var fLow = st.ctx.createBiquadFilter(); fLow.type = 'peaking'; fLow.frequency.value = st.xoverHz.LOW || 180; fLow.Q.value = 0.85; fLow.gain.value = st.chDb.LOW || 0;" +
                "        var fLmid = st.ctx.createBiquadFilter(); fLmid.type = 'peaking'; fLmid.frequency.value = st.xoverHz.LMID || 650; fLmid.Q.value = 0.8; fLmid.gain.value = st.chDb.LMID || 0;" +
                "        var fHmid = st.ctx.createBiquadFilter(); fHmid.type = 'peaking'; fHmid.frequency.value = st.xoverHz.HMID || 2800; fHmid.Q.value = 0.8; fHmid.gain.value = st.chDb.HMID || 0;" +
                "        var fHigh = st.ctx.createBiquadFilter(); fHigh.type = 'highshelf'; fHigh.frequency.value = st.xoverHz.HIGH || 8000; fHigh.gain.value = st.chDb.HIGH || 0;" +
                "        var prev = fHigh;" +
                "        src.connect(inGain); inGain.connect(fSub1); fSub1.connect(fSub2); fSub2.connect(fLow); fLow.connect(fLmid); fLmid.connect(fHmid); fHmid.connect(fHigh);" +
                "        var eqNodes = [];" +
                "        for (var i = 0; i < freqs32.length; i++) {" +
                "          var nd = st.ctx.createBiquadFilter();" +
                "          nd.type = (i === 0) ? 'lowshelf' : ((i === freqs32.length - 1) ? 'highshelf' : 'peaking');" +
                "          nd.frequency.value = freqs32[i]; nd.Q.value = 2.4; nd.gain.value = st.eq32Db[i] || 0;" +
                "          prev.connect(nd); prev = nd; eqNodes.push(nd);" +
                "        }" +
                "        var splitter = st.ctx.createChannelSplitter(2);" +
                "        var eqL = st.ctx.createBiquadFilter(); eqL.type = 'peaking'; eqL.frequency.value = 1000; eqL.Q.value = 0.55; eqL.gain.value = st.masterEqLrDb || 0;" +
                "        var eqR = st.ctx.createBiquadFilter(); eqR.type = 'peaking'; eqR.frequency.value = 1000; eqR.Q.value = 0.55; eqR.gain.value = st.masterEqLrDb || 0;" +
                "        var merger = st.ctx.createChannelMerger(2);" +
                "        prev.connect(splitter); splitter.connect(eqL, 0); splitter.connect(eqR, 1); eqL.connect(merger, 0, 0); eqR.connect(merger, 0, 1);" +
                "        var bbeBus = st.ctx.createGain(); bbeBus.gain.value = 1.0;" +
                "        var bbeLoShelf = st.ctx.createBiquadFilter(); bbeLoShelf.type = 'lowshelf'; bbeLoShelf.frequency.value = 72; bbeLoShelf.gain.value = 1.75;" +
                "        var bbeLoDel = st.ctx.createDelay(0.02); bbeLoDel.delayTime.value = 0.0032;" +
                "        var bbeLoLp = st.ctx.createBiquadFilter(); bbeLoLp.type = 'lowpass'; bbeLoLp.frequency.value = 165;" +
                "        var bbeLoWet = st.ctx.createGain(); bbeLoWet.gain.value = 0.08;" +
                "        var bbeMidCl = st.ctx.createBiquadFilter(); bbeMidCl.type = 'peaking'; bbeMidCl.frequency.value = 3200; bbeMidCl.Q.value = 1.1; bbeMidCl.gain.value = 0.9;" +
                "        var bbeHiSh = st.ctx.createBiquadFilter(); bbeHiSh.type = 'highshelf'; bbeHiSh.frequency.value = 6200; bbeHiSh.gain.value = 1.6;" +
                "        merger.connect(bbeLoShelf); bbeLoShelf.connect(bbeMidCl); bbeMidCl.connect(bbeHiSh); bbeHiSh.connect(bbeBus);" +
                "        merger.connect(bbeLoDel); bbeLoDel.connect(bbeLoLp); bbeLoLp.connect(bbeLoWet); bbeLoWet.connect(bbeBus);" +
                "        var efxSum = st.ctx.createGain(); efxSum.gain.value = 1.0;" +
                "        var eDelay = st.ctx.createDelay(0.6); eDelay.delayTime.value = 0.17;" +
                "        var eLp = st.ctx.createBiquadFilter(); eLp.type = 'lowpass'; eLp.frequency.value = 2800;" +
                "        var eFb = st.ctx.createGain(); eFb.gain.value = 0.12;" +
                "        var eWet = st.ctx.createGain(); eWet.gain.value = 0.10;" +
                "        var wDelL = st.ctx.createDelay(0.08); wDelL.delayTime.value = 0.009;" +
                "        var wDelR = st.ctx.createDelay(0.08); wDelR.delayTime.value = 0.017;" +
                "        var wWetL = st.ctx.createGain(); wWetL.gain.value = 0.10;" +
                "        var wWetR = st.ctx.createGain(); wWetR.gain.value = 0.10;" +
                "        var wMerge = st.ctx.createChannelMerger(2);" +
                "        bbeBus.connect(efxSum);" +
                "        efxSum.connect(eDelay); eDelay.connect(eLp); eLp.connect(eFb); eFb.connect(eDelay); eLp.connect(eWet); eWet.connect(efxSum);" +
                "        efxSum.connect(wDelL); efxSum.connect(wDelR); wDelL.connect(wWetL); wDelR.connect(wWetR); wWetL.connect(wMerge, 0, 0); wWetR.connect(wWetR, 0, 1); wMerge.connect(efxSum);" +
                "        var mGain = st.ctx.createGain(); mGain.gain.value = softGainToLin(st.masterDb);" +
                "        var comp = st.ctx.createDynamicsCompressor();" +
                "        comp.threshold.value = st.limOn ? st.limThreshDb : 0; comp.knee.value = st.limOn ? 14 : 0; comp.ratio.value = st.limOn ? 12 : 1; comp.attack.value = 0.003; comp.release.value = 0.10;" +
                "        var an = st.ctx.createAnalyser(); an.fftSize = 512; an.smoothingTimeConstant = 0.75;" +
                "        efxSum.connect(mGain); mGain.connect(comp); comp.connect(an); an.connect(st.ctx.destination);" +
                "        st.inputGain = inGain;" +
                "        st.filters = { SUB1: fSub1, SUB2: fSub2, LOW: fLow, LMID: fLmid, HMID: fHmid, HIGH: fHigh };" +
                "        st.eq32Nodes = eqNodes; st.eqLrL = eqL; st.eqLrR = eqR;" +
                "        st.bbeLoShelf = bbeLoShelf; st.bbeLoDelay = bbeLoDel; st.bbeLoWet = bbeLoWet; st.bbeMidClarity = bbeMidCl; st.bbeHiShelf = bbeHiSh;" +
                "        st.echoWet = eWet; st.echoFb = eFb; st.echoDelay = eDelay;" +
                "        st.wideWetL = wWetL; st.wideWetR = wWetR; st.wideDelayL = wDelL; st.wideDelayR = wDelR;" +
                "        st.limiterNode = comp; st.masterGain = mGain;" +
                "        st.analyser = an; st.dataArr = new Uint8Array(an.frequencyBinCount); st.connectedEl = vid; st.audioHooked = true;" +
                "        applyAudioParams();" +
                "      } catch (e) {}" +
                "    }" +

                "    function readWaySignal(wayIdx){" +
                "      tryHookAudio();" +
                "      var vid = findActiveMedia();" +
                "      var playing = vid && !vid.paused && !vid.muted && vid.readyState >= 2;" +
                "      if (st.analyser && st.dataArr && playing) {" +
                "        st.analyser.getByteFrequencyData(st.dataArr);" +
                "        var ranges = [[0, 4], [4, 10], [10, 22], [22, 48], [48, 95], [95, 165]];" +
                "        var rng = ranges[wayIdx] || [10, 35];" +
                "        var sum = 0, cnt = 0;" +
                "        for (var k = rng[0]; k < rng[1] && k < st.dataArr.length; k++) { sum += st.dataArr[k]; cnt++; }" +
                "        return Math.min(1.0, (cnt ? (sum / cnt) / 255 : 0) * 0.94);" +
                "      }" +
                "      if (playing) {" +
                "        var t = Date.now() / 135;" +
                "        return Math.max(0.08, Math.min(0.75, 0.32 + 0.2 * Math.sin(t + wayIdx * 1.1) + 0.12 * Math.cos(t * 1.7 - wayIdx)));" +
                "      }" +
                "      return 0.02;" +
                "    }" +

                "    function readEq32Signal(idx){" +
                "      var vid = findActiveMedia();" +
                "      var playing = vid && !vid.paused && !vid.muted && vid.readyState >= 2;" +
                "      if (st.analyser && st.dataArr && playing) {" +
                "        var bin = Math.min(st.dataArr.length - 1, Math.floor((idx / 32) * (st.dataArr.length * 0.85)));" +
                "        return Math.min(1.0, ((st.dataArr[bin] || 0) / 255) * 0.88);" +
                "      }" +
                "      if (playing) {" +
                "        var t = Date.now() / 130;" +
                "        return Math.max(0.06, Math.min(0.72, 0.28 + 0.2 * Math.sin(t + idx * 0.45) + 0.12 * Math.cos(t * 1.5 - idx * 0.3)));" +
                "      }" +
                "      return 0.02;" +
                "    }" +

                "    function applyLimiterCap(pct){" +
                "      if (!st.limOn) return pct;" +
                "      var cap = Math.max(25, Math.min(96, 98 + (Number(st.limThreshDb) * 3.0)));" +
                "      return pct > cap ? cap : pct;" +
                "    }" +

                "    function setClipBadge(clipEl, pct){" +
                "      if (!clipEl) return;" +
                "      var p = Math.max(0, Math.min(100, Math.round(applyLimiterCap(pct))));" +
                "      if (p >= 97) { clipEl.style.background = '#ef4444'; clipEl.style.color = '#ffffff'; }" +
                "      else { clipEl.style.background = '#2a1818'; clipEl.style.color = '#f87171'; }" +
                "    }" +

                "    function updateVertVu(cells, pct){" +
                "      if (!cells || !cells.length) return;" +
                "      var p = Math.max(0, Math.min(100, applyLimiterCap(pct)));" +
                "      var activeCount = Math.round((p / 100) * cells.length);" +
                "      for (var i = 0; i < cells.length; i++) {" +
                "        var on = i < activeCount;" +
                "        var ratio = i / cells.length;" +
                "        cells[i].style.background = on ? (ratio >= 0.9 ? '#ef4444' : (ratio >= 0.72 ? '#f59e0b' : '#22c55e')) : '#141a23';" +
                "      }" +
                "    }" +

                "    var wrap = document.createElement('div');" +
                "    wrap.id = 'livia-rack-root';" +
                "    wrap.style.cssText = 'position:fixed;left:0;right:0;bottom:0;z-index:2147483647;font-family:sans-serif;color:#f3f4f6;';" +

                "    var drawer = document.createElement('div');" +
                "    drawer.id = 'livia-rack-drawer';" +
                "    drawer.style.cssText = 'display:' + (st.open ? 'block' : 'none') + ';background:#10141a;border-top:2px solid #f5b041;padding:10px;max-height:58vh;overflow-y:auto;';" +

                "    var topBusGrid = document.createElement('div');" +
                "    topBusGrid.style.cssText = 'display:grid;grid-template-columns:repeat(4,1fr);gap:5px;margin-bottom:8px;';" +

                "    var gCard = document.createElement('div'); gCard.style.cssText = 'background:#181e27;border:1px solid #2b3442;border-radius:5px;padding:4px;text-align:center;display:flex;flex-direction:column;align-items:center;';" +
                "    var gLbl = document.createElement('div'); gLbl.textContent = 'GAIN'; gLbl.style.cssText = 'font-size:9px;font-weight:bold;color:#fbbf24;margin-bottom:2px;';" +
                "    var gDbTxt = document.createElement('div'); gDbTxt.textContent = fmtDb(st.gainDb); gDbTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:4px;';" +
                "    var gArea = document.createElement('div'); gArea.style.cssText = 'width:100%;height:82px;display:flex;justify-content:center;align-items:center;gap:3px;background:#10151d;border:1px solid #232c3a;border-radius:4px;margin-bottom:5px;';" +
                "    var cfGain = createVerticalFader({ min:-12, max:18, step:0.5, length:76, knobH:18, knobW:20, value:st.gainDb, onChange:function(v){ st.gainDb = v; gDbTxt.textContent = fmtDb(v); applyAudioParams(); } });" +
                "    var gVu = makeVertVuCol(10, 72, 6);" +
                "    gArea.appendChild(cfGain.el); gArea.appendChild(gVu.el);" +
                "    var gReset = document.createElement('button'); gReset.type = 'button'; gReset.textContent = '0 dB'; gReset.style.cssText = 'width:100%;background:#263040;color:#f3f4f6;border:none;border-radius:3px;padding:3px 0;font-size:9px;font-weight:bold;';" +
                "    var setGainUi = cfGain.setValue;" +
                "    gReset.onclick = function(){ st.gainDb = 0; gDbTxt.textContent = fmtDb(0); if (setGainUi) setGainUi(0); applyAudioParams(); };" +
                "    gCard.appendChild(gLbl); gCard.appendChild(gDbTxt); gCard.appendChild(gArea); gCard.appendChild(gReset);" +

                "    var mCard = document.createElement('div'); mCard.style.cssText = 'background:#181e27;border:1px solid #2b3442;border-radius:5px;padding:4px;text-align:center;display:flex;flex-direction:column;align-items:center;';" +
                "    var mHdr = document.createElement('div'); mHdr.style.cssText = 'width:100%;display:flex;justify-content:space-between;align-items:center;margin-bottom:2px;';" +
                "    var mLbl = document.createElement('span'); mLbl.textContent = 'MASTER'; mLbl.style.cssText = 'font-size:9px;font-weight:bold;color:#f5b041;';" +
                "    var mClip = document.createElement('span'); mClip.textContent = 'CLIP'; mClip.style.cssText = 'background:#2a1818;color:#f87171;border:1px solid #991b1b;border-radius:2px;padding:0 2px;font-size:7px;font-weight:bold;';" +
                "    mHdr.appendChild(mLbl); mHdr.appendChild(mClip);" +
                "    var mDbTxt = document.createElement('div'); mDbTxt.textContent = fmtDb(st.masterDb); mDbTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:4px;';" +
                "    var mArea = document.createElement('div'); mArea.style.cssText = 'width:100%;height:82px;display:flex;justify-content:center;align-items:center;gap:3px;background:#10151d;border:1px solid #232c3a;border-radius:4px;margin-bottom:5px;';" +
                "    var cfMaster = createVerticalFader({ min:-24, max:12, step:0.5, length:76, knobH:18, knobW:20, value:st.masterDb, onChange:function(v){ st.masterDb = v; mDbTxt.textContent = fmtDb(v); applyAudioParams(); } });" +
                "    var mVu = makeVertVuCol(10, 72, 6);" +
                "    mArea.appendChild(cfMaster.el); mArea.appendChild(mVu.el);" +
                "    var mFoot = document.createElement('div'); mFoot.textContent = 'M-VU'; mFoot.style.cssText = 'width:100%;background:#10151d;border:1px solid #232c3a;color:#94a3b8;border-radius:3px;padding:3px 0;font-size:9px;font-weight:bold;';" +
                "    mCard.appendChild(mHdr); mCard.appendChild(mDbTxt); mCard.appendChild(mArea); mCard.appendChild(mFoot);" +

                "    var limCard = document.createElement('div'); limCard.style.cssText = 'background:#181e27;border:1px solid #2b3442;border-radius:5px;padding:4px;text-align:center;display:flex;flex-direction:column;align-items:center;';" +
                "    var limLbl = document.createElement('div'); limLbl.style.cssText = 'font-size:9px;font-weight:bold;color:#38bdf8;margin-bottom:2px;';" +
                "    var limDbTxt = document.createElement('div'); limDbTxt.textContent = fmtDb(st.limThreshDb); limDbTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:4px;';" +
                "    var limArea = document.createElement('div'); limArea.style.cssText = 'width:100%;height:82px;display:flex;justify-content:center;align-items:center;background:#10151d;border:1px solid #232c3a;border-radius:4px;margin-bottom:5px;';" +
                "    var limBtn = document.createElement('button'); limBtn.type = 'button'; limBtn.style.cssText = 'width:100%;color:#fff;border:none;border-radius:3px;padding:3px 0;font-size:9px;font-weight:bold;';" +
                "    function syncLimUi(){ limLbl.textContent = st.limOn ? 'LIMITER' : 'BYPASS'; limDbTxt.textContent = fmtDb(st.limThreshDb); limBtn.textContent = st.limOn ? 'ON' : 'OFF'; limBtn.style.background = st.limOn ? '#16a34a' : '#4b5563'; }" +
                "    var cfLim = createVerticalFader({ min:-18, max:0, step:0.5, length:76, knobH:18, knobW:22, value:st.limThreshDb, onChange:function(v){ st.limThreshDb = v; syncLimUi(); applyAudioParams(); } });" +
                "    limArea.appendChild(cfLim.el);" +
                "    syncLimUi();" +
                "    limBtn.onclick = function(){ st.limOn = !st.limOn; syncLimUi(); applyAudioParams(); };" +
                "    limCard.appendChild(limLbl); limCard.appendChild(limDbTxt); limCard.appendChild(limArea); limCard.appendChild(limBtn);" +

                "    var lrCard = document.createElement('div'); lrCard.style.cssText = 'background:#181e27;border:1px solid #2b3442;border-radius:5px;padding:4px;text-align:center;display:flex;flex-direction:column;align-items:center;';" +
                "    var lrLbl = document.createElement('div'); lrLbl.textContent = 'EQ LR'; lrLbl.style.cssText = 'font-size:9px;font-weight:bold;color:#f5b041;margin-bottom:2px;';" +
                "    var lrDbTxt = document.createElement('div'); lrDbTxt.textContent = fmtDb(st.masterEqLrDb); lrDbTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:4px;';" +
                "    var lrRow = document.createElement('div'); lrRow.style.cssText = 'width:100%;height:82px;display:flex;justify-content:center;align-items:center;gap:2px;background:#10151d;border:1px solid #232c3a;border-radius:4px;margin-bottom:5px;';" +
                "    var cfLr = createVerticalFader({ min:-12, max:12, step:0.5, length:76, knobH:18, knobW:18, value:st.masterEqLrDb, onChange:function(v){ st.masterEqLrDb = v; lrDbTxt.textContent = fmtDb(v); applyAudioParams(); } });" +
                "    function makeVertVu(tagStr){" +
                "      var colWrap = document.createElement('div'); colWrap.style.cssText = 'display:flex;flex-direction:column;align-items:center;height:74px;';" +
                "      var tEl = document.createElement('span'); tEl.textContent = tagStr; tEl.style.cssText = 'font-size:7px;font-weight:bold;color:#94a3b8;margin-bottom:1px;';" +
                "      var barCol = document.createElement('div'); barCol.style.cssText = 'flex:1;width:5px;display:flex;flex-direction:column-reverse;gap:1px;background:#080b10;padding:1px;border-radius:2px;';" +
                "      var segs = []; for (var s = 0; s < 12; s++) { var led = document.createElement('div'); led.style.cssText = 'flex:1;width:100%;border-radius:1px;background:#141a23;'; barCol.appendChild(led); segs.push(led); }" +
                "      colWrap.appendChild(tEl); colWrap.appendChild(barCol); return { el: colWrap, segs: segs };" +
                "    }" +
                "    var vuL = makeVertVu('L'), vuR = makeVertVu('R');" +
                "    lrRow.appendChild(cfLr.el); lrRow.appendChild(vuL.el); lrRow.appendChild(vuR.el);" +
                "    var lrFoot = document.createElement('div'); lrFoot.textContent = 'L / R VU'; lrFoot.style.cssText = 'width:100%;background:#10151d;border:1px solid #232c3a;color:#94a3b8;border-radius:3px;padding:3px 0;font-size:9px;font-weight:bold;';" +
                "    lrCard.appendChild(lrLbl); lrCard.appendChild(lrDbTxt); lrCard.appendChild(lrRow); lrCard.appendChild(lrFoot);" +

                "    topBusGrid.appendChild(gCard); topBusGrid.appendChild(mCard); topBusGrid.appendChild(limCard); topBusGrid.appendChild(lrCard);" +
                "    drawer.appendChild(topBusGrid);" +

                "    var bbeBox = document.createElement('div'); bbeBox.style.cssText = 'background:#161c26;border:1px solid #2b3442;border-radius:5px;padding:6px 8px;margin-bottom:8px;';" +
                "    var bbeHdr = document.createElement('div'); bbeHdr.style.cssText = 'display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;';" +
                "    var bbeLbl = document.createElement('span'); bbeLbl.textContent = 'BBE SONIC MAXIMIZER'; bbeLbl.style.cssText = 'font-size:10px;font-weight:bold;color:#f5b041;';" +
                "    var bbeBtn = document.createElement('button'); bbeBtn.type = 'button'; bbeBtn.style.cssText = 'color:#fff;border:none;border-radius:3px;padding:2px 8px;font-size:9px;font-weight:bold;';" +
                "    function syncBbeBtn(){ bbeBtn.textContent = st.bbeOn ? 'BBE ON' : 'BBE OFF'; bbeBtn.style.background = st.bbeOn ? '#16a34a' : '#4b5563'; }" +
                "    syncBbeBtn();" +
                "    bbeBtn.onclick = function(){ st.bbeOn = !st.bbeOn; syncBbeBtn(); applyAudioParams(); };" +
                "    bbeHdr.appendChild(bbeLbl); bbeHdr.appendChild(bbeBtn); bbeBox.appendChild(bbeHdr);" +

                "    var bbeGrid = document.createElement('div'); bbeGrid.style.cssText = 'display:grid;grid-template-columns:repeat(2,1fr);gap:6px;';" +
                "    var loCard = document.createElement('div'); loCard.style.cssText = 'background:#10151d;border:1px solid #232c3a;border-radius:4px;padding:5px;display:flex;flex-direction:column;align-items:center;';" +
                "    var loTitle = document.createElement('div'); loTitle.textContent = 'LO CONTOUR'; loTitle.style.cssText = 'font-size:9px;font-weight:bold;color:#f5b041;margin-bottom:2px;';" +
                "    var loValTxt = document.createElement('div'); loValTxt.textContent = Math.round(st.loContourPct) + '%'; loValTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:3px;';" +
                "    var cfLo = createVerticalFader({ min:0, max:100, step:5, length:66, knobH:16, knobW:22, value:st.loContourPct, onChange:function(v){ st.loContourPct = v; loValTxt.textContent = Math.round(v) + '%'; applyAudioParams(); } });" +
                "    loCard.appendChild(loTitle); loCard.appendChild(loValTxt); loCard.appendChild(cfLo.el);" +

                "    var prCard = document.createElement('div'); prCard.style.cssText = 'background:#10151d;border:1px solid #232c3a;border-radius:4px;padding:5px;display:flex;flex-direction:column;align-items:center;';" +
                "    var prTitle = document.createElement('div'); prTitle.textContent = 'PROCESS'; prTitle.style.cssText = 'font-size:9px;font-weight:bold;color:#38bdf8;margin-bottom:2px;';" +
                "    var prValTxt = document.createElement('div'); prValTxt.textContent = Math.round(st.processPct) + '%'; prValTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:3px;';" +
                "    var cfPr = createVerticalFader({ min:0, max:100, step:5, length:66, knobH:16, knobW:22, value:st.processPct, onChange:function(v){ st.processPct = v; prValTxt.textContent = Math.round(v) + '%'; applyAudioParams(); } });" +
                "    prCard.appendChild(prTitle); prCard.appendChild(prValTxt); prCard.appendChild(cfPr.el);" +

                "    bbeGrid.appendChild(loCard); bbeGrid.appendChild(prCard); bbeBox.appendChild(bbeGrid); drawer.appendChild(bbeBox);" +

                "    var efxBox = document.createElement('div'); efxBox.style.cssText = 'background:#161c26;border:1px solid #2b3442;border-radius:5px;padding:6px 8px;margin-bottom:8px;';" +
                "    var efxHdr = document.createElement('div'); efxHdr.style.cssText = 'display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;';" +
                "    var efxLbl = document.createElement('span'); efxLbl.textContent = 'EFFECT (ECHO & WIDE)'; efxLbl.style.cssText = 'font-size:10px;font-weight:bold;color:#38bdf8;';" +
                "    var efxBtn = document.createElement('button'); efxBtn.type = 'button'; efxBtn.style.cssText = 'color:#fff;border:none;border-radius:3px;padding:2px 8px;font-size:9px;font-weight:bold;';" +
                "    function syncEfxBtn(){ efxBtn.textContent = st.efxOn ? 'EFX ON' : 'EFX OFF'; efxBtn.style.background = st.efxOn ? '#16a34a' : '#4b5563'; }" +
                "    syncEfxBtn();" +
                "    efxBtn.onclick = function(){ st.efxOn = !st.efxOn; syncEfxBtn(); applyAudioParams(); };" +
                "    efxHdr.appendChild(efxLbl); efxHdr.appendChild(efxBtn); efxBox.appendChild(efxHdr);" +

                "    var efxGrid = document.createElement('div'); efxGrid.style.cssText = 'display:grid;grid-template-columns:repeat(2,1fr);gap:6px;';" +
                "    var echoCard = document.createElement('div'); echoCard.style.cssText = 'background:#10151d;border:1px solid #232c3a;border-radius:4px;padding:5px;display:flex;flex-direction:column;align-items:center;';" +
                "    var echoTitle = document.createElement('div'); echoTitle.textContent = 'ECHO'; echoTitle.style.cssText = 'font-size:9px;font-weight:bold;color:#f5b041;margin-bottom:2px;';" +
                "    var echoValTxt = document.createElement('div'); echoValTxt.textContent = Math.round(st.echoPct) + '%'; echoValTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:3px;';" +
                "    var cfEcho = createVerticalFader({ min:0, max:100, step:5, length:66, knobH:16, knobW:22, value:st.echoPct, onChange:function(v){ st.echoPct = v; echoValTxt.textContent = Math.round(v) + '%'; applyAudioParams(); } });" +
                "    echoCard.appendChild(echoTitle); echoCard.appendChild(echoValTxt); echoCard.appendChild(cfEcho.el);" +

                "    var wideCard = document.createElement('div'); wideCard.style.cssText = 'background:#10151d;border:1px solid #232c3a;border-radius:4px;padding:5px;display:flex;flex-direction:column;align-items:center;';" +
                "    var wideTitle = document.createElement('div'); wideTitle.textContent = 'WIDE'; wideTitle.style.cssText = 'font-size:9px;font-weight:bold;color:#38bdf8;margin-bottom:2px;';" +
                "    var wideValTxt = document.createElement('div'); wideValTxt.textContent = Math.round(st.widePct) + '%'; wideValTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:3px;';" +
                "    var cfWide = createVerticalFader({ min:0, max:100, step:5, length:66, knobH:16, knobW:22, value:st.widePct, onChange:function(v){ st.widePct = v; wideValTxt.textContent = Math.round(v) + '%'; applyAudioParams(); } });" +
                "    wideCard.appendChild(wideTitle); wideCard.appendChild(wideValTxt); wideCard.appendChild(cfWide.el);" +

                "    efxGrid.appendChild(echoCard); efxGrid.appendChild(wideCard); efxBox.appendChild(efxGrid); drawer.appendChild(efxBox);" +

                "    var xoTitle = document.createElement('div'); xoTitle.textContent = 'CROSSOVER 6-WAY + LED VU'; xoTitle.style.cssText = 'font-size:10px;font-weight:bold;color:#f5b041;margin-bottom:5px;';" +
                "    drawer.appendChild(xoTitle);" +

                "    var chRow = document.createElement('div'); chRow.style.cssText = 'display:grid;grid-template-columns:repeat(3,1fr);gap:6px;margin-bottom:8px;';" +
                "    var chEls = {};" +
                "    for (var i = 0; i < ways6.length; i++) {" +
                "      var name = ways6[i];" +
                "      var cBox = document.createElement('div'); cBox.style.cssText = 'background:#181e27;border:1px solid #2b3442;border-radius:5px;padding:5px;text-align:center;display:flex;flex-direction:column;align-items:center;';" +
                "      var hdr = document.createElement('div'); hdr.style.cssText = 'width:100%;display:flex;justify-content:space-between;align-items:center;margin-bottom:2px;';" +
                "      var cLbl = document.createElement('span'); cLbl.textContent = name; cLbl.style.cssText = 'font-size:9px;font-weight:bold;color:#f5b041;';" +
                "      var cClip = document.createElement('span'); cClip.textContent = 'CLIP'; cClip.style.cssText = 'background:#2a1818;color:#f87171;border:1px solid #991b1b;border-radius:2px;padding:0 2px;font-size:7px;font-weight:bold;';" +
                "      hdr.appendChild(cLbl); hdr.appendChild(cClip);" +
                "      var cDbTxt = document.createElement('div'); cDbTxt.textContent = fmtDb(st.chDb[name] || 0); cDbTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:3px;';" +
                "      var faderArea = document.createElement('div'); faderArea.style.cssText = 'width:100%;height:78px;display:flex;justify-content:center;align-items:center;gap:4px;background:#10151d;border:1px solid #232c3a;border-radius:4px;margin-bottom:4px;';" +
                "      var hzBtn = document.createElement('button'); hzBtn.type = 'button';" +
                "      var curHz = st.xoverHz[name] || defHz[name];" +
                "      hzBtn.textContent = 'XO ' + fmtHz(curHz) + 'Hz'; hzBtn.style.cssText = 'width:100%;background:#263040;color:#38bdf8;border:none;border-radius:3px;padding:2px 0;font-size:8px;font-weight:bold;margin-bottom:3px;';" +
                "      var cBtn = document.createElement('button'); cBtn.type = 'button';" +
                "      var isMuted = !!st.muted[name]; cBtn.textContent = isMuted ? 'MUTE' : 'ON'; cBtn.style.cssText = 'width:100%;background:' + (isMuted ? '#dc2626' : '#16a34a') + ';color:#fff;border:none;border-radius:3px;padding:3px 0;font-size:9px;font-weight:bold;';" +
                "      var chVu = makeVertVuCol(10, 68, 6);" +
                "      (function(chKey, dbEl, hzRef, btnRef, areaEl, vuColEl){" +
                "        var cf = createVerticalFader({ min:-12, max:12, step:0.5, length:72, knobH:16, knobW:22, value:st.chDb[chKey] || 0, onChange:function(v){ st.chDb[chKey] = v; dbEl.textContent = fmtDb(v); applyAudioParams(); } });" +
                "        areaEl.appendChild(cf.el); areaEl.appendChild(vuColEl);" +
                "        hzRef.onclick = function(){" +
                "          var opts = hzOpts[chKey] || [defHz[chKey]];" +
                "          var pos = opts.indexOf(Number(st.xoverHz[chKey] || defHz[chKey]));" +
                "          var nextHz = opts[(pos + 1) % opts.length];" +
                "          st.xoverHz[chKey] = nextHz;" +
                "          hzRef.textContent = 'XO ' + fmtHz(nextHz) + 'Hz';" +
                "          applyAudioParams();" +
                "        };" +
                "        btnRef.onclick = function(){ var nextMute = !st.muted[chKey]; st.muted[chKey] = nextMute; btnRef.textContent = nextMute ? 'MUTE' : 'ON'; btnRef.style.background = nextMute ? '#dc2626' : '#16a34a'; applyAudioParams(); };" +
                "      })(name, cDbTxt, hzBtn, cBtn, faderArea, chVu.el);" +
                "      cBox.appendChild(hdr); cBox.appendChild(cDbTxt); cBox.appendChild(faderArea); cBox.appendChild(hzBtn); cBox.appendChild(cBtn); chRow.appendChild(cBox);" +
                "      chEls[name] = { segs: chVu.segs, clip: cClip };" +
                "    }" +
                "    drawer.appendChild(chRow);" +

                "    var eqBox = document.createElement('div'); eqBox.style.cssText = 'background:#161c26;border:1px solid #2b3442;border-radius:5px;padding:6px 8px;';" +
                "    var eqTop = document.createElement('div'); eqTop.style.cssText = 'display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;gap:4px;';" +
                "    var eqTitle = document.createElement('span'); eqTitle.textContent = 'EQUALIZER 32 CHANNEL + LED VU'; eqTitle.style.cssText = 'font-size:10px;font-weight:bold;color:#f5b041;';" +
                "    var eqBtnGroup = document.createElement('div'); eqBtnGroup.style.cssText = 'display:flex;gap:4px;';" +
                "    var smoothBtn = document.createElement('button'); smoothBtn.type = 'button'; smoothBtn.textContent = 'SMOOTH'; smoothBtn.style.cssText = 'background:#0284c7;color:#ffffff;border:none;border-radius:3px;padding:2px 6px;font-size:9px;font-weight:bold;';" +
                "    var flatBtn = document.createElement('button'); flatBtn.type = 'button'; flatBtn.textContent = 'FLAT 32'; flatBtn.style.cssText = 'background:#263040;color:#f3f4f6;border:none;border-radius:3px;padding:2px 6px;font-size:9px;font-weight:bold;';" +
                "    var eqScroll = document.createElement('div'); eqScroll.style.cssText = 'display:flex;gap:5px;overflow-x:auto;padding-bottom:4px;';" +
                "    var eqSetters = [], eqLabels = [], eqVuCols = [];" +
                "    for (var b = 0; b < freqs32.length; b++) {" +
                "      (function(idx){" +
                "        var bandCard = document.createElement('div'); bandCard.style.cssText = 'min-width:44px;background:#10151d;border:1px solid #232c3a;border-radius:4px;padding:4px 3px;text-align:center;display:flex;flex-direction:column;align-items:center;';" +
                "        var hzTxt = document.createElement('div'); hzTxt.textContent = fmtHz(freqs32[idx]); hzTxt.style.cssText = 'font-size:8px;font-weight:bold;color:#94a3b8;margin-bottom:2px;';" +
                "        var dbLbl = document.createElement('div'); var initV = Number(st.eq32Db[idx] || 0); dbLbl.textContent = (initV > 0 ? '+' : '') + initV.toFixed(0); dbLbl.style.cssText = 'font-size:8px;color:#f5b041;margin-bottom:3px;';" +
                "        var ctrlRow = document.createElement('div'); ctrlRow.style.cssText = 'display:flex;align-items:center;justify-content:center;gap:3px;height:74px;';" +
                "        var cfBand = createVerticalFader({ min:-12, max:12, step:0.5, length:74, knobH:14, knobW:18, value:initV, onChange:function(v){ st.eq32Db[idx] = v; dbLbl.textContent = (v > 0 ? '+' : '') + v.toFixed(0); applyAudioParams(); } });" +
                "        var chVu = makeVertVuCol(10, 68, 6);" +
                "        ctrlRow.appendChild(cfBand.el); ctrlRow.appendChild(chVu.el); bandCard.appendChild(hzTxt); bandCard.appendChild(dbLbl); bandCard.appendChild(ctrlRow); eqScroll.appendChild(bandCard);" +
                "        eqSetters.push(cfBand.setValue); eqLabels.push(dbLbl); eqVuCols.push(chVu.segs);" +
                "      })(b);" +
                "    }" +
                "    function applyPreset32(arrVals){" +
                "      for (var k = 0; k < st.eq32Db.length; k++) {" +
                "        var valK = Number(arrVals[k] || 0);" +
                "        st.eq32Db[k] = valK;" +
                "        if (eqSetters[k]) eqSetters[k](valK);" +
                "        if (eqLabels[k]) eqLabels[k].textContent = (valK > 0 ? '+' : '') + valK.toFixed(0);" +
                "      }" +
                "      applyAudioParams();" +
                "    }" +
                "    smoothBtn.onclick = function(){ applyPreset32(smoothEq32); };" +
                "    flatBtn.onclick = function(){ var zArr = []; for (var k = 0; k < st.eq32Db.length; k++) zArr.push(0); applyPreset32(zArr); };" +
                "    eqBtnGroup.appendChild(smoothBtn); eqBtnGroup.appendChild(flatBtn);" +
                "    eqTop.appendChild(eqTitle); eqTop.appendChild(eqBtnGroup); eqBox.appendChild(eqTop); eqBox.appendChild(eqScroll); drawer.appendChild(eqBox);" +

                "    var bar = document.createElement('div'); bar.id = 'livia-rak-dlms'; bar.style.cssText = 'display:flex;justify-content:space-between;align-items:center;background:#151920;color:#f5b041;border-top:2px solid #f5b041;padding:7px 10px;font-size:11px;font-weight:bold;';" +
                "    var title = document.createElement('span'); title.textContent = 'LIVIA RAK DLMS';" +
                "    var btn = document.createElement('button'); btn.type = 'button'; btn.textContent = st.open ? 'TUTUP RACK' : 'BUKA RACK'; btn.style.cssText = 'background:#f5b041;color:#111827;border:none;border-radius:4px;padding:4px 9px;font-size:11px;font-weight:bold;';" +
                "    btn.onclick = function(){ st.open = drawer.style.display !== 'block'; drawer.style.display = st.open ? 'block' : 'none'; btn.textContent = st.open ? 'TUTUP RACK' : 'BUKA RACK'; applyAudioParams(); };" +
                "    bar.appendChild(title); bar.appendChild(btn); wrap.appendChild(drawer); wrap.appendChild(bar); root.appendChild(wrap);" +

                "    if (!window.__LIVIA_METER_TIMER__) {" +
                "      window.__LIVIA_METER_TIMER__ = setInterval(function(){" +
                "        var gScale = softGainToLin(st.gainDb);" +
                "        var masterScale = softGainToLin(st.masterDb) * dbToLin(st.masterEqLrDb * 0.5) * (0.65 + 0.35 * gScale);" +
                "        var masterSig = (readWaySignal(0) * 0.2 + readWaySignal(1) * 0.2 + readWaySignal(2) * 0.2 + readWaySignal(3) * 0.2 + readWaySignal(4) * 0.2);" +
                "        var gainPct = masterSig * gScale * 68;" +
                "        var masterPct = masterSig * masterScale * 68;" +
                "        updateVertVu(gVu.segs, gainPct);" +
                "        updateVertVu(mVu.segs, masterPct);" +
                "        setClipBadge(mClip, masterPct);" +
                "        updateVertVu(vuL.segs, masterPct * (0.96 + 0.05 * Math.sin(Date.now() / 110)));" +
                "        updateVertVu(vuR.segs, masterPct * (0.96 + 0.05 * Math.cos(Date.now() / 125)));" +
                "        var weights = [1.05, 1.0, 0.96, 0.94, 0.92, 0.88];" +
                "        for (var j = 0; j < ways6.length; j++) {" +
                "          var kName = ways6[j], ref = chEls[kName];" +
                "          if (!ref) continue;" +
                "          if (st.muted[kName]) { updateVertVu(ref.segs, 0); setClipBadge(ref.clip, 0); }" +
                "          else {" +
                "            var chPct = readWaySignal(j) * masterScale * dbToLin(st.chDb[kName] || 0) * weights[j] * 68;" +
                "            updateVertVu(ref.segs, chPct); setClipBadge(ref.clip, chPct);" +
                "          }" +
                "        }" +
                "        for (var e = 0; e < eqVuCols.length; e++) {" +
                "          updateVertVu(eqVuCols[e], readEq32Signal(e) * masterScale * dbToLin(st.eq32Db[e] || 0) * 66);" +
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
