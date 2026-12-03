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
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private String dspScriptCache = null;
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
            String script = getDspScript();
            if (script == null || script.isEmpty()) return;

            String jsonStr = new JSONArray().put(script).toString();
            String jsCode =
                "(function(){" +
                "  try{" +
                "    var code = " + jsonStr + "[0];" +
                "    if(!document.String jsCode =
    "(function(){" +
    "  try{" +
    "    var code = " + jsonStr + "[0];" +
    "    (0, eval)(code);" +
    "  }catch(e){}" +
    "  if(!document.getElementById('livia-rak-dlms') && !document.getElementById('livia-test-badge') && document.body){" +
    "    var b = document.createElement('div');" +
    "    b.id = 'livia-test-badge';" +
    "    b.textContent = 'LIVIA JS ACTIVE (NO RACK)';" +
    "    b.style.cssText = 'position:fixed;left:8px;bottom:64px;z-index:2147483647;background:#d35400;color:#fff;padding:4px 8px;font-size:11px;font-weight:bold;border-radius:4px;';" +
    "    document.body.appendChild(b);" +
    "  }" +
    "})();";('livia-dsp-script')){" +
                "      var s = document.createElement('script');" +
                "      s.id = 'livia-dsp-script';" +
                "      s.textContent = code;" +
                "      (document.head || document.documentElement).appendChild(s);" +
                "    }" +
                "    if(typeof window.__LIVIA_ENSURE_MOUNT__ === 'function'){" +
                "      window.__LIVIA_ENSURE_MOUNT__();" +
                "    }" +
                "  }catch(e){}" +
                "  if(!document.getElementById('livia-rak-dlms') && !document.getElementById('livia-test-badge') && document.body){" +
                "    var b = document.createElement('div');" +
                "    b.id = 'livia-test-badge';" +
                "    b.textContent = 'LIVIA JS ACTIVE (NO RACK)';" +
                "    b.style.cssText = 'position:fixed;left:8px;bottom:64px;z-index:2147483647;background:#d35400;color:#fff;padding:4px 8px;font-size:11px;font-weight:bold;border-radius:4px;';" +
                "    document.body.appendChild(b);" +
                "  }" +
                "})();";

            view.evaluateJavascript(jsCode, null);
        } catch (Exception ignored) {
        }
    }

    private String getDspScript() {
        if (dspScriptCache != null) return dspScriptCache;
        StringBuilder sb = new StringBuilder();
        try (InputStream is = getAssets().open("dsp_inject.js");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            dspScriptCache = sb.toString();
        } catch (IOException e) {
            return null;
        }
        return dspScriptCache;
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
