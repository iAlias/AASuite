/*
 * The car has its own keyboard, outside the page. This tells the app when a
 * tap has put the cursor in a text field, and later types the text there.
 * Evaluated on demand, as a function of (action, argument):
 *
 *   'before'          remembers where the cursor is, right before a tap
 *   'after', [x, y]   the field that tap chose, or null; x and y go 0 to 1
 *   'type', text      fills the field in, and submits it if it stands alone
 */
(function (action, argument) {
  'use strict';

  var TEXT = /^(|text|search|email|url|tel|number|password)$/i;

  function isText(e) {
    if (!e || e.readOnly || e.disabled) return false;
    return e.isContentEditable || e.tagName === 'TEXTAREA' ||
      (e.tagName === 'INPUT' && TEXT.test(e.type));
  }

  function cursor() {
    var e = document.activeElement;
    for (;;) {
      var inner = null;
      if (e && e.shadowRoot) {
        inner = e.shadowRoot.activeElement;
      } else if (e && e.tagName === 'IFRAME') {
        // Frames of another site stay out of reach.
        try { inner = e.contentDocument.activeElement; } catch (denied) { /* as said */ }
      }
      if (!inner) return isText(e) ? e : null;
      e = inner;
    }
  }

  function contains(e, point) {
    var view = window.visualViewport;
    var x = view.offsetLeft + point[0] * view.width;
    var y = view.offsetTop + point[1] * view.height;
    var box = e.getBoundingClientRect();
    return x >= box.left && x <= box.right && y >= box.top && y <= box.bottom;
  }

  /** A search box or a password ends the form; an e-mail address does not. */
  function standsAlone(e) {
    if (e.type === 'password' || e.type === 'search') return true;
    if (!e.form) return /^(searchbox|combobox)$/.test(e.getAttribute('role') || '');
    var fields = Array.prototype.filter.call(e.form.elements, function (other) {
      return isText(other) && other.offsetParent !== null;
    });
    return fields.length === 1;
  }

  var field = cursor();

  if (action === 'before') {
    window.__aaCursor = field;
    return null;
  }

  if (action === 'after') {
    // Many pages leave the cursor in the search box for good, so a tap only
    // counts when it moved the cursor or landed on the field itself.
    if (!field || (field === window.__aaCursor && !contains(field, argument))) return null;
    var secret = field.type === 'password';
    return { secret: secret, value: secret ? '' : (field.value || field.textContent || '') };
  }

  if (!field) return false;
  if (field.isContentEditable) {
    field.textContent = argument;
  } else {
    // Frameworks shadow the property on the element to watch it; going
    // through the prototype makes them see the change as the user's.
    Object.getOwnPropertyDescriptor(Object.getPrototypeOf(field), 'value').set.call(field, argument);
  }
  field.dispatchEvent(new Event('input', { bubbles: true }));
  field.dispatchEvent(new Event('change', { bubbles: true }));
  if (field.isContentEditable || !standsAlone(field)) return true;

  var enter = { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true, cancelable: true };
  var unhandled = field.dispatchEvent(new KeyboardEvent('keydown', enter));
  field.dispatchEvent(new KeyboardEvent('keyup', enter));
  if (unhandled && field.form) field.form.requestSubmit();
  return true;
})
