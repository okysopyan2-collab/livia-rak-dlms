(function () {
  function mountTestRack() {
    var root = document.body || document.documentElement;
    if (!root) return;

    var oldBadge = document.getElementById('livia-test-badge');
    if (oldBadge && oldBadge.parentNode) {
      oldBadge.parentNode.removeChild(oldBadge);
    }

    if (document.getElementById('livia-rak-dlms')) return;

    var bar = document.createElement('div');
    bar.id = 'livia-rak-dlms';
    bar.textContent = 'LIVIA RAK DLMS - TEST PANEL OK';
    bar.style.cssText =
      'position:fixed;left:0;right:0;bottom:0;z-index:2147483647;' +
      'background:#151920;color:#f5b041;border-top:2px solid #f5b041;' +
      'padding:10px;font-size:12px;font-weight:bold;text-align:center;';

    root.appendChild(bar);
  }

  window.__LIVIA_ENSURE_MOUNT__ = mountTestRack;
  mountTestRack();
  setInterval(mountTestRack, 1000);
})();
