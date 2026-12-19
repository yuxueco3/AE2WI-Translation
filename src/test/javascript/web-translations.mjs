import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import path from 'node:path';
import { pathToFileURL } from 'node:url';
import { spawnSync } from 'node:child_process';

const directory = path.resolve(process.argv[2] ?? 'build/web-test');
const load = (name) => import(pathToFileURL(path.join(directory, name)));
const chinese = (await load('assets/web/app/ae2wi-zh-cn.js')).default;
const originalCommon = (await load('original-i18n.mjs')).translations.en;
const originalTheme = (await load('original-translations.mjs')).translations.en;

function placeholders(value) {
    const text = typeof value === 'object' ? Object.values(value).join(' ') : value;
    return [...new Set([...text.matchAll(/\{(\w+)\}/g)].map((match) => match[1]))].sort();
}

for (const [name, original] of [['common', originalCommon], ['theme', originalTheme]]) {
    assert.deepEqual(Object.keys(chinese[name]).sort(), Object.keys(original).sort(), `${name} key coverage`);
    for (const [key, value] of Object.entries(original)) {
        assert.deepEqual(placeholders(chinese[name][key]), placeholders(value), `${name}.${key} placeholders`);
    }
}

const { createI18n } = await load('assets/web/app/i18n.js');
const i18n = createI18n();
i18n.register((await load('assets/web/themes/default/translations.js')).translations);
for (const language of ['zh', 'zh-CN', 'zh-TW', 'zh-HK']) {
    const locale = i18n.forLanguage(language);
    assert.equal(locale.common('pinTerminal'), '固定到终端');
    assert.equal(locale.t('serverSave'), '保存并应用');
    assert.equal(locale.common('resourceCount', { count: 2 }), '2 种资源');
    assert.equal(locale.common('confirmCancelCpu', { cpu: '<custom CPU>' }), '取消 <custom CPU> 上的当前任务？');
    assert.equal(locale.duration(61000), '1 分钟 1 秒');
}
assert.equal(i18n.forLanguage('en').common('pinTerminal'), 'Pin in terminal');
assert.equal(i18n.forLanguage('pl').common('pinTerminal'), 'Przypnij w terminalu');

const { localizeThemeMessage } = await load('assets/web/app/ae2wi-theme.js');
assert.equal(localizeThemeMessage('Theme stylesheet is unavailable.', 'zh-CN'), '主题样式表不可用。');
assert.equal(localizeThemeMessage('Theme stylesheet is unavailable.', 'en'), 'Theme stylesheet is unavailable.');
assert.equal(localizeThemeMessage('Custom server message', 'zh-CN'), 'Custom server message');
assert.equal(localizeThemeMessage('This theme supports version 1.2.x; the server uses 2.0.0. Some views may be unavailable.', 'zh-CN'),
    '此主题支持 1.2.x 版本，服务器使用 2.0.0。部分视图可能不可用。');

const storage = new Map();
globalThis.localStorage = {
    getItem: (key) => storage.get(key) ?? null,
    setItem: (key, value) => storage.set(key, value)
};
const { createPreferences } = await load('assets/web/app/preferences.js');
for (const [browser, expected] of [['zh-CN', 'zh-CN'], ['zh-TW', 'zh-CN'], ['en-US', 'en'], ['pl-PL', 'pl']]) {
    Object.defineProperty(globalThis, 'navigator', { configurable: true, value: { language: browser } });
    assert.equal(createPreferences(new URL('http://localhost/prefix/')).values.language, expected);
}
Object.defineProperty(globalThis, 'navigator', { configurable: true, value: { language: 'zh-CN' } });
const preferences = createPreferences(new URL('http://localhost/prefix/'));
preferences.set('language', 'en');
assert.equal(createPreferences(new URL('http://localhost/prefix/')).values.language, 'en');
preferences.set('language', 'zh-CN');
assert.equal(createPreferences(new URL('http://localhost/prefix/')).values.language, 'zh-CN');

const { filterResources } = await load('assets/web/app/resource-helpers.js');
const resources = [
    { displayName: '铁锭', registryNamespace: 'gregtech', registryPath: 'gt.metaitem.01', resourceType: 'ITEM', quantity: 1, craftable: true },
    { displayName: '铜锭', registryNamespace: 'gregtech', registryPath: 'gt.metaitem.01', resourceType: 'ITEM', quantity: 1, craftable: true },
    { displayName: 'Iron Ingot', registryNamespace: 'minecraft', registryPath: 'iron_ingot', resourceType: 'ITEM', quantity: 1, craftable: true }
];
const search = (value) => filterResources(resources, {
    search: value, language: 'zh-CN', filter: 'all', showItems: true, showFluids: true
});
assert.deepEqual(search('tieding').map((item) => item.displayName), ['铁锭']);
assert.deepEqual(search('td').map((item) => item.displayName), ['铁锭', '铜锭']);
assert.deepEqual(search('tie ding').map((item) => item.displayName), ['铁锭']);
assert.deepEqual(search('铁锭').map((item) => item.displayName), ['铁锭']);
assert.deepEqual(search('@gregtech td').map((item) => item.displayName), ['铁锭', '铜锭']);
assert.deepEqual(search('iron').map((item) => item.displayName), ['Iron Ingot']);

for (const name of ['app/i18n.js', 'app/preferences.js', 'app/theme-dialog.js', 'app/ae2wi-login.js',
    'app/ae2wi-zh-cn.js', 'app/ae2wi-theme.js', 'app/ae2wi-pinyin-pro.js', 'app/resource-helpers.js',
    'themes/default/translations.js', 'themes/default/web-settings.js', 'login.js']) {
    const filename = path.join(directory, 'assets', 'web', name);
    const check = spawnSync(process.execPath, ['--check', filename], { encoding: 'utf8' });
    assert.equal(check.status, 0, check.stderr);
}
const settings = await readFile(path.join(directory, 'assets/web/themes/default/web-settings.js'), 'utf8');
assert.ok(settings.includes('<option value="zh-CN">简体中文</option>'));
console.log(`WEB_TRANSLATIONS_PASSED: ${Object.keys(originalCommon).length} common keys, ${Object.keys(originalTheme).length} theme keys; placeholders, locales, saved preferences and module syntax`);
