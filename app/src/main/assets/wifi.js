(function (op, arg) {
  // Reads and changes the Wi-Fi name and password on the router's WLAN page. The password is never read.
  var frame = document.getElementById('menuIframe'), doc;
  try { doc = frame.contentDocument; } catch (e) { return null; }
  if (!doc) return null;
  if (op === 'mark') { doc.__stale = true; return true; }
  function el(id) { return doc.getElementById(id); }
  function shown(e) { return !!e && e.getClientRects().length > 0; }
  var ssid = el('wlSsid'), apply = el('btnApplySubmit');
  if (doc.__stale || !/WlanBasic\.asp/i.test(doc.location.pathname) || !ssid || !apply || !ssid.value) return null;
  var hasPassword = shown(el('wlWpaPsk')) || shown(el('twlWpaPsk'));
  if (op === 'read') {
    doc.__token = arg;
    return { ssid: ssid.value, password: hasPassword };
  }
  // save: only on the very page that was read
  if (doc.__token !== arg.token || apply.disabled) return false;
  function set(e, value) {
    if (!e) return;
    e.value = value;
    ['input', 'keyup', 'change', 'blur'].forEach(function (n) {
      e.dispatchEvent(new (doc.defaultView.Event)(n, { bubbles: true }));
    });
  }
  if (arg.password && !hasPassword) return false;
  set(ssid, arg.ssid);
  if (arg.password) {
    set(el('wlWpaPsk'), arg.password);
    set(el('twlWpaPsk'), arg.password);
  }
  setTimeout(function () { apply.click(); }, 200);
  return true;
})
