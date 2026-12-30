/* Web-only compatibility guard for Compose Multiplatform 1.9.3 text input.
 * See JetBrains CMP-10825 / compose-multiplatform-core #3446. The framework
 * performs redundant focus calls, including one scheduled on the next frame.
 * WebKit can cancel a pending keyboard-opening focus when that happens outside
 * the user's gesture. Keep the first focus and allow a new explicit tap.
 * Remove this guard after upgrading and verifying the upstream fix on devices.
 */
(function () {
    "use strict";
    var nav = window.navigator;
    var isAppleMobile = /iPhone|iPad|iPod/.test(nav.userAgent) ||
        (nav.platform === "MacIntel" && nav.maxTouchPoints > 1);
    if (!isAppleMobile) return;

    var container = document.getElementById("ComposeViewport");
    if (!container) return;

    var lastFocusGesture = new WeakMap();
    var gesture = 0;

    function belongsToCompose(element) {
        // Shadow DOM descendants are not necessarily included in Node.contains.
        for (var node = element; node; ) {
            if (node === container) return true;
            if (node.parentNode) node = node.parentNode;
            else if (node.host) node = node.host;
            else break;
        }
        return false;
    }

    function isComposeBackingInput(element) {
        // This is the exact inline style marker set by Compose 1.9.3's
        // DomInputStrategy for its hidden input/textarea. Never intercept
        // ordinary HTML inputs, including inputs in maps or embedded content.
        return belongsToCompose(element) && element.style &&
            element.style.getPropertyValue("top").indexOf("--compose-internal-web-backing-input-top") !== -1;
    }

    function recordGesture(event) {
        if (!event.isTrusted) return;
        var path = event.composedPath ? event.composedPath() : [event.target];
        if (path.indexOf(container) !== -1 || belongsToCompose(event.target)) {
            gesture += 1;
        }
    }

    // Record the beginning of a physical gesture only once. A new tap on an
    // already-focused field must remain able to reopen a dismissed keyboard.
    document.addEventListener(window.PointerEvent ? "pointerdown" : "touchstart", recordGesture, true);
    document.addEventListener("keydown", recordGesture, true);

    function install(proto) {
        if (!proto || typeof proto.focus !== "function") return;
        var nativeFocus = proto.focus;
        Object.defineProperty(proto, "focus", {
            configurable: true,
            writable: true,
            value: function () {
                if (isComposeBackingInput(this)) {
                    var root = this.getRootNode();
                    var active = root && root.activeElement === this;
                    if (active && lastFocusGesture.get(this) === gesture) return;
                    lastFocusGesture.set(this, gesture);
                }
                return nativeFocus.apply(this, arguments);
            }
        });
    }

    install(window.HTMLInputElement && window.HTMLInputElement.prototype);
    install(window.HTMLTextAreaElement && window.HTMLTextAreaElement.prototype);
}());
