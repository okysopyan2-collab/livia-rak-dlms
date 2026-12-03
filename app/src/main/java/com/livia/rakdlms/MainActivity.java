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
            String rackJs =
                "(function(){" +
                "  if (window.__LIVIA_RACK_INIT__) {" +
                "    if (typeof window.__LIVIA_ENSURE_RACK__ === 'function') window.__LIVIA_ENSURE_RACK__();" +
                "    return;" +
                "  }" +
                "  window.__LIVIA_RACK_INIT__ = true;" +

                "  var state = {" +
                "    open: false," +
                "    masterDb: 0.0," +
                "    limDb: -1.0," +
                "    limOn: true," +
                "    ch: {" +
                "      SUB:  { db: 0.0, mute: false }," +
                "      LOW:  { db: 0.0, mute: false }," +
                "      MID:  { db: 0.0, mute: false }," +
                "      HIGH: { db: 0.0, mute: false }" +
                "    }" +
                "  };" +

                "  function fmtDb(v){ return (v > 0 ? '+' : '') + v.toFixed(1) + ' dB'; }" +

                "  function buildRack(){" +
                "    var oldTest = document.getElementById('livia-rak-dlms');" +
                "    if (oldTest && oldTest.parentNode) oldTest.parentNode.removeChild(oldTest);" +
                "    var oldBadge = document.getElementById('livia-test-badge');" +
                "    if (oldBadge && oldBadge.parentNode) oldBadge.parentNode.removeChild(oldBadge);" +

                "    var root = document.body || document.documentElement;" +
                "    if (!root || document.getElementById('livia-rack-root')) return;" +

                "    var wrap = document.createElement('div');" +
                "    wrap.id = 'livia-rack-root';" +
                "    wrap.style.cssText = 'position:fixed;left:0;right:0;bottom:0;z-index:2147483647;font-family:sans-serif;color:#f3f4f6;pointer-events:auto;';" +

                "    var drawer = document.createElement('div');" +
                "    drawer.id = 'livia-rack-drawer';" +
                "    drawer.style.cssText = 'display:' + (state.open ? 'block' : 'none') + ';background:#10141a;border-top:2px solid #f5b041;padding:10px;box-shadow:0 -6px 20px rgba(0,0,0,0.65);max-height:52vh;overflow-y:auto;';" +

                "    var topRow = document.createElement('div');" +
                "    topRow.style.cssText = 'display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:10px;flex-wrap:wrap;';" +

                "    var masterBox = document.createElement('div');" +
                "    masterBox.style.cssText = 'flex:1;min-width:140px;background:#181e27;border:1px solid #2b3442;border-radius:6px;padding:6px 8px;';" +
                "    var masterLbl = document.createElement('div');" +
                "    masterLbl.style.cssText = 'display:flex;justify-content:space-between;font-size:11px;font-weight:bold;color:#f5b041;margin-bottom:4px;';" +
                "    var mText = document.createElement('span'); mText.textContent = 'MASTER LR';" +
                "    var mVal = document.createElement('span'); mVal.id = 'livia-master-val'; mVal.textContent = fmtDb(state.masterDb);" +
                "    masterLbl.appendChild(mText); masterLbl.appendChild(mVal);" +
                "    var mSlider = document.createElement('input');" +
                "    mSlider.type = 'range'; mSlider.min = '-12'; mSlider.max = '12'; mSlider.step = '0.5'; mSlider.value = String(state.masterDb);" +
                "    mSlider.style.cssText = 'width:100%;accent-color:#f5b041;';" +
                "    mSlider.oninput = function(){ state.masterDb = parseFloat(this.value); mVal.textContent = fmtDb(state.masterDb); };" +
                "    masterBox.appendChild(masterLbl); masterBox.appendChild(mSlider);" +

                "    var limBox = document.createElement('div');" +
                "    limBox.style.cssText = 'flex:1;min-width:140px;background:#181e27;border:1px solid #2b3442;border-radius:6px;padding:6px 8px;';" +
                "    var limTop = document.createElement('div');" +
                "    limTop.style.cssText = 'display:flex;justify-content:space-between;align-items:center;font-size:11px;font-weight:bold;margin-bottom:4px;';" +
                "    var lVal = document.createElement('span'); lVal.id = 'livia-lim-val'; lVal.style.color = '#38bdf8'; lVal.textContent = 'LIM ' + fmtDb(state.limDb);" +
                "    var lBtn = document.createElement('button');" +
                "    lBtn.type = 'button';" +
                "    function syncLimBtn(){ lBtn.textContent = state.limOn ? 'LIM ON' : 'BYPASS'; lBtn.style.cssText = 'border:none;border-radius:4px;padding:2px 7px;font-size:10px;font-weight:bold;cursor:pointer;background:' + (state.limOn ? '#16a34a' : '#374151') + ';color:#fff;'; }" +
                "    syncLimBtn();" +
                "    lBtn.onclick = function(){ state.limOn = !state.limOn; syncLimBtn(); };" +
                "    limTop.appendChild(lVal); limTop.appendChild(lBtn);" +
                "    var lSlider = document.createElement('input');" +
                "    lSlider.type = 'range'; lSlider.min = '-12'; lSlider.max = '0'; lSlider.step = '0.5'; lSlider.value = String(state.limDb);" +
                "    lSlider.style.cssText = 'width:100%;accent-color:#38bdf8;';" +
                "    lSlider.oninput = function(){ state.limDb = parseFloat(this.value); lVal.textContent = 'LIM ' + fmtDb(state.limDb); };" +
                "    limBox.appendChild(limTop); limBox.appendChild(lSlider);" +

                "    topRow.appendChild(masterBox); topRow.appendChild(limBox);" +
                "    drawer.appendChild(topRow);" +

                "    var grid = document.createElement('div');" +
                "    grid.style.cssText = 'display:grid;grid-template-columns:repeat(4,1fr);gap:6px;';" +
                "    var names = ['SUB','LOW','MID','HIGH'];" +
                "    for (var i = 0; i < names.length; i++) {" +
                "      (function(chName){" +
                "        var cState = state.ch[chName];" +
                "        var card = document.createElement('div');" +
                "        card.style.cssText = 'background:#181e27;border:1px solid #2b3442;border-radius:6px;padding:6px;text-align:center;';" +
                "        var title = document.createElement('div');" +
                "        title.textContent = chName;" +
                "        title.style.cssText = 'font-size:11px;font-weight:bold;color:#f5b041;';" +
                "        var dbTxt = document.createElement('div');" +
                "        dbTxt.textContent = fmtDb(cState.db);" +
                "        dbTxt.style.cssText = 'font-size:10px;color:#cbd5e1;margin:2px 0 4px;';" +
                "        var meterWrap = document.createElement('div');" +
                "        meterWrap.style.cssText = 'height:5px;background:#0b0e13;border-radius:3px;overflow:hidden;margin-bottom:6px;';" +
                "        var meterBar = document.createElement('div');" +
                "        meterBar.className = 'livia-ch-meter';" +
                "        meterBar.dataset.ch = chName;" +
                "        meterBar.style.cssText = 'height:100%;width:45%;background:#22c55e;transition:width 120ms;';" +
                "        meterWrap.appendChild(meterBar);" +
                "        var sl = document.createElement('input');" +
                "        sl.type = 'range'; sl.min = '-12'; sl.max = '12'; sl.step = '0.5'; sl.value = String(cState.db);" +
                "        sl.style.cssText = 'width:100%;accent-color:#f5b041;margin-bottom:4px;';" +
                "        sl.oninput = function(){ cState.db = parseFloat(this.value); dbTxt.textContent = fmtDb(cState.db); };" +
                "        var mBtn = document.createElement('button');" +
                "        mBtn.type = 'button';" +
                "        function syncMute(){ mBtn.textContent = cState.mute ? 'MUTED' : 'ACTIVE'; mBtn.style.cssText = 'width:100%;border:none;border-radius:4px;padding:3px 0;font-size:10px;font-weight:bold;cursor:pointer;background:' + (cState.mute ? '#dc2626' : '#263040') + ';color:#fff;'; }" +
                "        syncMute();" +
                "        mBtn.onclick = function(){ cState.mute = !cState.mute; syncMute(); };" +
                "        card.appendChild(title); card.appendChild(dbTxt); card.appendChild(meterWrap); card.appendChild(sl); card.appendChild(mBtn);" +
                "        grid.appendChild(card);" +
                "      })(names[i]);" +
                "    }" +
                "    drawer.appendChild(grid);" +

                "    var bar = document.createElement('div');" +
                "    bar.id = 'livia-rak-dlms';" +
                "    bar.style.cssText = 'display:flex;justify-content:space-between;align-items:center;background:#151920;color:#f5b041;border-top:2px solid #f5b041;padding:6px 10px;font-size:11px;font-weight:bold;';" +

                "    var leftInfo = document.createElement('span');" +
                "    leftInfo.textContent = 'LIVIA RAK DLMS  4-WAY+SUB';" +

                "    var btnGroup = document.createElement('div');" +
                "    btnGroup.style.cssText = 'display:flex;gap:6px;';" +

                "    var toggleBtn = document.createElement('button');" +
                "    toggleBtn.type = 'button';" +
                "    function syncToggle(){ toggleBtn.textContent = state.open ? 'TUTUP RACK' : 'BUKA RACK'; }" +
                "    syncToggle();" +
                "    toggleBtn.style.cssText = 'background:#f5b041;color:#111827;border:none;border-radius:4px;padding:4px 9px;font-size:11px;font-weight:bold;cursor:pointer;';" +
                "    toggleBtn.onclick = function(){" +
                "      state.open = !state.open;" +
                "      drawer.style.display = state.open ? 'block' : 'none';" +
                "      syncToggle();" +
                "    };" +

                "    btnGroup.appendChild(toggleBtn);" +
                "    bar.appendChild(leftInfo);" +
                "    bar.appendChild(btnGroup);" +

                "    wrap.appendChild(drawer);" +
                "    wrap.appendChild(bar);" +
                "    root.appendChild(wrap);" +
                "  }" +

                "  function animateMeters(){" +
                "    var meters = document.querySelectorAll('.livia-ch-meter');" +
                "    for (var i = 0; i < meters.length; i++) {" +
                "      var chName = meters[i].dataset.ch;" +
                "      var cState = state.ch[chName];" +
                "      if (!cState || cState.mute) {" +
                "        meters[i].style.width = '0%';" +
                "      } else {" +
                "        var base = 35 + Math.random() * 45 + (cState.db * 2);" +
                "        if (base < 5) base = 5;" +
                "        if (base > 98) base = 98;" +
                "        meters[i].style.width = base.toFixed(0) + '%';" +
                "        meters[i].style.background = base > 85 ? '#ef4444' : (base > 65 ? '#f59e0b' : '#22c55e');" +
                "      }" +
                "    }" +
                "  }" +

                "  window.__LIVIA_ENSURE_RACK__ = buildRack;" +
                "  buildRack();" +
                "  setInterval(function(){ buildRack(); animateMeters(); }, 800);" +
                "})();";

            String jsonArr = new JSONArray().put(rackJs).toString();
            String evalCmd = "(function(){ try { (0, eval)(" + jsonArr + "[0]); } catch(e) {} })();";
            view.evaluateJavascript(evalCmd, null);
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
