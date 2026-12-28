(function () {
  // Lists the names of the controls on the open router page. Values and page text are never read.
  var out = [];
  function walk(win, path) {
    try {
      var doc = win.document;
      out.push('# ' + path + ' ' + win.location.pathname);
      Array.prototype.forEach.call(doc.querySelectorAll('input,select,button'), function (e) {
        if (e.type === 'hidden') return;
        out.push(e.tagName.toLowerCase() + ' ' + (e.type || '') + ' id=' + e.id + ' name=' + e.name);
      });
      var frames = doc.querySelectorAll('iframe,frame');
      for (var i = 0; i < frames.length; i++) walk(frames[i].contentWindow, path + '/' + (frames[i].id || i));
    } catch (e) {}
  }
  walk(window, 'top');
  return out.join('\n');
})()
