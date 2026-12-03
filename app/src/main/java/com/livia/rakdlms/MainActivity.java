private void injectDspScript(WebView view) {
    if (view == null) return;
    try {
        String jsCode =
            "(function(){" +
            "  var oldBadge = document.getElementById('livia-test-badge');" +
            "  if(oldBadge && oldBadge.parentNode){ oldBadge.parentNode.removeChild(oldBadge); }" +
            "  var target = document.body || document.documentElement;" +
            "  if(target && !document.getElementById('livia-rak-dlms')){" +
            "    var bar = document.createElement('div');" +
            "    bar.id = 'livia-rak-dlms';" +
            "    bar.textContent = 'LIVIA RAK DLMS - TEST PANEL OK';" +
            "    bar.style.cssText = 'position:fixed;left:0;right:0;bottom:0;z-index:2147483647;background:#151920;color:#f5b041;border-top:2px solid #f5b041;padding:10px;font-size:12px;font-weight:bold;text-align:center;';" +
            "    target.appendChild(bar);" +
            "  }" +
            "})();";
        view.evaluateJavascript(jsCode, null);
    } catch (Exception ignored) {
    }
}
