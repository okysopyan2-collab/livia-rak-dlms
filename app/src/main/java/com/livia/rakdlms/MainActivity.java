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
            String[] lines = new String[] {
                "(function(){",
                "  var root = document.body || document.documentElement;",
                "  if (!root) return;",
                "  var freqs32 = [20,25,31.5,40,50,63,80,100,125,160,200,250,315,400,500,630,800,1000,1250,1600,2000,2500,3150,4000,5000,6300,8000,10000,12500,16000,18000,20000];",
                "  if (!window.__LIVIA_DSP_STATE__) {",
                "    var eqInit = [];",
                "    for (var z = 0; z < 32; z++) eqInit.push(0);",
                "    window.__LIVIA_DSP_STATE__ = {",
                "      masterDb: 0, masterEqLrDb: 0, limOn: true, limThreshDb: -2.0, open: false,",
                "      muted: { SUB:false, LOW:false, MID:false, HIGH:false },",
                "      chDb: { SUB:0, LOW:0, MID:0, HIGH:0 },",
                "      eq32Db: eqInit,",
                "      analyser: null, dataArr: null, connectedEl: null, ctx: null,",
                "      masterGain: null, filters: null, eq32Nodes: null, eqLrL: null, eqLrR: null, limiterNode: null, audioHooked: false",
                "    };",
                "  }",
                "  var st = window.__LIVIA_DSP_STATE__;",
                "  function fmtDb(v){ var n = Number(v || 0); return (n > 0 ? '+' : '') + n.toFixed(1) + ' dB'; }",
                "  function fmtHz(f){ return f >= 1000 ? ((f / 1000).toFixed(f % 1000 === 0 ? 0 : 1) + 'k') : String(f); }",
                "  function dbToLin(db){ return Math.pow(10, Number(db || 0) / 20); }",
                "  function applyAudioParams(){",
                "    try {",
                "      if (st.ctx && st.ctx.state === 'suspended') { st.ctx.resume(); }",
                "      if (st.masterGain && st.ctx) {",
                "        var anySoloActive = !(st.muted.SUB && st.muted.LOW && st.muted.MID && st.muted.HIGH);",
                "        st.masterGain.gain.setTargetAtTime(anySoloActive ? dbToLin(st.masterDb) : 0, st.ctx.currentTime, 0.02);",
                "      }",
                "      if (st.filters && st.ctx) {",
                "        var names = ['SUB','LOW','MID','HIGH'];",
                "        for (var i = 0; i < names.length; i++) {",
                "          var k = names[i];",
                "          if (st.filters[k]) {",
                "            var targetGain = st.muted[k] ? (k === 'SUB' ? -24 : -36) : (st.chDb[k] || 0);",
                "            st.filters[k].gain.setTargetAtTime(targetGain, st.ctx.currentTime, 0.02);",
                "          }",
                "        }",
                "      }",
                "      if (st.eq32Nodes && st.ctx) {",
                "        for (var b = 0; b < st.eq32Nodes.length; b++) {",
                "          if (st.eq32Nodes[b]) st.eq32Nodes[b].gain.setTargetAtTime(st.eq32Db[b] || 0, st.ctx.currentTime, 0.02);",
                "        }",
                "      }",
                "      if (st.eqLrL && st.eqLrR && st.ctx) {",
                "        st.eqLrL.gain.setTargetAtTime(st.masterEqLrDb || 0, st.ctx.currentTime, 0.02);",
                "        st.eqLrR.gain.setTargetAtTime(st.masterEqLrDb || 0, st.ctx.currentTime, 0.02);",
                "      }",
                "      if (st.limiterNode && st.ctx) {",
                "        st.limiterNode.threshold.setTargetAtTime(st.limOn ? Number(st.limThreshDb) : 0.0, st.ctx.currentTime, 0.02);",
                "        st.limiterNode.ratio.setTargetAtTime(st.limOn ? 20.0 : 1.0, st.ctx.currentTime, 0.02);",
                "      }",
                "    } catch (e) {}",
                "  }",
                "  function tryHookAudio(){",
                "    try {",
                "      var vid = document.querySelector('video, audio');",
                "      if (!vid) return;",
                "      if (vid === st.connectedEl && st.audioHooked) { applyAudioParams(); return; }",
                "      var AudioCtx = window.AudioContext || window.webkitAudioContext;",
                "      if (!AudioCtx) return;",
                "      if (!st.ctx) st.ctx = new AudioCtx();",
                "      if (st.ctx.state === 'suspended') st.ctx.resume();",
                "      var src = st.ctx.createMediaElementSource(vid);",
                "      var fSub = st.ctx.createBiquadFilter(); fSub.type = 'lowshelf'; fSub.frequency.value = 95; fSub.gain.value = 0;",
                "      var fLow = st.ctx.createBiquadFilter(); fLow.type = 'lowshelf'; fLow.frequency.value = 240; fLow.gain.value = 0;",
                "      var fMid = st.ctx.createBiquadFilter(); fMid.type = 'peaking'; fMid.frequency.value = 1200; fMid.Q.value = 1.0; fMid.gain.value = 0;",
                "      var fHigh = st.ctx.createBiquadFilter(); fHigh.type = 'highshelf'; fHigh.frequency.value = 4800; fHigh.gain.value = 0;",
                "      var prev = fHigh;",
                "      src.connect(fSub); fSub.connect(fLow); fLow.connect(fMid); fMid.connect(fHigh);",
                "      var eqNodes = [];",
                "      for (var i = 0; i < freqs32.length; i++) {",
                "        var nd = st.ctx.createBiquadFilter(); nd.type = 'peaking'; nd.frequency.value = freqs32[i]; nd.Q.value = 4.2; nd.gain.value = st.eq32Db[i] || 0;",
                "        prev.connect(nd); prev = nd; eqNodes.push(nd);",
                "      }",
                "      var splitter = st.ctx.createChannelSplitter(2);",
                "      var eqL = st.ctx.createBiquadFilter(); eqL.type = 'peaking'; eqL.frequency.value = 1000; eqL.Q.value = 0.7; eqL.gain.value = st.masterEqLrDb || 0;",
                "      var eqR = st.ctx.createBiquadFilter(); eqR.type = 'peaking'; eqR.frequency.value = 1000; eqR.Q.value = 0.7; eqR.gain.value = st.masterEqLrDb || 0;",
                "      var merger = st.ctx.createChannelMerger(2);",
                "      prev.connect(splitter); splitter.connect(eqL, 0); splitter.connect(eqR, 1); eqL.connect(merger, 0, 0); eqR.connect(merger, 0, 1);",
                "      var mGain = st.ctx.createGain(); mGain.gain.value = dbToLin(st.masterDb);",
                "      var comp = st.ctx.createDynamicsCompressor(); comp.threshold.value = st.limOn ? st.limThreshDb : 0; comp.knee.value = 3; comp.ratio.value = st.limOn ? 20 : 1; comp.attack.value = 0.003; comp.release.value = 0.08;",
                "      var an = st.ctx.createAnalyser(); an.fftSize = 256;",
                "      merger.connect(mGain); mGain.connect(comp); comp.connect(an); an.connect(st.ctx.destination);",
                "      st.filters = { SUB: fSub, LOW: fLow, MID: fMid, HIGH: fHigh };",
                "      st.eq32Nodes = eqNodes; st.eqLrL = eqL; st.eqLrR = eqR; st.limiterNode = comp; st.masterGain = mGain;",
                "      st.analyser = an; st.dataArr = new Uint8Array(an.frequencyBinCount); st.connectedEl = vid; st.audioHooked = true;",
                "      applyAudioParams();",
                "    } catch (e) {}",
                "  }",
                "  function readSignal(bandIdx){",
                "    tryHookAudio();",
                "    var vid = document.querySelector('video, audio');",
                "    var playing = vid && !vid.paused && !vid.muted && vid.readyState > 2;",
                "    if (st.analyser && st.dataArr && playing) {",
                "      st.analyser.getByteFrequencyData(st.dataArr);",
                "      var start = bandIdx * 10; var sum = 0, cnt = 0;",
                "      for (var k = start; k < start + 10 && k < st.dataArr.length; k++) { sum += st.dataArr[k]; cnt++; }",
                "      return Math.min(1, (cnt ? (sum / cnt) / 255 : 0) * 1.45);",
                "    }",
                "    if (playing) {",
                "      var t = Date.now() / 140;",
                "      var w = 0.42 + 0.32 * Math.sin(t + bandIdx * 1.3) + 0.18 * Math.cos(t * 1.7 - bandIdx);",
                "      return Math.max(0.08, Math.min(0.95, w));",
                "    }",
                "    return 0.03;",
                "  }",
                "  function applyLimiterCap(pct){",
                "    if (!st.limOn) return pct;",
                "    var cap = Math.max(25, Math.min(98, 100 + (Number(st.limThreshDb) * 3.5)));",
                "    return pct > cap ? cap : pct;",
                "  }",
                "  function setMeter(barEl, clipEl, levelPct){",
                "    if (!barEl || !clipEl) return;",
                "    var p = Math.max(0, Math.min(100, Math.round(applyLimiterCap(levelPct))));",
                "    barEl.style.width = p + '%';",
                "    if (p >= 92) { barEl.style.background = '#ef4444'; clipEl.style.background = '#ef4444'; clipEl.style.color = '#ffffff'; }",
                "    else if (p >= 72) { barEl.style.background = '#f59e0b'; clipEl.style.background = '#2a1818'; clipEl.style.color = '#f87171'; }",
                "    else { barEl.style.background = '#22c55e'; clipEl.style.background = '#2a1818'; clipEl.style.color = '#f87171'; }",
                "  }",
                "  function updateLedVu(cells, pct){",
                "    if (!cells || !cells.length) return;",
                "    var p = Math.max(0, Math.min(100, applyLimiterCap(pct)));",
                "    var activeCount = Math.round((p / 100) * cells.length);",
                "    for (var i = 0; i < cells.length; i++) {",
                "      var on = i < activeCount;",
                "      var ratio = i / cells.length;",
                "      var colorOn = ratio >= 0.8 ? '#ef4444' : (ratio >= 0.6 ? '#f59e0b' : '#22c55e');",
                "      cells[i].style.background = on ? colorOn : '#141a23';",
                "      cells[i].style.boxShadow = (on && ratio >= 0.8) ? ('0 0 5px ' + colorOn) : 'none';",
                "    }",
                "  }",
                "  if (!document.getElementById('livia-rack-root')) {",
                "    var wrap = document.createElement('div'); wrap.id = 'livia-rack-root';",
                "    wrap.style.cssText = 'position:fixed;left:0;right:0;bottom:0;z-index:2147483647;font-family:sans-serif;color:#f3f4f6;';",
                "    var drawer = document.createElement('div'); drawer.id = 'livia-rack-drawer';",
                "    drawer.style.cssText = 'display:' + (st.open ? 'block' : 'none') + ';background:#10141a;border-top:2px solid #f5b041;padding:10px;max-height:56vh;overflow-y:auto;';",
                "    var mRow = document.createElement('div');",
                "    mRow.style.cssText = 'display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:6px;font-size:11px;font-weight:bold;';",
                "    var mTxt = document.createElement('span'); mTxt.textContent = 'MASTER: ' + fmtDb(st.masterDb);",
                "    var mClip = document.createElement('span'); mClip.textContent = 'CLIP';",
                "    mClip.style.cssText = 'background:#2a1818;color:#f87171;border:1px solid #ef4444;border-radius:3px;padding:1px 5px;font-size:9px;';",
                "    var mSl = document.createElement('input'); mSl.type = 'range'; mSl.min = '-12'; mSl.max = '12'; mSl.step = '0.5'; mSl.value = String(st.masterDb);",
                "    mSl.style.cssText = 'flex:1;accent-color:#f5b041;';",
                "    mSl.oninput = function(){ st.masterDb = parseFloat(mSl.value) || 0; mTxt.textContent = 'MASTER: ' + fmtDb(st.masterDb); applyAudioParams(); };",
                "    mRow.appendChild(mTxt); mRow.appendChild(mSl); mRow.appendChild(mClip); drawer.appendChild(mRow);",
                "    var mMeterBg = document.createElement('div'); mMeterBg.style.cssText = 'height:7px;background:#090c10;border:1px solid #263040;border-radius:3px;overflow:hidden;margin-bottom:8px;';",
                "    var mMeterFill = document.createElement('div'); mMeterFill.style.cssText = 'height:100%;width:15%;background:#22c55e;transition:width 70ms linear;';",
                "    mMeterBg.appendChild(mMeterFill); drawer.appendChild(mMeterBg);",
                "    var limBox = document.createElement('div'); limBox.style.cssText = 'background:#161c26;border:1px solid #2b3442;border-radius:5px;padding:6px 8px;margin-bottom:8px;';",
                "    var limTop = document.createElement('div'); limTop.style.cssText = 'display:flex;justify-content:space-between;align-items:center;gap:6px;margin-bottom:4px;font-size:10px;font-weight:bold;';",
                "    var limLbl = document.createElement('span'); limLbl.style.color = '#38bdf8';",
                "    var limBtn = document.createElement('button'); limBtn.type = 'button'; limBtn.style.cssText = 'border:none;border-radius:3px;padding:3px 7px;font-size:9px;font-weight:bold;cursor:pointer;';",
                "    function syncLimUi(){",
                "      limBtn.textContent = st.limOn ? 'LIMITER ON' : 'BYPASS';",
                "      limBtn.style.background = st.limOn ? '#16a34a' : '#4b5563'; limBtn.style.color = '#ffffff';",
                "      limLbl.textContent = (st.limOn ? 'LIMITER THR: ' : 'BYPASS THR: ') + fmtDb(st.limThreshDb);",
                "    }",
                "    syncLimUi();",
                "    limBtn.onclick = function(){ st.limOn = !st.limOn; syncLimUi(); applyAudioParams(); };",
                "    var limSl = document.createElement('input'); limSl.type = 'range'; limSl.min = '-18'; limSl.max = '0'; limSl.step = '0.5'; limSl.value = String(st.limThreshDb); limSl.style.cssText = 'width:100%;accent-color:#38bdf8;';",
                "    limSl.oninput = function(){ st.limThreshDb = parseFloat(limSl.value) || 0; syncLimUi(); applyAudioParams(); };",
                "    limTop.appendChild(limLbl); limTop.appendChild(limBtn); limBox.appendChild(limTop); limBox.appendChild(limSl); drawer.appendChild(limBox);",
                "    var chRow = document.createElement('div'); chRow.style.cssText = 'display:grid;grid-template-columns:repeat(4,1fr);gap:6px;margin-bottom:8px;';",
                "    var chs = ['SUB','LOW','MID','HIGH']; var chEls = {};",
                "    for (var i = 0; i < chs.length; i++) {",
                "      var name = chs[i]; var cBox = document.createElement('div'); cBox.style.cssText = 'background:#181e27;border:1px solid #2b3442;border-radius:5px;padding:5px;text-align:center;display:flex;flex-direction:column;align-items:center;';",
                "      var hdr = document.createElement('div'); hdr.style.cssText = 'width:100%;display:flex;justify-content:space-between;align-items:center;margin-bottom:2px;';",
                "      var cLbl = document.createElement('span'); cLbl.textContent = name; cLbl.style.cssText = 'font-size:10px;font-weight:bold;color:#f5b041;';",
                "      var cClip = document.createElement('span'); cClip.textContent = 'CLIP'; cClip.style.cssText = 'background:#2a1818;color:#f87171;border:1px solid #991b1b;border-radius:2px;padding:0 3px;font-size:8px;font-weight:bold;';",
                "      hdr.appendChild(cLbl); hdr.appendChild(cClip);",
                "      var cDbTxt = document.createElement('div'); cDbTxt.textContent = fmtDb(st.chDb[name] || 0); cDbTxt.style.cssText = '
