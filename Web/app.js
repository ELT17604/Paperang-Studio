import { Printer } from './ble.js';
import { mountEditor } from './editor.js';
import { resolveLocale, translate, copiesLabel } from './i18n.js';

const $ = (id) => document.getElementById(id);
const defaults = {
  left: 0,
  right: 0,
  top: 0,
  bottom: 0,
  trim: true,
  threshold: 128,
  dither: false,
  copies: 1,
  before: 0,
  after: 160,
  between: false,
  density: 100,
  interval: 10,
  chunk: 180,
};
const ranges = {
  left: [0, 287],
  right: [0, 287],
  top: [0, 1399],
  bottom: [0, 1399],
  threshold: [0, 255],
  copies: [1, 20],
  before: [0, 2000],
  after: [0, 2000],
  density: [0, 100],
  interval: [0, 1000],
  chunk: [1, 180],
};
function stored(key) {
  try {
    return JSON.parse(localStorage.getItem('paperang.web.' + key)) || {};
  } catch {
    return {};
  }
}
function save(key, value) {
  try {
    localStorage.setItem('paperang.web.' + key, JSON.stringify(value));
  } catch {}
}
function normalized(current, updates) {
  const next = { ...current };
  for (const [key, value] of Object.entries(updates)) {
    if (Object.hasOwn(ranges, key)) {
      const [min, max] = ranges[key];
      if (Number.isInteger(value) && value >= min && value <= max) next[key] = value;
    } else if (typeof defaults[key] === 'boolean' && typeof value === 'boolean') next[key] = value;
  }
  return next;
}
let settings = normalized(defaults, stored('settings'));
const prefs = { language: 'auto', mode: 'auto', style: 'morandi', ...stored('preferences') };
if (prefs.language === 'zh') prefs.language = 'zh-CN';
if (!['auto', 'zh-CN', 'en', 'ja', 'sv'].includes(prefs.language)) prefs.language = 'auto';
if (!['auto', 'light', 'dark'].includes(prefs.mode)) prefs.mode = 'auto';
if (!['morandi', 'aero'].includes(prefs.style)) prefs.style = 'morandi';
const dark = window.matchMedia?.('(prefers-color-scheme: dark)');
const language = () => resolveLocale(prefs.language, navigator.languages || [navigator.language]);
const t = (en, zh) => translate(language(), en, zh);
let currentBytes = null,
  busy = '',
  deviceName = '',
  dialogPage = '',
  editor;
function message(value = '', kind = 'error') {
  const target = busy === 'print' ? 'print-feedback' : 'notice';
  if (!value) {
    for (const id of ['notice', 'print-feedback']) {
      $(id).textContent = '';
      $(id).hidden = true;
    }
    return;
  }
  const el = $(target);
  el.textContent = value;
  el.dataset.kind = kind;
  el.hidden = false;
}
function applyPreferences() {
  const root = document.documentElement;
  root.lang = language();
  document.title = t('Print workspace', '打印工作台') + ' · Paperang Studio';
  root.dataset.style = prefs.style;
  root.dataset.mode = prefs.mode === 'auto' ? (dark?.matches ? 'dark' : 'light') : prefs.mode;
  document.querySelector('meta[name=theme-color]').content = getComputedStyle(root)
    .getPropertyValue('--bg')
    .trim();
  document.querySelectorAll('[data-en]').forEach((el) => (el.textContent = t(el.dataset.en, el.dataset.zh)));
  $('preferences').setAttribute('aria-label', t('Preferences', '偏好设置'));
  $('progress').setAttribute('aria-label', t('Print transfer progress', '打印传输进度'));
  $('preview').setAttribute('aria-label', t('Paper output', '纸张输出预览'));
}
const printer = new Printer(() => {
  deviceName = '';
  $('armed').checked = false;
  update();
}, language);
function update() {
  const connected = printer.connected;
  $('printer-title').textContent = deviceName || 'Paperang P2';
  $('device-state').textContent =
    busy === 'connect'
      ? t('Connecting…', '正在连接…')
      : connected
        ? t('Connected', '已连接')
        : t('Disconnected', '未连接');
  $('dot').classList.toggle('online', connected);
  $('connect').disabled = !!busy;
  $('connect').lastElementChild.textContent = connected
    ? t('Disconnect', '断开连接')
    : t('Connect printer', '连接打印机');
  $('dimensions').textContent = currentBytes ? '576 × ' + currentBytes.length / 72 + ' px' : '576 px';
  $('summary').textContent =
    copiesLabel(language(), settings.copies) + ' · ' +
    new Intl.NumberFormat(language(), { style: 'percent' }).format(settings.density / 100);
  $('preview').hidden = !currentBytes;
  $('empty').hidden = !!currentBytes;
  $('print').disabled = !currentBytes || !connected || !$('armed').checked || !!busy;
  $('print').lastElementChild.textContent = busy === 'print' ? t('Printing…', '打印中…') : t('Print', '打印');
  $('armed').disabled = !!busy;
  $('progress').hidden = busy !== 'print';
  $('print-settings').disabled = !!busy;
  $('editor').inert = busy === 'print';
  $('preferences').disabled = busy === 'print';
  $('print-hint').textContent = busy === 'print'
    ? t('Keep this page open while sending.', '发送期间请保持页面打开。')
    : !connected
      ? t('Connect a printer to print.', '连接打印机后即可打印。')
      : !currentBytes
        ? t('Add content to prepare a print.', '添加内容以生成打印预览。')
        : !$('armed').checked
          ? t('Enable printing when the preview is ready.', '确认预览后，开启打印。')
          : t('Ready to send.', '可以发送打印数据。');
}
const paths = {
  bluetooth: 'm7 7 10 10-5 4V3l5 4L7 17',
  tune: 'M3 7h8m4 0h6M3 17h3m4 0h11 M15 7a2 2 0 1 1-4 0 2 2 0 0 1 4 0 M10 17a2 2 0 1 1-4 0 2 2 0 0 1 4 0',
  edit: 'M4 20l5-1 12-12-4-4L5 15z M14 6l4 4',
  receipt: 'M5 3l2 1 2-1 3 1 3-1 2 1 2-1v18l-2-1-2 1-3-1-3 1-2-1-2 1z M8 8h8 M8 12h8 M8 16h4',
  printer: 'M7 8V3h10v5 M7 17H4V9h16v8h-3 M7 14h10v7H7z M16 11h1',
};
for (const el of document.querySelectorAll('i[data-icon]')) {
  el.innerHTML =
    '<svg aria-hidden="true" viewBox="0 0 24 24"><path d="' + paths[el.dataset.icon] + '"/></svg>';
}
function applySettings(partial) {
  settings = normalized(settings, partial);
  save('settings', settings);
  editor?.setSettings({ ...settings });
  update();
}
function label(en, zh, control, parent) {
  const field = document.createElement('label');
  control.setAttribute('aria-label', t(en, zh));
  field.append(document.createTextNode(t(en, zh)), control);
  parent.append(field);
  return field;
}
function group(en, zh) {
  const h = document.createElement('h3');
  h.textContent = t(en, zh);
  const grid = document.createElement('div');
  grid.className = 'fields';
  $('dialog-body').append(h, grid);
  return grid;
}
function field(parent, key, en, zh) {
  const input = document.createElement('input');
  if (typeof defaults[key] === 'boolean') {
    input.type = 'checkbox';
    input.checked = settings[key];
  } else {
    input.type = 'number';
    [input.min, input.max] = ranges[key];
    input.step = '1';
    input.value = settings[key];
  }
  const row = label(en, zh, input, parent);
  if (input.type === 'checkbox') row.className = 'check';
  input.onchange = () => {
    if (input.type === 'checkbox') applySettings({ [key]: input.checked });
    else if (input.value && input.validity.valid) applySettings({ [key]: input.valueAsNumber });
    else {
      input.reportValidity();
      input.value = settings[key];
    }
  };
}
function preference(key, en, zh, options) {
  const select = document.createElement('select');
  for (const [value, english, chinese] of options) select.add(new Option(t(english, chinese), value));
  select.value = prefs[key];
  label(en, zh, select, $('dialog-body'));
  select.onchange = () => {
    prefs[key] = select.value;
    save('preferences', prefs);
    refresh();
    drawDialog();
    $('dialog-body')
      .querySelectorAll('select')
      [Object.keys({ language: 1, mode: 1, style: 1 }).indexOf(key)]?.focus();
  };
}
function drawDialog() {
  $('dialog-body').replaceChildren();
  $('close').setAttribute('aria-label', t('Close', '关闭'));
  if (dialogPage === 'preferences') {
    $('dialog-title').textContent = t('Preferences', '偏好设置');
    preference('language', 'Language', '界面语言', [
      ['auto', 'System', '跟随系统'],
      ['zh-CN', '简体中文', '简体中文'],
      ['en', 'English', 'English'],
      ['ja', '日本語', '日本語'],
      ['sv', 'Svenska', 'Svenska'],
    ]);
    preference('mode', 'Appearance', '外观', [
      ['auto', 'System', '跟随系统'],
      ['light', 'Light', '浅色'],
      ['dark', 'Dark', '深色'],
    ]);
    preference('style', 'Theme', '主题', [
      ['morandi', 'Graphite', '中性石墨'],
      ['aero', 'Cool Slate', '冷调岩灰'],
    ]);
    const about = document.createElement('section');
    about.className = 'preference-about';
    const heading = document.createElement('h3');
    heading.textContent = t('About Paperang Studio', '关于 Paperang Studio');
    const identity = document.createElement('p');
    identity.textContent = document.querySelector('footer > span').textContent;
    const repository = document.querySelector('footer [data-repository]').cloneNode(true);
    about.append(heading, identity, repository);
    $('dialog-body').append(about);
    return;
  }
  $('dialog-title').textContent = t('Print settings', '打印设置');
  const margin = group('Margins · px', '页边距 · px');
  for (const [key, en, zh] of [
    ['top', 'Top', '上'],
    ['bottom', 'Bottom', '下'],
    ['left', 'Left', '左'],
    ['right', 'Right', '右'],
  ])
    field(margin, key, en, zh);
  const paper = group('Paper & image', '纸张与图像');
  for (const args of [
    ['density', 'Density · %', '浓度 · %'],
    ['copies', 'Copies', '份数'],
    ['before', 'Leading feed · lines', '打印前送纸 · 行'],
    ['after', 'Trailing feed · lines', '打印后送纸 · 行'],
    ['threshold', 'Threshold', '黑白阈值'],
    ['dither', 'Dithering', '图像抖动'],
    ['trim', 'Trim blank rows', '裁剪尾部空白'],
    ['between', 'Feed between copies', '每份之间送纸'],
  ])
    field(paper, ...args);
  const advanced = document.createElement('details');
  const summary = document.createElement('summary');
  summary.textContent = t('Bluetooth transfer', '蓝牙传输');
  const ble = document.createElement('div');
  ble.className = 'fields';
  advanced.append(summary, ble);
  $('dialog-body').append(advanced);
  field(ble, 'interval', 'Write interval · ms', '写入间隔 · ms');
  field(ble, 'chunk', 'Chunk limit · bytes', '分块上限 · 字节');
}
function openDialog(page) {
  dialogPage = page;
  drawDialog();
  $('dialog').showModal();
}
function refresh() {
  const changed = document.documentElement.lang !== language();
  applyPreferences();
  if (!changed) return;
  message();
  editor?.refreshLanguage();
  update();
}
applyPreferences();
editor = mountEditor($('editor'), $('preview'), {
  t,
  onChange: (bytes) => {
    currentBytes = bytes;
    update();
  },
  onError: message,
  onSettings: applySettings,
});
editor.setSettings({ ...settings });
$('preferences').onclick = () => openDialog('preferences');
$('print-settings').onclick = () => openDialog('print');
$('armed').onchange = update;
$('connect').onclick = async () => {
  if (busy) return;
  message();
  if (printer.connected) {
    printer.disconnect();
    deviceName = '';
    $('armed').checked = false;
    update();
    return;
  }
  busy = 'connect';
  update();
  try {
    deviceName = await printer.connect();
  } catch (e) {
    if (e.name !== 'NotFoundError') message(e.message);
  } finally {
    busy = '';
    update();
  }
};
$('print').onclick = async () => {
  if ($('print').disabled) return;
  busy = 'print';
  $('progress').value = 0;
  message();
  update();
  try {
    await printer.print(currentBytes, { ...settings }, (fraction) => {
      $('progress').value = fraction;
    });
    message(t('Print data sent.', '打印数据已发送。'), 'success');
  } catch (e) {
    message(e.message);
  } finally {
    busy = '';
    update();
  }
};
window.addEventListener('languagechange', () => {
  refresh();
  if ($('dialog').open) drawDialog();
});
dark?.addEventListener?.('change', applyPreferences);
update();
