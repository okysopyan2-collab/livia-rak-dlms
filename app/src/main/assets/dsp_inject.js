private void injectDspScript(WebView view) {
    if (view == null) return;
    try {
        String script = getDspScript();
        String debugTag = (script == null) ? "ASSET_NULL" : (script.trim().isEmpty() ? "ASSET_EMPTY" : "ASSET_OK_" + script.length());
        String tagJson = new org.json.JSONArray().put(debugTag).toString();
        String scriptJson = new org.json.JSONArray().put(script == null ? "" : script).toString();

        String js =
            "(function(){" +
            "  var tag = " + tagJson + "[0];" +
            "  var raw = " + scriptJson + "[0];" +
            "  var info = document.getElementById('livia-dbg');" +
            "  if(!info && document.body){" +
            "    info = document.createElement('div');" +
            "    info.id = 'livia-dbg';" +
            "    info.style.cssText = 'position:fixed;right:8px;bottom:64px;z-index:2147483647;background:#111;color:#0f0;border:1px solid #0f0;padding:3px 6px;font-size:10px;font-weight:bold;';" +
            "    document.body.appendChild(info);" +
            "  }" +
            "  if(info){ info.textContent = tag; }" +
            "  if(raw){" +
            "    try { (0, eval)(raw); } catch(e) { if(info) info.textContent = tag + '_ERR'; }" +
            "  }" +
            "})();";

        view.evaluateJavascript(js, null);
    } catch (Exception ignored) {
    }
}
