const port = browser.runtime.connectNative("gameontv.game");
if ((location.host === "tmhsdigital.github.io"
    && location.pathname.startsWith("/GH-Arcade/games/"))
    || (location.host === "kart.igame86.com"
      && location.pathname.startsWith("/play/"))) {
  let checks = 0;
  const ready = setInterval(() => {
    const arcadeReady = location.host === "tmhsdigital.github.io"
      && document.querySelector("#game canvas");
    const kartReady = location.host === "kart.igame86.com"
      && document.querySelector('li[aria-current="step"]');
    if (arcadeReady || kartReady) {
      clearInterval(ready);
      setTimeout(() => port.postMessage({type: "gameReady"}), 500);
    } else if (++checks > 100) clearInterval(ready);
  }, 250);
}
const keys = {
  ArrowUp: ["ArrowUp", "ArrowUp"],
  ArrowDown: ["ArrowDown", "ArrowDown"],
  ArrowLeft: ["ArrowLeft", "ArrowLeft"],
  ArrowRight: ["ArrowRight", "ArrowRight"],
  Shift: ["Shift", "ShiftLeft"],
  Space: [" ", "Space"],
  Enter: ["Enter", "Enter"],
  Escape: ["Escape", "Escape"],
  r: ["r", "KeyR"],
  w: ["w", "KeyW"], a: ["a", "KeyA"], s: ["s", "KeyS"], d: ["d", "KeyD"],
  f: ["f", "KeyF"], g: ["g", "KeyG"], c: ["c", "KeyC"], p: ["p", "KeyP"],
  u: ["u", "KeyU"], x: ["x", "KeyX"], Tab: ["Tab", "Tab"],
  1: ["1", "Digit1"], 2: ["2", "Digit2"], 3: ["3", "Digit3"], 4: ["4", "Digit4"]
};
const keyCodes = {ArrowUp: 38, ArrowDown: 40, ArrowLeft: 37, ArrowRight: 39,
  Shift: 16, Space: 32, Enter: 13, Escape: 27, r: 82,
  w: 87, a: 65, s: 83, d: 68, f: 70, g: 71, c: 67, p: 80, u: 85, x: 88, Tab: 9,
  1: 49, 2: 50, 3: 51, 4: 52};
function dispatch(keyName, down, bodyTarget = false) {
  const pair = keys[keyName] || (/^[a-z]$/.test(keyName) ? [keyName, "Key" + keyName.toUpperCase()] : null);
  if (!pair) return;
  const [key, code] = pair;
  const target = bodyTarget ? (document.body || document)
    : (document.activeElement || document.body || document);
  const event = new KeyboardEvent(down ? "keydown" : "keyup", {
    key, code, bubbles: true, cancelable: true
  });
  const keyCode = keyCodes[keyName] || keyName.toUpperCase().charCodeAt(0);
  Object.defineProperty(event, "keyCode", {value: keyCode});
  Object.defineProperty(event, "which", {value: keyCode});
  target.dispatchEvent(event);
}
port.onMessage.addListener(message => {
  if (!message) return;
  if (message.action === "pointer") {
    if (!["move", "down", "up"].includes(message.state)
        || !Number.isFinite(message.x) || !Number.isFinite(message.y)
        || message.x < 0 || message.x > 1 || message.y < 0 || message.y > 1) return;
    const x = message.x * innerWidth, y = message.y * innerHeight;
    let cursor = document.getElementById("game-base-pointer");
    if (!cursor) {
      cursor = document.createElement("div");
      cursor.id = "game-base-pointer";
      cursor.style.cssText = "position:fixed;width:18px;height:18px;border:2px solid #fff;border-radius:50%;background:#23bfe9a0;box-shadow:0 0 8px #06172d;pointer-events:none;z-index:2147483647";
      document.documentElement.appendChild(cursor);
    }
    cursor.style.left = (x - 9) + "px";
    cursor.style.top = (y - 9) + "px";
    const hit = document.elementFromPoint(x, y) || document.body || document;
    if (message.state === "down") window.__gameBasePointerTarget = hit;
    const target = window.__gameBasePointerTarget || hit;
    const options = {clientX: x, clientY: y, pointerId: 1, pointerType: "mouse", button: 0,
      buttons: message.state === "up" ? 0 : 1, bubbles: true, cancelable: true};
    if (window.PointerEvent) target.dispatchEvent(new PointerEvent("pointer" + message.state, options));
    target.dispatchEvent(new MouseEvent("mouse" + message.state, options));
    if (message.state === "up") {
      if (target === hit) target.dispatchEvent(new MouseEvent("click", options));
      window.__gameBasePointerTarget = null;
    }
    return;
  }
  if (message.action === "back") {
    const step = document.querySelector('li[aria-current="step"]');
    const root = location.pathname === "/" ||
      (location.pathname.startsWith("/play") && step && /^1\b/.test(step.textContent.trim()));
    if (root) port.postMessage({type: "backRoot"});
    else { dispatch("Escape", true); dispatch("Escape", false); }
    return;
  }
  if (!(Object.prototype.hasOwnProperty.call(keys, message.key) || /^[a-z]$/.test(message.key))
      || typeof message.down !== "boolean") return;
  dispatch(message.key, message.down, message.bodyTarget === true);
});
