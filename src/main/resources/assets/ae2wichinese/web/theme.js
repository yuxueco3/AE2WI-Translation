import chinese from './ae2wi-zh-cn.js';

export function localizeThemeMessage(message, language) {
    if (!message || !/^zh(?:-|$)/i.test(language)) return message;
    const words = chinese.themeMessages;
    if (Object.hasOwn(words, message)) return words[message];
    const compatibility = /^This theme supports version (.+); the server uses (.+)\. Some views may be unavailable\.$/.exec(message);
    if (compatibility) {
        return words.compatibility.replace(/\{(supported|current)\}/g,
            (_, key) => compatibility[key === 'supported' ? 1 : 2]);
    }
    const setting = /^The theme has an invalid (.+) setting\.$/.exec(message);
    return setting ? words.invalidSetting.replace('{field}', () => setting[1]) : message;
}
