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
                "  if (!root || document.getElementById('livia-rack-root')) return;" +
                "  var wrap = document.createElement('div');" +
                "  wrap.id = 'livia-rack-root';" +
                "  wrap.style.cssText = 'position:fixed;left:0;right:0;bottom:0;z-index:2147483647;font-family:sans-serif;color:#f3f4f6;';" +

                "  var drawer = document.createElement('div');" +
                "  drawer.id = 'livia-rack-drawer';" +
                "  drawer.style.cssText = 'display:none;background:#10141a;border-top:2px solid #f5b041;padding:10px;';" +

                "  var mRow = document.createElement('div');" +
                "  mRow.style.cssText = 'display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:8px;font-size:11px;font-weight:bold;';" +
                "  var mTxt = document.createElement('span');" +
                "  mTxt.textContent = 'MASTER: 0.0 dB';" +
                "  var mSl = document.createElement('input');" +
                "  mSl.type = 'range'; mSl.min = '-12'; mSl.max = '12'; mSl.step = '0.5'; mSl.value = '0';" +
                "  mSl.style.cssText = 'flex:1;accent-color:#f5b041;';" +
                "  mSl.oninput = function(){" +
                "    var v = parseFloat(mSl.value) || 0;" +
                "    mTxt.textContent = 'MASTER: ' + (v > 0 ? '+' : '') + v.toFixed(1) + ' dB';" +
                "  };" +
                "  mRow.appendChild(mTxt); mRow.appendChild(mSl);" +
                "  drawer.appendChild(mRow);" +

                "  var chRow = document.createElement('div');" +
                "  chRow.style.cssText = 'display:grid;grid-template-columns:repeat(4,1fr);gap:6px;';" +
                "  var chs = ['SUB','LOW','MID','HIGH'];" +
                "  for (var i = 0; i < chs.length; i++) {" +
                "    var cBox = document.createElement('div');" +
                "    cBox.style.cssText = 'background:#181e27;border:1px solid #2b3442;border-radius:5px;padding:5px;text-align:center;';" +
                "    var cLbl = document.createElement('div');" +
                "    cLbl.textContent = chs[i];" +
                "    cLbl.style.cssText = 'font-size:10px;font-weight:bold;color:#f5b041;margin-bottom:3px;';" +
                "    var cBtn = document.createElement('button');" +
                "    cBtn.type = 'button';" +
                "    cBtn.textContent = 'ON';" +
                "    cBtn.style.cssText = 'width:100%;background:#16a34a;color:#fff;border:none;border-radius:3px;padding:3px 0;font-size:10px;font-weight:bold;';" +
                "    cBtn.onclick = function(){" +
                "      var isOn = this.textContent === 'ON';" +
                "      this.textContent = isOn ? 'MUTE' : 'ON';" +
                "      this.style.background = isOn ? '#dc2626' : '#16a34a';" +
                "    };" +
                "    cBox.appendChild(cLbl); cBox.appendChild(cBtn);" +
                "    chRow.appendChild(cBox);" +
                "  }" +
                "  drawer.appendChild(chRow);" +

                "  var bar = document.createElement('div');" +
                "  bar.id = 'livia-rak-dlms';" +
                "  bar.style.cssText = 'display:flex;justify-content:space-between;align-items:center;background:#151920;color:#f5b041;border-top:2px solid #f5b041;padding:7px 10px;font-size:11px;font-weight:bold;';" +
                "  var title = document.createElement('span');" +
                "  title.textContent = 'LIVIA RAK DLMS';" +
                "  var btn = document.createElement('button');" +
                "  btn.type = 'button';" +
                "  btn.textContent = 'BUKA RACK';" +
                "  btn.style.cssText = 'background:#f5b041;color:#111827;border:none;border-radius:4px;padding:4px 9px;font-size:11px;font-weight:bold;';" +
                "  btn.onclick = function(){" +
                "    var open = drawer.style.display === 'block';" +
                "    drawer.style.display = open ? 'none' : 'block';" +
                "    btn.textContent = open ? 'BUKA RACK' : 'TUTUP RACK';" +
                "  };" +
                "  bar.appendChild(title); bar.appendChild(btn);" +

                "  wrap.appendChild(drawer); wrap.appendChild(bar);" +
                "  root.appendChild(wrap);" +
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
