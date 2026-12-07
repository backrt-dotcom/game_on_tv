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
  r: ["r", "KeyR"]
};
const keyCodes = {ArrowUp: 38, ArrowDown: 40, ArrowLeft: 37, ArrowRight: 39,
  Shift: 16, Space: 32, Enter: 13, Escape: 27, r: 82};
function dispatch(keyName, down, bodyTarget = false) {
  const [key, code] = keys[keyName];
  const target = bodyTarget ? (document.body || document)
    : (document.activeElement || document.body || document);
  const event = new KeyboardEvent(down ? "keydown" : "keyup", {
    key, code, bubbles: true, cancelable: true
  });
  Object.defineProperty(event, "keyCode", {value: keyCodes[keyName]});
  Object.defineProperty(event, "which", {value: keyCodes[keyName]});
  target.dispatchEvent(event);
}
port.onMessage.addListener(message => {
  if (!message) return;
  if (message.action === "back") {
    const step = document.querySelector('li[aria-current="step"]');
    const root = location.pathname === "/" ||
      (location.pathname.startsWith("/play") && step && /^1\b/.test(step.textContent.trim()));
    if (root) port.postMessage({type: "backRoot"});
    else { dispatch("Escape", true); dispatch("Escape", false); }
    return;
  }
  if (!Object.prototype.hasOwnProperty.call(keys, message.key)
      || typeof message.down !== "boolean") return;
  dispatch(message.key, message.down, message.bodyTarget === true);
});
