const test = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
const script = readFileSync(path.join(__dirname, '../src/jsMain/resources/ios-keyboard-compat.js'), 'utf8');
function setup({ iphone = true, ipad = false, shadow = true, pointer = true } = {}) {
    const listeners = new Map();
    const root = { activeElement: null };
    const document = { activeElement: null, getElementById: () => host, addEventListener: (name, fn) => listeners.set(name, fn) };
    const host = { parentNode: document };
    const shadowRoot = { host, activeElement: null };
    class Input {
        constructor({ backing = true, inside = true } = {}) {
            this.count = 0;
            this.parentNode = inside ? (shadow ? shadowRoot : host) : document;
            this.style = { getPropertyValue: key => backing && key === 'top' ? 'calc(var(--compose-internal-web-backing-input-top) * 1px)' : '' };
        }
        getRootNode() { return this.parentNode === shadowRoot ? shadowRoot : document; }
        focus(options) { this.count++; this.options = options; this.getRootNode().activeElement = this; if (shadow) document.activeElement = host; }
    }
    class TextArea extends Input {}
    // Browser textarea inherits a common HTMLElement focus, not input's patched method.
    TextArea.prototype.focus = Input.prototype.focus;
    const window = { navigator: { userAgent: iphone ? 'iPhone Safari' : 'Chrome', platform: ipad ? 'MacIntel' : 'Linux', maxTouchPoints: ipad ? 5 : 0 }, HTMLInputElement: Input, HTMLTextAreaElement: TextArea, PointerEvent: pointer ? function(){} : undefined };
    vm.runInNewContext(script, {window, document});
    const tap = (element, trusted = true) => listeners.get(pointer ? 'pointerdown' : 'touchstart')?.({isTrusted: trusted, target: element, composedPath: () => [element,host,document]});
    return { Input, TextArea, host, document, shadowRoot, tap, listeners };
}
for (const type of ['Input','TextArea']) {
    test(`${type}: first tap native focus, duplicate suppressed in shadow DOM, second tap reopens`, () => {
        const env=setup(); const input=new env[type](); env.tap(input);
        const options={preventScroll:true}; input.focus(options); assert.equal(input.count,1); assert.equal(input.options,options);
        input.focus(); input.focus(); assert.equal(input.count,1);
        env.tap(input); input.focus(); assert.equal(input.count,2);
    });
}
test('focus transfer and re-focus after blur always work', () => {
    const env=setup(); const a=new env.Input(), b=new env.Input();
    env.tap(a); a.focus(); env.tap(b); b.focus(); assert.equal(b.count,1);
    a.focus(); assert.equal(a.count,2); env.shadowRoot.activeElement=null; a.focus(); assert.equal(a.count,3);
});
test('non-Compose and out-of-app inputs unchanged', () => {
    const env=setup(); for (const field of [new env.Input({backing:false}), new env.Input({inside:false})]) { field.focus(); field.focus(); assert.equal(field.count,2); }
});
test('Android/desktop untouched; iPad desktop UA supported', () => {
    const env=setup({iphone:false}); const field=new env.Input(); field.focus(); field.focus(); assert.equal(field.count,2);
    const ipad=setup({iphone:false,ipad:true}); const ip=new ipad.Input(); ip.focus(); ip.focus(); assert.equal(ip.count,1);
});
test('regular DOM, older touch handling, synthetic gestures do not reopen', () => {
    const env=setup({shadow:false,pointer:false}); const field=new env.Input();
    env.tap(field); field.focus(); field.focus(); assert.equal(field.count,1);
    env.tap(field,false); field.focus(); assert.equal(field.count,1);
    env.tap(field); field.focus(); assert.equal(field.count,2);
});
