// Virtual mouse and touchpad for the browser build.
//
// This is a web replacement for the Android port's native VirtualMouse overlay. A
// browser cannot inject OS-level input, so this moves a cursor inside the page and
// dispatches pointer and wheel events to the EffectCraft canvas. It is off by
// default: tap the mint mouse button to open the touchpad.
(function () {
  'use strict';

  var state = {
    open: false,
    x: 0,
    y: 0,
    sensitivity: 1.0,
    scale: 1.0,
    grab: false,
    held: 0,
    fullPad: false,
    tapDrag: false,
    lastTapUp: 0,
    panelX: 0,
    panelY: 0
  };

  var els = null;
  var raf = 0;
  var statusTimer = 0;
  var isIOS = /iPhone|iPad|iPod/i.test(navigator.userAgent)
    || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);

  var pointers = new Map();
  var twoFinger = false;
  var twoMoved = false;
  var lastScrollY = null;
  var headerDrag = null;
  var toggleDrag = null;

  function clamp(value, min, max) {
    return Math.max(min, Math.min(max, value));
  }

  function getCanvas() {
    return document.getElementById('effectcraft_canvas') || document.querySelector('canvas');
  }

  function setStatus(text) {
    if (!els) return;
    els.status.textContent = text;
    clearTimeout(statusTimer);
    statusTimer = setTimeout(function () {
      els.status.textContent = state.grab ? 'GRAB' : 'READY';
    }, 240);
  }

  function refreshCursorAccent() {
    if (!els || !els.cursorPath) return;
    var color = '#ffffff';
    if (state.held & 1) color = '#8cffce';
    else if (state.held & 2) color = '#ffd479';
    els.cursorPath.setAttribute('fill', color);
  }

  function buttonForMask(mask) {
    return mask === 2 ? 2 : mask === 4 ? 1 : 0;
  }

  function pressButton(mask) {
    if (state.held & mask) return;
    if (state.held === 0) firePointer('pointermove', -1, 0);
    state.held |= mask;
    firePointer('pointerdown', buttonForMask(mask), state.held);
    refreshCursorAccent();
  }

  function releaseButton(mask) {
    if (!(state.held & mask)) return;
    state.held &= ~mask;
    firePointer('pointerup', buttonForMask(mask), state.held);
    if (state.held === 0) firePointer('pointermove', -1, 0);
    refreshCursorAccent();
  }

  function releaseAll() {
    if (state.held) {
      state.held = 0;
      firePointer('pointerup', 0, 0);
      refreshCursorAccent();
    }
    state.grab = false;
    state.tapDrag = false;
    state.lastTapUp = 0;
    if (els) {
      els.grab.classList.remove('active');
      els.grab.textContent = 'Grab';
    }
  }

  function resetCursor() {
    state.x = window.innerWidth / 2;
    state.y = window.innerHeight / 2;
    renderCursor();
    try {
      localStorage.setItem('ec_mouse_x', String(state.x));
      localStorage.setItem('ec_mouse_y', String(state.y));
    } catch (_) {}
  }

  function renderCursor() {
    if (!els || raf) return;
    raf = requestAnimationFrame(function () {
      raf = 0;
      els.cursor.style.transform =
        'translate3d(' + state.x + 'px, ' + state.y + 'px, 0) scale(' + state.scale + ')';
      els.pos.textContent = Math.round(state.x) + ', ' + Math.round(state.y);
    });
  }

  function clampCursor() {
    var margin = 3 * state.scale;
    state.x = clamp(state.x, margin, Math.max(margin, window.innerWidth - margin));
    state.y = clamp(state.y, margin, Math.max(margin, window.innerHeight - margin));
    renderCursor();
  }

  function firePointer(type, button, buttons) {
    var target = getCanvas();
    if (!target) return;
    var event;
    try {
      event = new PointerEvent(type, {
        bubbles: true,
        cancelable: true,
        composed: true,
        view: window,
        clientX: state.x,
        clientY: state.y,
        screenX: state.x,
        screenY: state.y,
        pointerId: 1,
        pointerType: 'mouse',
        isPrimary: true,
        button: button,
        buttons: buttons,
        width: 1,
        height: 1,
        pressure: buttons ? 0.5 : 0
      });
    } catch (_) {
      return;
    }
    try {
      target.dispatchEvent(event);
    } catch (_) {}
  }

  function sendControl(method, params) {
    if (!(window.effectcraft && typeof window.effectcraft.request === 'function')) return null;
    try {
      return window.effectcraft.request(method, params);
    } catch (_) {
      return null;
    }
  }

  var lastControlMove = 0;
  var controlMoveTimer = 0;

  function moveControl() {
    // Hover requests are the heaviest part of the control channel: on iOS the click itself carries
    // the coordinates, so skip them and keep dragging the local cursor smooth.
    if (isIOS) return;
    if (!(window.effectcraft && typeof window.effectcraft.request === 'function')) return;
    var now = performance.now();
    if (now - lastControlMove < 80) {
      if (!controlMoveTimer) {
        controlMoveTimer = setTimeout(function () {
          controlMoveTimer = 0;
          moveControl();
        }, 40);
      }
      return;
    }
    lastControlMove = now;
    var p = sendControl('ui.move', { x: state.x, y: state.y });
    if (p && p.catch) p.catch(function () {});
  }

  function fireWheel(deltaY) {
    var p = sendControl('ui.scroll', { x: state.x, y: state.y, dy: deltaY, unit: 'line', source: 'wheel' });
    if (p) {
      if (p.catch) p.catch(function () {});
      return;
    }
    var target = getCanvas();
    if (!target) return;
    try {
      target.dispatchEvent(new WheelEvent('wheel', {
        bubbles: true,
        cancelable: true,
        composed: true,
        view: window,
        clientX: state.x,
        clientY: state.y,
        screenX: state.x,
        screenY: state.y,
        deltaX: 0,
        deltaY: deltaY,
        deltaMode: 0
      }));
    } catch (_) {}
  }

  function moveCursor(dx, dy) {
    var margin = 3;
    state.x = clamp(state.x + dx * state.sensitivity, margin, Math.max(margin, window.innerWidth - margin));
    state.y = clamp(state.y + dy * state.sensitivity, margin, Math.max(margin, window.innerHeight - margin));
    renderCursor();
    moveControl();
    if (state.held) firePointer('pointermove', -1, state.held);
  }

  function clickSynthetic(button) {
    var mask = button === 0 ? 1 : button === 2 ? 2 : 4;
    if (state.held & mask) {
      releaseButton(mask);
      return;
    }
    pressButton(mask);
    setTimeout(function () {
      releaseButton(mask);
    }, 28);
    setStatus(button === 0 ? 'LMB' : button === 2 ? 'RMB' : 'MMB');
  }

  function clickAt(button) {
    var mask = button === 0 ? 1 : button === 2 ? 2 : 4;
    if (state.held & mask) {
      releaseButton(mask);
      return;
    }
    var name = button === 2 ? 'right' : button === 1 ? 'middle' : 'left';
    var p = sendControl('ui.click', { x: state.x, y: state.y, button: name, count: 1 });
    if (p) {
      if (p.catch) p.catch(function () {
        state.held &= ~mask;
        refreshCursorAccent();
        clickSynthetic(button);
      });
      state.held |= mask;
      refreshCursorAccent();
      setTimeout(function () {
        state.held &= ~mask;
        refreshCursorAccent();
      }, 90);
      setStatus(button === 0 ? 'LMB' : button === 2 ? 'RMB' : 'MMB');
      return;
    }
    clickSynthetic(button);
  }

  function setGrab(on) {
    if (state.grab === on) return;
    state.grab = on;
    els.grab.classList.toggle('active', on);
    els.grab.textContent = 'Grab';
    if (on) {
      pressButton(1);
      els.status.textContent = 'GRAB';
    } else {
      releaseButton(1);
      els.status.textContent = 'READY';
    }
  }

  function setFullPad(on) {
    state.fullPad = on;
    if (!state.open) setOpen(true);
    els.fullPad.classList.toggle('open', on);
    els.panel.classList.toggle('ec-mouse-panel-hidden', on);
    els.full.classList.toggle('active', on);
    els.full.textContent = on ? 'FullPad*' : 'FullPad';
    try {
      localStorage.setItem('ec_mouse_fullpad', on ? '1' : '0');
    } catch (_) {}
    els.status.textContent = on ? 'FULLPAD' : 'READY';
    renderCursor();
  }

  function setOpen(on) {
    state.open = on;
    els.panel.classList.toggle('open', on);
    els.toggle.classList.toggle('active', on);
    els.cursor.classList.toggle('visible', on);
    if (on) {
      clampCursor();
      renderCursor();
    } else {
      releaseAll();
      pointers.clear();
      twoFinger = false;
      twoMoved = false;
      lastScrollY = null;
      state.fullPad = false;
      els.fullPad.classList.remove('open');
      els.panel.classList.remove('ec-mouse-panel-hidden');
      els.full.classList.remove('active');
      els.full.textContent = 'FullPad';
      els.status.textContent = 'READY';
    }
  }

  function averageY() {
    if (pointers.size === 0) return 0;
    var total = 0;
    pointers.forEach(function (p) { total += p.lastY; });
    return total / pointers.size;
  }

  function onSurfaceDown(e) {
    if (!state.open) return;
    if (e.target.closest('button')) return;
    if (e.pointerType === 'mouse' && e.button !== 0) return;
    e.preventDefault();

    var now = performance.now();
    var p = {
      id: e.pointerId,
      lastX: e.clientX,
      lastY: e.clientY,
      startX: e.clientX,
      startY: e.clientY,
      moved: 0,
      time: now
    };
    pointers.set(e.pointerId, p);
    try {
      e.currentTarget.setPointerCapture(e.pointerId);
    } catch (_) {}

    if (pointers.size === 1) {
      if (!state.grab && now - state.lastTapUp <= 280) {
        state.tapDrag = true;
        state.lastTapUp = 0;
        pressButton(1);
        els.status.textContent = 'GRAB';
      } else {
        state.tapDrag = false;
        els.status.textContent = 'TRACK';
      }
    } else if (pointers.size === 2) {
      if (state.tapDrag) {
        state.tapDrag = false;
        releaseButton(1);
      }
      twoFinger = true;
      twoMoved = false;
      lastScrollY = averageY();
      els.status.textContent = 'SCROLL';
    }
  }

  function onSurfaceMove(e) {
    var p = pointers.get(e.pointerId);
    if (!p) return;
    e.preventDefault();

    if (twoFinger) {
      twoMoved = true;
      if (pointers.size >= 2) {
        var ay = averageY();
        if (lastScrollY !== null) {
          var scrollDy = ay - lastScrollY;
          if (Math.abs(scrollDy) > 0.4) fireWheel(scrollDy * 1.8);
        }
        lastScrollY = ay;
      }
      p.lastX = e.clientX;
      p.lastY = e.clientY;
      return;
    }

    var dx = e.clientX - p.lastX;
    var dy = e.clientY - p.lastY;
    if (Math.abs(dx) + Math.abs(dy) > 0.3) {
      moveCursor(dx, dy);
      p.moved += Math.abs(dx) + Math.abs(dy);
    }
    p.lastX = e.clientX;
    p.lastY = e.clientY;
    els.status.textContent = state.tapDrag ? 'GRAB' : 'TRACK';
  }

  function onSurfaceUp(e) {
    var p = pointers.get(e.pointerId);
    if (!p) return;
    e.preventDefault();
    pointers.delete(e.pointerId);

    if (pointers.size === 0) {
      var wasTwo = twoFinger;
      var duration = performance.now() - p.time;
      if (state.tapDrag) {
        state.tapDrag = false;
        releaseButton(1);
        state.lastTapUp = 0;
        els.status.textContent = 'READY';
      } else if (wasTwo) {
        if (!twoMoved && duration < 400) clickAt(2);
        els.status.textContent = 'READY';
      } else if (p.moved < 8 && duration < 350) {
        clickAt(0);
        state.lastTapUp = performance.now();
      } else {
        els.status.textContent = 'READY';
      }
      twoFinger = false;
      twoMoved = false;
      lastScrollY = null;
    } else if (pointers.size === 1) {
      var rem = pointers.values().next().value;
      rem.lastX = e.clientX;
      rem.lastY = e.clientY;
      lastScrollY = averageY();
    }
  }

  function onHeaderDown(e) {
    if (!state.open) return;
    if (e.target.closest('button, input, label')) return;
    if (e.pointerType === 'mouse' && e.button !== 0) return;
    e.preventDefault();
    headerDrag = {
      id: e.pointerId,
      startX: e.clientX,
      startY: e.clientY,
      baseX: state.panelX,
      baseY: state.panelY
    };
    try {
      els.header.setPointerCapture(e.pointerId);
    } catch (_) {}
  }

  function onHeaderMove(e) {
    if (!headerDrag || headerDrag.id !== e.pointerId) return;
    e.preventDefault();
    state.panelX = headerDrag.baseX + (e.clientX - headerDrag.startX);
    state.panelY = headerDrag.baseY + (e.clientY - headerDrag.startY);
    els.panel.style.transform =
      'translate3d(' + state.panelX + 'px, ' + state.panelY + 'px, 0)';
  }

  function onHeaderUp(e) {
    if (!headerDrag) return;
    headerDrag = null;
  }

  function savePrefs() {
    try {
      localStorage.setItem('ec_mouse_speed_v2', String(state.sensitivity));
      localStorage.setItem('ec_mouse_scale_v2', String(state.scale));
    } catch (_) {}
  }

  function loadPrefs() {
    try {
      var speed = parseFloat(localStorage.getItem('ec_mouse_speed_v2'));
      var size = parseFloat(localStorage.getItem('ec_mouse_scale_v2'));
      if (isFinite(speed)) state.sensitivity = clamp(speed, 0.3, 4);
      if (isFinite(size)) state.scale = clamp(size, 0.6, 2.2);
    } catch (_) {}
  }

  function build() {
    var root = document.createElement('div');
    root.id = 'ec-mouse-root';
    root.innerHTML = [
      '<button id="ec-mouse-toggle" type="button" aria-label="Virtual mouse" title="Virtual mouse">',
      '<svg viewBox="0 0 24 24" aria-hidden="true">',
      '<rect x="7" y="2.5" width="10" height="19" rx="5"></rect>',
      '<path d="M12 3v7"></path>',
      '<path d="M9.5 15.5h5"></path>',
      '</svg>',
      '</button>',
      '<div id="ec-mouse-cursor" aria-hidden="true">',
      '<svg viewBox="0 0 24 24">',
      '<path d="M1 1 L1 19.5 L5.8 15.2 L9.4 22.5 L12.2 21.1 L8.7 14 L15.2 14 Z"></path>',
      '</svg>',
      '</div>',
      '<div id="ec-mouse-panel" role="dialog" aria-label="Virtual mouse and touchpad">',
      '<div id="ec-mouse-header">',
      '<span class="ec-mouse-title">::: MOUSE</span>',
      '<div class="ec-mouse-head-actions">',
      '<button id="ec-mouse-full" type="button" aria-label="Full-screen touchpad">FullPad</button>',
      '<button id="ec-mouse-ctr" type="button" aria-label="Center cursor">Ctr</button>',
      '<button id="ec-mouse-close" type="button" aria-label="Close virtual mouse">&times;</button>',
      '</div>',
      '</div>',
      '<div id="ec-mouse-surface">',
      '<div class="ec-mouse-hint">Touchpad<br>',
      'Tap=LMB &middot; 2xTap&amp;Drag=Grab<br>2F Tap=RMB &middot; 2F Drag=Scroll</div>',
      '</div>',
      '<div id="ec-mouse-readout"><span id="ec-mouse-pos">0, 0</span>',
      '<span id="ec-mouse-status">READY</span></div>',
      '<div id="ec-mouse-pad-actions">',
      '<button type="button" data-action="left" aria-label="Left click">L</button>',
      '<button type="button" data-action="grab" id="ec-mouse-grab" aria-label="Hold left button">Grab</button>',
      '<button type="button" data-action="right" aria-label="Right click">R</button>',
      '<button type="button" data-action="middle" aria-label="Middle click">M</button>',
      '<button type="button" data-action="up" aria-label="Scroll up">&uarr;</button>',
      '<button type="button" data-action="down" aria-label="Scroll down">&darr;</button>',
      '</div>',
      '<div class="ec-mouse-slider-row">',
      '<label for="ec-mouse-sens">Speed</label>',
      '<input id="ec-mouse-sens" type="range" min="0.3" max="4" step="0.05">',
      '<output id="ec-mouse-sens-val"></output>',
      '</div>',
      '<div class="ec-mouse-slider-row">',
      '<label for="ec-mouse-size">Cursor</label>',
      '<input id="ec-mouse-size" type="range" min="0.6" max="2.2" step="0.05">',
      '<output id="ec-mouse-size-val"></output>',
      '</div>',
      '</div>',
      '<div id="ec-mouse-fullpad" aria-label="Full-screen touchpad">',
      '<button id="ec-mouse-exit-full" type="button">Exit FullPad</button>',
      '</div>'
    ].join('');
    document.body.appendChild(root);

    els = {
      root: root,
      toggle: document.getElementById('ec-mouse-toggle'),
      cursor: document.getElementById('ec-mouse-cursor'),
      cursorPath: document.querySelector('#ec-mouse-cursor path'),
      panel: document.getElementById('ec-mouse-panel'),
      header: document.getElementById('ec-mouse-header'),
      close: document.getElementById('ec-mouse-close'),
      full: document.getElementById('ec-mouse-full'),
      ctr: document.getElementById('ec-mouse-ctr'),
      fullPad: document.getElementById('ec-mouse-fullpad'),
      exitFull: document.getElementById('ec-mouse-exit-full'),
      surface: document.getElementById('ec-mouse-surface'),
      pos: document.getElementById('ec-mouse-pos'),
      status: document.getElementById('ec-mouse-status'),
      grab: document.getElementById('ec-mouse-grab'),
      sens: document.getElementById('ec-mouse-sens'),
      sensVal: document.getElementById('ec-mouse-sens-val'),
      size: document.getElementById('ec-mouse-size'),
      sizeVal: document.getElementById('ec-mouse-size-val')
    };

    loadPrefs();
    state.x = window.innerWidth / 2;
    state.y = window.innerHeight / 2;
    els.sens.value = state.sensitivity;
    els.size.value = state.scale;
    els.sensVal.textContent = state.sensitivity.toFixed(2) + '\u00d7';
    els.sizeVal.textContent = state.scale.toFixed(2) + '\u00d7';
    refreshCursorAccent();
    renderCursor();

    els.toggle.addEventListener('pointerdown', function (e) {
      if (e.pointerType === 'mouse' && e.button !== 0) return;
      e.preventDefault();
      var rect = els.toggle.getBoundingClientRect();
      toggleDrag = {
        id: e.pointerId,
        startX: e.clientX,
        startY: e.clientY,
        left: rect.left,
        top: rect.top,
        moved: false
      };
      try {
        els.toggle.setPointerCapture(e.pointerId);
      } catch (_) {}
    });

    els.toggle.addEventListener('pointermove', function (e) {
      if (!toggleDrag || toggleDrag.id !== e.pointerId) return;
      e.preventDefault();
      var dx = e.clientX - toggleDrag.startX;
      var dy = e.clientY - toggleDrag.startY;
      if (Math.abs(dx) > 5 || Math.abs(dy) > 5) {
        toggleDrag.moved = true;
        els.toggle.style.left = clamp(toggleDrag.left + dx, 4, Math.max(4, window.innerWidth - 48)) + 'px';
        els.toggle.style.top = clamp(toggleDrag.top + dy, 4, Math.max(4, window.innerHeight - 48)) + 'px';
        els.toggle.style.right = 'auto';
        els.toggle.style.bottom = 'auto';
      }
    });

    els.toggle.addEventListener('pointerup', function (e) {
      if (!toggleDrag) return;
      var moved = toggleDrag.moved;
      toggleDrag = null;
      if (!moved) setOpen(!state.open);
    });

    els.toggle.addEventListener('pointercancel', function () {
      toggleDrag = null;
    });

    els.close.addEventListener('click', function (e) {
      e.preventDefault();
      setOpen(false);
    });

    els.ctr.addEventListener('click', function (e) {
      e.preventDefault();
      resetCursor();
    });

    els.full.addEventListener('click', function (e) {
      e.preventDefault();
      setFullPad(!state.fullPad);
    });

    els.exitFull.addEventListener('click', function (e) {
      e.preventDefault();
      setFullPad(false);
    });

    els.surface.addEventListener('pointerdown', onSurfaceDown, { passive: false });
    els.surface.addEventListener('pointermove', onSurfaceMove, { passive: false });
    els.surface.addEventListener('pointerup', onSurfaceUp, { passive: false });
    els.surface.addEventListener('pointercancel', onSurfaceUp, { passive: false });
    els.surface.addEventListener('contextmenu', function (e) { e.preventDefault(); });

    els.fullPad.addEventListener('pointerdown', onSurfaceDown, { passive: false });
    els.fullPad.addEventListener('pointermove', onSurfaceMove, { passive: false });
    els.fullPad.addEventListener('pointerup', onSurfaceUp, { passive: false });
    els.fullPad.addEventListener('pointercancel', onSurfaceUp, { passive: false });
    els.fullPad.addEventListener('contextmenu', function (e) { e.preventDefault(); });

    els.header.addEventListener('pointerdown', onHeaderDown, { passive: false });
    els.header.addEventListener('pointermove', onHeaderMove, { passive: false });
    els.header.addEventListener('pointerup', onHeaderUp, { passive: false });
    els.header.addEventListener('pointercancel', onHeaderUp, { passive: false });

    els.panel.addEventListener('contextmenu', function (e) { e.preventDefault(); });
    els.panel.addEventListener('click', function (e) {
      var button = e.target.closest('button[data-action]');
      if (!button) return;
      e.preventDefault();
      e.stopPropagation();
      var action = button.getAttribute('data-action');
      if (action === 'left') clickAt(0);
      else if (action === 'right') clickAt(2);
      else if (action === 'middle') clickAt(1);
      else if (action === 'grab') setGrab(!state.grab);
      else if (action === 'up') fireWheel(-110);
      else if (action === 'down') fireWheel(110);
    });

    els.sens.addEventListener('input', function () {
      var value = parseFloat(els.sens.value);
      if (!isFinite(value)) return;
      state.sensitivity = clamp(value, 0.3, 4);
      els.sensVal.textContent = state.sensitivity.toFixed(2) + '\u00d7';
      savePrefs();
    });

    els.size.addEventListener('input', function () {
      var value = parseFloat(els.size.value);
      if (!isFinite(value)) return;
      state.scale = clamp(value, 0.6, 2.2);
      els.sizeVal.textContent = state.scale.toFixed(2) + '\u00d7';
      renderCursor();
      savePrefs();
    });

    window.addEventListener('resize', clampCursor);
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', build);
  } else {
    build();
  }
})();
