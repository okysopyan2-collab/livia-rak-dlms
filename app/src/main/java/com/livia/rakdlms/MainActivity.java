private void injectDspScript(WebView view) {
        if (view == null) return;
        String script = getDspScript();
        if (script == null || script.isEmpty()) return;

        String escaped = script
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\r", "")
            .replace("\n", "\\n")
            .replace("</script>", "<\\/script>");

        String js = "(function(){" +
            "try{" +
            "  if(!document.getElementById('livia-dsp-script')){" +
            "    var s=document.createElement('script');" +
            "    s.id='livia-dsp-script';" +
            "    s.textContent='" + escaped + "';" +
            "    (document.head||document.documentElement).appendChild(s);" +
            "  }" +
            "  if(typeof window.__LIVIA_ENSURE_MOUNT__==='function'){" +
            "    window.__LIVIA_ENSURE_MOUNT__();" +
            "  }" +
            "}catch(e){}" +
            "if(!document.getElementById('livia-rak-dlms') && !document.getElementById('livia-test-badge') && document.body){" +
            "  var b=document.createElement('div');" +
            "  b.id='livia-test-badge';" +
            "  b.textContent='LIVIA JS ACTIVE (NO RACK)';" +
            "  b.style.cssText='position:fixed;left:8px;bottom:64px;z-index:2147483647;background:#d35400;color:#fff;padding:4px 8px;font-size:11px;font-weight:bold;border-radius:4px;';" +
            "  document.body.appendChild(b);" +
            "}" +
            "})();";

        view.evaluateJavascript(js, null);
    }
