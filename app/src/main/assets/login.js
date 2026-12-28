(function (user, password) {
  // Fills the router's own login form and presses its button.
  var u = document.querySelector('#txt_Username') || document.querySelector('input[type=text]');
  var p = document.querySelector('#txt_Password') || document.querySelector('input[type=password]');
  if (!u || !p) return false;
  u.value = user;
  p.value = password;
  var b = document.querySelector('#loginbutton') || document.querySelector('#button') ||
    Array.prototype.filter.call(document.querySelectorAll('button,input[type=button],input[type=submit]'),
      function (e) { return /log\s*in/i.test(e.value || e.textContent); })[0];
  if (!b) return false;
  b.click();
  return true;
})
