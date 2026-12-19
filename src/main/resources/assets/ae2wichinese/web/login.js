import chinese from './ae2wi-zh-cn.js';
import { createSettings } from './storage.js';

const saved = createSettings(new URL('../../..', import.meta.url), 'ui').get('language');
const language = typeof saved === 'string' ? saved : navigator.language;
const enabled = /^zh(?:-|$)/i.test(language);

export function translateLoginText(text) {
    return enabled && Object.hasOwn(chinese.login, text) ? chinese.login[text] : text;
}

export function localizeLogin() {
    if (!enabled) return;
    document.documentElement.lang = 'zh-CN';
    const walker = document.createTreeWalker(document.documentElement, NodeFilter.SHOW_TEXT);
    for (let node = walker.nextNode(); node; node = walker.nextNode()) {
        if (node.parentElement.closest('script, style, textarea')) continue;
        const text = node.textContent;
        const normalized = text.trim().replace(/\s+/g, ' ');
        if (Object.hasOwn(chinese.login, normalized)) {
            node.textContent = text.replace(/\S[\s\S]*\S|\S/, chinese.login[normalized]);
        }
    }
    for (const element of document.querySelectorAll('[aria-label], [placeholder]')) {
        for (const name of ['aria-label', 'placeholder']) {
            const text = element.getAttribute(name);
            if (text !== null) element.setAttribute(name, translateLoginText(text));
        }
    }
}
