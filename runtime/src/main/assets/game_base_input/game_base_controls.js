const port = browser.runtime.connectNative("gameontv.game");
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
function dispatch(keyName, down) {
  const [key, code] = keys[keyName];
  const target = document.activeElement || document.body || document;
  target.dispatchEvent(new KeyboardEvent(down ? "keydown" : "keyup", {
    key, code, bubbles: true, cancelable: true
  }));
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
  dispatch(message.key, message.down);
});
