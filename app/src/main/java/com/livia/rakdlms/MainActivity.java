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
                "  var root = document.body || document.documentElement;" +
                "  if (!root) return;" +
                "  if (!window.__LIVIA_DSP_STATE__) {" +
                "    window.__LIVIA_DSP_STATE__ = {" +
                "      masterDb: 0," +
                "      open: false," +
                "      muted: { SUB:false, LOW:false, MID:false, HIGH:false }," +
                "      chDb: { SUB:0, LOW:0, MID:0, HIGH:0 }," +
                "      analyser: null, dataArr: null, connectedEl: null, ctx: null," +
                "      masterGain: null, filters: null, chGains: null, audioHooked: false" +
                "    };" +
                "  }" +
                "  var st = window.__LIVIA_DSP_STATE__;" +

                "  function fmtDb(v){ return (v > 0 ? '+' : '') + Number(v).toFixed(1) + ' dB'; }" +
                "  function dbToLin(db){ return Math.pow(10, Number(db || 0) / 20); }" +

                "  function applyAudioParams(){" +
                "    try {" +
                "      if (st.ctx && st.ctx.state === 'suspended') { st.ctx.resume(); }" +
                "      if (st.masterGain) {" +
                "        var anySoloActive = !(st.muted.SUB && st.muted.LOW && st.muted.MID && st.muted.HIGH);" +
                "        var mVal = anySoloActive ? dbToLin(st.masterDb) : 0;" +
                "        st.masterGain.gain.setTargetAtTime(mVal, st.ctx.currentTime, 0.02);" +
                "      }" +
                "      if (st.filters && st.chGains) {" +
                "        var names = ['SUB','LOW','MID','HIGH'];" +
                "        for (var i = 0; i < names.length; i++) {" +
                "          var k = names[i];" +
                "          var dbVal = st.muted[k] ? -36 : (st.chDb[k] || 0);" +
                "          if (st.filters[k]) {" +
                "            if (k === 'SUB') {" +
                "              st.filters[k].gain.setTargetAtTime(st.muted[k] ? -24 : (st.chDb[k] || 0), st.ctx.currentTime, 0.02);" +
                "            } else {" +
                "              st.filters[k].gain.setTargetAtTime(dbVal, st.ctx.currentTime, 0.02);" +
                "            }" +
                "          }" +
                "          if (st.chGains[k]) {" +
                "            st.chGains[k].gain.setTargetAtTime(st.muted[k] ? 0 : dbToLin(st.chDb[k] || 0), st.ctx.currentTime, 0.02);" +
                "          }" +
                "        }" +
                "      }" +
                "    } catch (e) {}" +
                "  }" +

                "  function tryHookAudio(){" +
                "    try {" +
                "      var vid = document.querySelector('video, audio');" +
                "      if (!vid) return;" +
                "      if (vid === st.connectedEl && st.audioHooked) { applyAudioParams(); return; }" +
                "      var AudioCtx = window.AudioContext || window.webkitAudioContext;" +
                "      if (!AudioCtx) return;" +
                "      if (!st.ctx) st.ctx = new AudioCtx();" +
                "      if (st.ctx.state === 'suspended') st.ctx.resume();" +
                "      var src = st.ctx.createMediaElementSource(vid);" +

                "      var fSub = st.ctx.createBiquadFilter(); fSub.type = 'lowshelf'; fSub.frequency.value = 95; fSub.gain.value = 0;" +
                "      var fLow = st.ctx.createBiquadFilter(); fLow.type = 'lowshelf'; fLow.frequency.value = 240; fLow.gain.value = 0;" +
                "      var fMid = st.ctx.createBiquadFilter(); fMid.type = 'peaking'; fMid.frequency.value = 1200; fMid.Q.value = 1.0; fMid.gain.value = 0;" +
                "      var fHigh = st.ctx.createBiquadFilter(); fHigh.type = 'highshelf'; fHigh.frequency.value = 4800; fHigh.gain.value = 0;" +

                "      var mGain = st.ctx.createGain(); mGain.gain.value = dbToLin(st.masterDb);" +
                "      var an = st.ctx.createAnalyser(); an.fftSize = 256;" +

                "      src.connect(fSub);" +
                "      fSub.connect(fLow);" +
                "      fLow.connect(fMid);" +
                "      fMid.connect(fHigh);" +
                "      fHigh.connect(mGain);" +
                "      mGain.connect(an);" +
                "      an.connect(st.ctx.destination);" +

                "      st.filters = { SUB: fSub, LOW: fLow, MID: fMid, HIGH: fHigh };" +
                "      st.chGains = { SUB: null, LOW: null, MID: null, HIGH: null };" +
                "      st.masterGain = mGain;" +
                "      st.analyser = an;" +
                "      st.dataArr = new Uint8Array(an.frequencyBinCount);" +
                "      st.connectedEl = vid;" +
                "      st.audioHooked = true;" +
                "      applyAudioParams();" +
                "    } catch (e) {}" +
                "  }" +

                "  function readSignal(bandIdx){" +
                "    tryHookAudio();" +
                "    var vid = document.querySelector('video, audio');" +
                "    var playing = vid && !vid.paused && !vid.muted && vid.readyState > 2;" +
                "    if (st.analyser && st.dataArr && playing) {" +
                "      st.analyser.getByteFrequencyData(st.dataArr);" +
                "      var start = bandIdx * 10;" +
                "      var sum = 0, cnt = 0;" +
                "      for (var k = start; k < start + 10 && k < st.dataArr.length; k++) { sum += st.dataArr[k]; cnt++; }" +
                "      var avg = cnt ? (sum / cnt) / 255 : 0;" +
                "      return Math.min(1, avg * 1.45);" +
                "    }" +
                "    if (playing) {" +
                "      var t = Date.now() / 140;" +
                "      var w = 0.42 + 0.32 * Math.sin(t + bandIdx * 1.3) + 0.18 * Math.cos(t * 1.7 - bandIdx);" +
                "      return Math.max(0.08, Math.min(0.95, w));" +
                "    }" +
                "    return 0.03;" +
                "  }" +

                "  function setMeter(barEl, clipEl, levelPct){" +
                "    if (!barEl || !clipEl) return;" +
                "    var p = Math.max(0, Math.min(100, Math.round(levelPct)));" +
                "    barEl.style.width = p + '%';" +
                "    if (p >= 92) {" +
                "      barEl.style.background = '#ef4444';" +
                "      clipEl.style.background = '#ef4444';" +
                "      clipEl.style.color = '#ffffff';" +
                "    } else if (p >= 72) {" +
                "      barEl.style.background = '#f59e0b';" +
                "      clipEl.style.background = '#2a1818';" +
                "      clipEl.style.color = '#f87171';" +
                "    } else {" +
                "      barEl.style.background = '#22c55e';" +
                "      clipEl.style.background = '#2a1818';" +
                "      clipEl.style.color = '#f87171';" +
                "    }" +
                "  }" +

                "  if (!document.getElementById('livia-rack-root')) {" +
                "    var wrap = document.createElement('div');" +
                "    wrap.id = 'livia-rack-root';" +
                "    wrap.style.cssText = 'position:fixed;left:0;right:0;bottom:0;z-index:2147483647;font-family:sans-serif;color:#f3f4f6;';" +

                "    var drawer = document.createElement('div');" +
                "    drawer.id = 'livia-rack-drawer';" +
                "    drawer.style.cssText = 'display:' + (st.open ? 'block' : 'none') + ';background:#10141a;border-top:2px solid #f5b041;padding:10px;';" +

                "    var mRow = document.createElement('div');" +
                "    mRow.style.cssText = 'display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:6px;font-size:11px;font-weight:bold;';" +
                "    var mTxt = document.createElement('span');" +
                "    mTxt.textContent = 'MASTER: ' + fmtDb(st.masterDb);" +
                "    var mClip = document.createElement('span');" +
                "    mClip.textContent = 'CLIP';" +
                "    mClip.style.cssText = 'background:#2a1818;color:#f87171;border:1px solid #ef4444;border-radius:3px;padding:1px 5px;font-size:9px;';" +
                "    var mSl = document.createElement('input');" +
                "    mSl.type = 'range'; mSl.min = '-12'; mSl.max = '12'; mSl.step = '0.5'; mSl.value = String(st.masterDb);" +
                "    mSl.style.cssText = 'flex:1;accent-color:#f5b041;';" +
                "    mSl.oninput = function(){" +
                "      var v = parseFloat(mSl.value) || 0;" +
                "      st.masterDb = v;" +
                "      mTxt.textContent = 'MASTER: ' + fmtDb(v);" +
                "      applyAudioParams();" +
                "    };" +
                "    mRow.appendChild(mTxt); mRow.appendChild(mSl); mRow.appendChild(mClip);" +
                "    drawer.appendChild(mRow);" +

                "    var mMeterBg = document.createElement('div');" +
                "    mMeterBg.style.cssText = 'height:7px;background:#090c10;border:1px solid #263040;border-radius:3px;overflow:hidden;margin-bottom:8px;';" +
                "    var mMeterFill = document.createElement('div');" +
                "    mMeterFill.style.cssText = 'height:100%;width:15%;background:#22c55e;transition:width 70ms linear;';" +
                "    mMeterBg.appendChild(mMeterFill);" +
                "    drawer.appendChild(mMeterBg);" +

                "    var chRow = document.createElement('div');" +
                "    chRow.style.cssText = 'display:grid;grid-template-columns:repeat(4,1fr);gap:6px;';" +
                "    var chs = ['SUB','LOW','MID','HIGH'];" +
                "    var chEls = {};" +
                "    for (var i = 0; i < chs.length; i++) {" +
                "      var name = chs[i];" +
                "      var cBox = document.createElement('div');" +
                "      cBox.style.cssText = 'background:#181e27;border:1px solid #2b3442;border-radius:5px;padding:5px;text-align:center;display:flex;flex-direction:column;align-items:center;';" +

                "      var hdr = document.createElement('div');" +
                "      hdr.style.cssText = 'width:100%;display:flex;justify-content:space-between;align-items:center;margin-bottom:2px;';" +
                "      var cLbl = document.createElement('span');" +
                "      cLbl.textContent = name;" +
                "      cLbl.style.cssText = 'font-size:10px;font-weight:bold;color:#f5b041;';" +
                "      var cClip = document.createElement('span');" +
                "      cClip.textContent = 'CLIP';" +
                "      cClip.style.cssText = 'background:#2a1818;color:#f87171;border:1px solid #991b1b;border-radius:2px;padding:0 3px;font-size:8px;font-weight:bold;';" +
                "      hdr.appendChild(cLbl); hdr.appendChild(cClip);" +

                "      var cDbTxt = document.createElement('div');" +
                "      cDbTxt.textContent = fmtDb(st.chDb[name] || 0);" +
                "      cDbTxt.style.cssText = 'font-size:9px;color:#cbd5e1;margin-bottom:4px;';" +

                "      var faderArea = document.createElement('div');" +
                "      faderArea.style.cssText = 'width:100%;height:92px;display:flex;justify-content:center;align-items:center;background:#10151d;border:1px solid #232c3a;border-radius:4px;margin-bottom:5px;padding:4px 0;box-sizing:border-box;';" +

                "      var vFader = document.createElement('input');" +
                "      vFader.type = 'range';" +
                "      vFader.min = '-12';" +
                "      vFader.max = '12';" +
                "      vFader.step = '0.5';" +
                "      vFader.value = String(st.chDb[name] || 0);" +
                "      vFader.style.cssText = 'writing-mode:vertical-lr;direction:rtl;height:80px;width:24px;accent-color:#f5b041;cursor:pointer;';" +
                "      faderArea.appendChild(vFader);" +

                "      var meterBg = document.createElement('div');" +
                "      meterBg.style.cssText = 'width:100%;height:6px;background:#090c10;border:1px solid #263040;border-radius:2px;overflow:hidden;margin-bottom:5px;';" +
                "      var meterFill = document.createElement('div');" +
                "      meterFill.style.cssText = 'height:100%;width:10%;background:#22c55e;transition:width 70ms linear;';" +
                "      meterBg.appendChild(meterFill);" +

                "      var cBtn = document.createElement('button');" +
                "      cBtn.type = 'button';" +
                "      var isMuted = !!st.muted[name];" +
                "      cBtn.textContent = isMuted ? 'MUTE' : 'ON';" +
                "      cBtn.style.cssText = 'width:100%;background:' + (isMuted ? '#dc2626' : '#16a34a') + ';color:#fff;border:none;border-radius:3px;padding:3px 0;font-size:10px;font-weight:bold;';" +

                "      (function(chKey, faderEl, dbEl, btnRef){" +
                "        faderEl.oninput = function(){" +
                "          var v = parseFloat(faderEl.value) || 0;" +
                "          st.chDb[chKey] = v;" +
                "          dbEl.textContent = fmtDb(v);" +
                "          applyAudioParams();" +
                "        };" +
                "        btnRef.onclick = function(){" +
                "          var nextMute = !st.muted[chKey];" +
                "          st.muted[chKey] = nextMute;" +
                "          btnRef.textContent = nextMute ? 'MUTE' : 'ON';" +
                "          btnRef.style.background = nextMute ? '#dc2626' : '#16a34a';" +
                "          applyAudioParams();" +
                "        };" +
                "      })(name, vFader, cDbTxt, cBtn);" +

                "      cBox.appendChild(hdr);" +
                "      cBox.appendChild(cDbTxt);" +
                "      cBox.appendChild(faderArea);" +
                "      cBox.appendChild(meterBg);" +
                "      cBox.appendChild(cBtn);" +
                "      chRow.appendChild(cBox);" +
                "      chEls[name] = { fill: meterFill, clip: cClip };" +
                "    }" +
                "    drawer.appendChild(chRow);" +

                "    var bar = document.createElement('div');" +
                "    bar.id = 'livia-rak-dlms';" +
                "    bar.style.cssText = 'display:flex;justify-content:space-between;align-items:center;background:#151920;color:#f5b041;border-top:2px solid #f5b041;padding:7px 10px;font-size:11px;font-weight:bold;';" +
                "    var title = document.createElement('span');" +
                "    title.textContent = 'LIVIA RAK DLMS';" +
                "    var btn = document.createElement('button');" +
                "    btn.type = 'button';" +
                "    btn.textContent = st.open ? 'TUTUP RACK' : 'BUKA RACK';" +
                "    btn.style.cssText = 'background:#f5b041;color:#111827;border:none;border-radius:4px;padding:4px 9px;font-size:11px;font-weight:bold;';" +
                "    btn.onclick = function(){" +
                "      st.open = drawer.style.display !== 'block';" +
                "      drawer.style.display = st.open ? 'block' : 'none';" +
                "      btn.textContent = st.open ? 'TUTUP RACK' : 'BUKA RACK';" +
                "    };" +
                "    bar.appendChild(title); bar.appendChild(btn);" +

                "    wrap.appendChild(drawer); wrap.appendChild(bar);" +
                "    root.appendChild(wrap);" +

                "    if (!window.__LIVIA_METER_TIMER__) {" +
                "      window.__LIVIA_METER_TIMER__ = setInterval(function(){" +
                "        var masterScale = Math.pow(10, st.masterDb / 20);" +
                "        var masterSig = readSignal(1) * masterScale;" +
                "        setMeter(mMeterFill, mClip, masterSig * 85);" +
                "        var weights = [1.25, 1.05, 1.0, 0.9];" +
                "        for (var j = 0; j < chs.length; j++) {" +
                "          var kName = chs[j];" +
                "          var ref = chEls[kName];" +
                "          if (!ref) continue;" +
                "          if (st.muted[kName]) {" +
                "            setMeter(ref.fill, ref.clip, 0);" +
                "          } else {" +
                "            var chScale = Math.pow(10, (st.chDb[kName] || 0) / 20);" +
                "            var chLvl = readSignal(j) * masterScale * chScale * weights[j] * 85;" +
                "            setMeter(ref.fill, ref.clip, chLvl);" +
                "          }" +
                "        }" +
                "      }, 85);" +
                "    }" +
                "  }" +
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
