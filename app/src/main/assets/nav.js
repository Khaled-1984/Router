(function (ids) {
  // Opens a router menu page by clicking its menu entries in order.
  if (!document.getElementById(ids[0])) return false;
  var i = 0, tries = 0;
  function visible(id) {
    var e = document.getElementById(id);
    return e && e.getClientRects().length > 0 ? e : null;
  }
  function step() {
    var j = ids.length - 1;
    while (j > i && !visible(ids[j])) j--;
    if (j > i) i = j;
    var e = visible(ids[i]);
    if (e) {
      if (i === ids.length - 1) {
        var f = document.getElementById('menuIframe');
        try { f.contentDocument.__stale = true; } catch (x) {}
      }
      (document.getElementById('name_' + ids[i]) || e).click();
      i++;
      tries = 0;
      if (i < ids.length) setTimeout(step, i === ids.length - 1 ? 1500 : 700);
    } else if (++tries < 10) {
      setTimeout(step, 500);
    }
  }
  step();
  return true;
})
