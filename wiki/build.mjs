import { execFileSync } from 'node:child_process';
import { existsSync, mkdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { load } from 'cheerio';
import GithubSlugger from 'github-slugger';
import MarkdownIt from 'markdown-it';
import { groups, references, notices } from './catalog.mjs';
import { languages, labels, homeCopy } from './locale.mjs';

const here = path.dirname(fileURLToPath(import.meta.url));
const out = path.join(here, 'dist');
const repo = 'https://github.com/ELT17604/Paperang-Studio';
const git = (...args) => execFileSync('git', ['-C', here, ...args], { maxBuffer: 20 * 1024 * 1024 });
const snapshot = path.join(here, 'snapshot');
const manifest = path.join(snapshot, 'source.json');
const archived = existsSync(manifest);
const { revision, paths } = archived ? JSON.parse(readFileSync(manifest, 'utf8')) : {
	revision: git('rev-parse', 'HEAD').toString().trim(),
	paths: git('ls-tree', '-r', '--full-tree', '--name-only', '-z', 'HEAD').toString().split('\0').filter(Boolean),
};
const files = new Set(paths);
const usedFiles = new Set();
function source(file) {
	usedFiles.add(file);
	return archived ? readFileSync(path.join(snapshot, file)) : git('show', `${revision}:${file}`);
}
const markdown = new MarkdownIt({ html: true, linkify: true });
const langs = Object.keys(languages);
const topics = groups.flatMap(group => group[3].map(entry => ({ group, entry })));
const localized = (pair, lang) => pair[lang === 'zh-CN' ? 1 : 0];
const esc = value => String(value).replace(/[&<>"']/g, char => ({
	'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
})[char]);
const route = (lang, slug = '') => `/${lang}/${slug ? slug + '/' : ''}`;
const sourceUrl = file => `${repo}/blob/${revision}/${file.split('/').map(encodeURIComponent).join('/')}`;
const write = (file, contents) => {
	const target = path.join(out, file);
	mkdirSync(path.dirname(target), { recursive: true });
	writeFileSync(target, contents);
};

function versionsFor(entry) {
	const [, , , base, alternate, original = 'en'] = entry;
	if (!base)
		return {};
	const chinese = alternate ?? (base.endsWith('.zh-CN.md') ? base : base.replace(/\.md$/, '.zh-CN.md'));
	return {
		en: original === 'en' && !base.endsWith('.zh-CN.md') && files.has(base) ? base : undefined,
		'zh-CN': original === 'zh-CN' ? base : files.has(chinese) ? chinese : undefined,
	};
}

const knownDocs = new Map();
for (const { entry } of topics) {
	for (const [lang, file] of Object.entries(versionsFor(entry))) {
		if (file)
			knownDocs.set(file, { slug: entry[0], lang });
	}
}
const uncovered = [...files].filter(file => file.endsWith('.md') && !file.startsWith('wiki/') && !knownDocs.has(file));
if (uncovered.length)
	throw new Error(`Add these documents to catalog.mjs: ${uncovered.join(', ')}`);

rmSync(out, { recursive: true, force: true });
for (const file of ['style.css', 'search.js', 'preferences.js'])
	write(file, readFileSync(path.join(here, file)));
const asset = file => {
	const url = `/files/${file}`;
	write(url.slice(1), source(file));
	return url;
};
const icon = asset('assets/logo.svg');
const forma = asset('assets/forma.svg');
const refUrls = new Map(references.map(([file]) => [file, asset(file)]));
const registry = JSON.parse(source('VERSIONS.json'));
const missingLinks = new Set();

function renderArticle(input, file, lang) {
	const $ = load(markdown.render(input), {}, false);
	const slugger = new GithubSlugger();
	$('h1').first().remove();
	$('h1').each((_, heading) => { heading.tagName = 'h2'; });
	$('script, iframe, object, embed, style, link, meta, form').remove();
	$('*').each((_, element) => {
		for (const name of Object.keys(element.attribs ?? {})) {
			if (/^on/i.test(name))
				$(element).removeAttr(name);
		}
	});
	const headings = [];
	$('h2, h3, h4, h5, h6').each((_, el) => {
		const heading = $(el);
		const title = heading.text();
		const id = slugger.slug(title);
		heading.attr('id', id);
		if (el.tagName === 'h2' || el.tagName === 'h3')
			headings.push({ id, title, nested: el.tagName === 'h3' });
		heading.append(` <a class="anchor" href="#${esc(id)}" aria-label="${labels[lang].link} · ${esc(title)}">#</a>`);
	});
	$('a[href], img[src]').each((_, element) => {
		const attr = element.tagName === 'img' ? 'src' : 'href';
		const value = $(element).attr(attr);
		if (/^[a-z][a-z0-9+.-]*:/i.test(value) && !/^(?:https?|mailto):/i.test(value)) {
			$(element).removeAttr(attr);
			return;
		}
		if (!file && /^(?:ja|sv)$/.test(lang) && value.startsWith('/en/')) {
			$(element).attr(attr, '/' + lang + value.slice(3));
			return;
		}
		if (!file || /^(?:[a-z]+:|\/|#)/i.test(value))
			return;
		const [target, fragment] = value.split('#', 2);
		const resolved = path.posix.normalize(path.posix.join(path.posix.dirname(file), decodeURI(target)));
		const doc = knownDocs.get(resolved);
		let url;
		if (doc) {
			url = route(fragment && doc.lang !== (lang === 'zh-CN' ? 'zh-CN' : 'en') ? doc.lang : lang, doc.slug);
		} else if (refUrls.has(resolved)) {
			url = refUrls.get(resolved);
		} else if (files.has(resolved)) {
			url = /\.(png|jpe?g|webp|svg|gif)$/i.test(resolved) ? asset(resolved) : sourceUrl(resolved);
		} else {
			const isDirectory = [...files].some(name => name.startsWith(resolved.replace(/\/$/, '') + '/'));
			if (!isDirectory)
				missingLinks.add(`${file} → ${value}`);
			url = `${repo}/${isDirectory ? 'tree' : 'blob'}/${revision}/${resolved}`;
		}
		$(element).attr(attr, url + (fragment ? '#' + fragment : ''));
	});
	$('table').wrap('<div class="table-scroll" tabindex="0"></div>');
	$('img').attr('loading', 'lazy');
	const plain = $.text().replace(/\s+/g, ' ').trim();
	return { html: $.html(), headings, plain };
}

const mainTopics = [
	['user-guide', 'MacClient', 'MacClient', 'macOS · BLE printing and Relay reception', 'macOS · 蓝牙打印与中转接收'],
	['android', 'AndroidClient', 'AndroidClient', 'Android · BLE printing and drawing', 'Android · 蓝牙打印与手绘'],
	['windows', 'WinClient', 'WinClient', 'Windows · USB/BLE printing and Relay reception', 'Windows · USB／蓝牙打印与中转接收'],
	['relay-server', 'LinuxRelayServer', 'LinuxRelayServer', 'Linux · Self-hosted Relay and browser submissions', 'Linux · 自托管中转与网页投稿'],
];

const link = (lang, slug, title, active = null) =>
	`<a href="${route(lang, slug)}"${slug === active ? ' aria-current="page"' : ''}>${esc(title)}</a>`;

function page(lang, slug, title, article, toc = '', entry = '') {
	const t = labels[lang];
	const options = (items, selected) => items.map(([key, name]) =>
		`<option value="${key}"${key === selected ? ' selected' : ''}>${esc(name)}</option>`).join('');
	const alternate = langs.filter(code => code !== lang);
	const findTitle = key => localized(topics.find(({ entry }) => entry[0] === key).entry.slice(1, 3), lang);
	const destination = key => link(lang, key, findTitle(key), slug);
	const primaryLinks = [
		link(lang, '', t.home, slug), destination('first-print'), destination('current'),
		destination('paused-branches'),
	].join('');
	const groupLinks = groups.map(([id, nameEn, nameZh, entries]) => {
		const children = entries.filter(([key]) => !['first-print', 'current', 'paused-branches'].includes(key)
			&& !mainTopics.some(([mainKey]) => key === mainKey));
		const selected = children.some(([key]) => key === slug);
		return `<details class="topic-group" data-group="${id}"${selected ? ' open' : ''}>
			<summary>${esc(localized([nameEn, nameZh], lang))}</summary>
			<ul>${children.map(([key]) => `<li>${destination(key)}</li>`).join('')}</ul>
		</details>`;
	}).join('');
	const mainLinks = mainTopics.map(([key, nameEn, nameZh]) => link(lang, key, localized([nameEn, nameZh], lang), slug)).join('');
	const titleTag = slug ? `${title} · Paperang Studio` : `Paperang Studio · ${t.title}`;
	const description = homeCopy[lang][0];
	const directory = `<details class="page-directory" open><summary>${t.toc}</summary>${toc}</details>`;
	return `<!doctype html><html lang="${lang}" data-entry="${entry}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
	<title>${esc(titleTag)}</title><meta name="description" content="${esc(description)}"><link rel="icon" href="${icon}">
	${alternate.map(code => `<link rel="alternate" hreflang="${code}" href="${route(code, slug)}">`).join('')}<script src="/preferences.js"></script><link rel="stylesheet" href="/style.css"><script src="/search.js" defer></script>
	</head><body><a class="skip" href="#content">${t.skip}</a>
	<header class="top"><div class="bar"><a class="brand" href="${route(lang)}"><img src="${icon}" width="36" height="36" alt=""><span>Paperang Studio</span></a>
	<div class="search" data-empty="${esc(t.no)}" data-error="${esc(t.error)}"><label class="sr-only" for="search">${t.search}</label><input id="search" type="search" placeholder="${t.search}" autocomplete="off" aria-controls="search-results" disabled><kbd aria-hidden="true">/</kbd><ul id="search-results" hidden></ul></div>
	<div class="top-links"><details class="preferences"><summary>${t.settings}</summary><div class="preferences-panel">
	<label for="theme">${t.theme}</label><select id="theme"><option value="system">${t.system}</option><option value="light">${t.light}</option><option value="dark">${t.dark}</option></select>
	<label for="language">${t.language}</label><select id="language" data-topic="${slug}"><option value="system">${t.system}</option>${options(Object.entries(languages), lang)}</select>
	<noscript>${alternate.map(code => `<a hreflang="${code}" lang="${code}" href="${route(code, slug)}">${languages[code]}</a>`).join(' ')}</noscript>
	</div></details><a class="github" href="${repo}">GitHub</a></div></div>${toc ? `<progress class="reading" aria-label="${t.reading}" max="100" value="0"></progress>` : ''}</header>
	<div class="layout"><aside class="sidebar"><details class="nav-shell" open><summary>${t.menu}</summary><nav aria-label="${t.menu}">
	<div class="nav-primary">${primaryLinks}</div>
	<p class="nav-label">${t.clients}</p><div class="nav-main">${mainLinks}</div>
	<p class="nav-label">${t.title}</p><div class="nav-topics">${link(lang, 'index', t.all, slug)}${groupLinks}</div></nav></details></aside>
	<main id="content" tabindex="-1" class="${slug === '' ? 'landing' : ''}">${article}</main>
	${toc ? `<aside class="toc" aria-label="${t.toc}">${directory}</aside>` : ''}</div>
	<footer class="site-footer"><span>© 2026 ELT Group</span><a href="https://github.com/ELT17604/EFDS"><img src="${forma}" width="24" height="24" alt=""> EFDS</a><a href="${refUrls.get('LICENSE')}">CC BY-NC-SA 4.0</a><a href="${route(lang, 'current')}">${homeCopy[lang][2]} ${esc(registry.publishedProductRelease)}</a></footer></body></html>`;
}

function homepage(lang) {
	const [heroText, start, releaseLabel, baselineLabel] = homeCopy[lang];
	const display = lang === 'zh-CN' ? 'zh-CN' : 'en';
	const cards = [...mainTopics, ['web', 'WebPrint', 'WebPrint', 'Browser · Direct Bluetooth printing', '网页 · 蓝牙直连打印']];
	return `<section class="hero"><h1>Paperang Studio</h1><p class="lede">${heroText}</p>
	<div class="actions"><a class="primary" href="${route(lang, 'first-print')}">${start}</a>
	<a href="${route(lang, 'index')}">${labels[lang].all}</a></div></section>
	<section class="product-section"><h2>${labels[lang].clients}</h2><div class="index-grid main-topics">
	${cards.map(([key, nameEn, nameZh, descriptionEn, descriptionZh]) => `<section lang="${display}"><h3>${link(lang, key, localized([nameEn, nameZh], lang))}</h3><p>${esc(localized([descriptionEn, descriptionZh], lang))}</p></section>`).join('')}</div></section>
	<section class="release-strip"><p>${releaseLabel} <a href="${route(lang, 'current')}">${esc(registry.publishedProductRelease)}</a></p><p>${baselineLabel} <strong>${esc(registry.baseline)}</strong></p></section>`;
}

function indexPage(lang) {
	const en = lang !== 'zh-CN';
	return `<article class="prose"><h1>${labels[lang].all}</h1>
	<div class="index-grid">${groups.map(([id, a, b, entries]) => `<section id="${id}"><h2>${en ? a : b}</h2><ul>
	${entries.map(([slug, a, b]) => `<li>${link(lang, slug, en ? a : b)}</li>`).join('')}</ul></section>`).join('')}
	<section><h2>${labels[lang].refs}</h2><ul>${references.map(([file, a, b]) =>
		`<li><a href="${refUrls.get(file)}">${en ? a : b}</a></li>`).join('')}</ul></section></div></article>`;
}

for (const lang of langs) {
	const t = labels[lang];
	const search = [];
	write(`${lang}/index.html`, page(lang, '', t.home, homepage(lang)));
	write(`${lang}/index/index.html`, page(lang, 'index', t.all, indexPage(lang)));
	for (const { group, entry } of topics) {
		const [slug, en, zh] = entry;
		const title = localized([en, zh], lang);
		const localizedFiles = versionsFor(entry);
		const translation = lang === 'zh-CN' ? 'zh-CN' : 'en';
		const overlay = slug === 'first-print' || (slug === 'android' && translation === 'en');
		const contentLang = overlay || localizedFiles[translation] ? translation : translation === 'en' ? 'zh-CN' : 'en';
		const file = localizedFiles[contentLang];
		if (!overlay && !file) throw new Error(`Missing source for ${slug} (${lang})`);

		const input = overlay ? readFileSync(path.join(here, 'content', `${slug}.${contentLang}.md`), 'utf8') : source(file).toString();
		const { html, headings, plain } = renderArticle(input, overlay ? null : file, lang);
		const toc = headings.length >= 4 || (headings.length > 0 && plain.length > 1800) ? `<ul>${headings.map(({ id, title, nested }) =>
			`<li${nested ? ' class="nested"' : ''}><a href="#${esc(id)}">${esc(title)}</a></li>`).join('')}</ul>` : '';
		const groupTitle = localized(group.slice(1, 3), lang);
		const entries = group[3];
		const position = entries.indexOf(entry);
		const steps = [[entries[position - 1], t.prev], [entries[position + 1], t.next]].map(([nearby, label]) =>
			nearby ? `<a href="${route(lang, nearby[0])}"><small>${label}</small>${esc(localized(nearby.slice(1, 3), lang))}</a>` : '<span></span>').join('');
		const status = Object.values(notices).find(item => item.topics.includes(slug));
		const notice = status ? `<aside class="doc-notice" aria-label="${esc(localized(status.label, lang))}"><strong>${esc(localized(status.label, lang))}</strong>
			<p>${esc(localized(status.message, lang))}</p><div>${link(lang, status.target, localized(topics.find(({ entry }) => entry[0] === status.target).entry.slice(1, 3), lang))}
			· ${link(lang, 'paused-branches', lang === 'zh-CN' ? '暂停维护声明' : 'Maintenance notice')}</div></aside>` : '';
		const fallback = contentLang !== lang ? `<p class="fallback">${t.fallback}</p>` : '';
		const article = `<nav class="crumbs" aria-label="${t.menu}"><a href="${route(lang)}">${t.home}</a><span>/</span><a href="${route(lang, 'index')}#${group[0]}">${groupTitle}</a></nav>
		<article class="prose"><h1>${esc(title)}</h1>${notice}${fallback}${toc ? `<details class="inline-toc"><summary>${t.toc}</summary>${toc}</details>` : ''}<div class="article-body" lang="${contentLang}">${html}</div></article>
		${file ? `<p class="source"><a href="${sourceUrl(file)}">${t.source}</a></p>` : ''}<nav class="page-nav" aria-label="${t.menu}">${steps}</nav>`;
		write(`${lang}/${slug}/index.html`, page(lang, slug, title, article, toc));
		search.push({ title, group: groupTitle, url: route(lang, slug), text: plain });
	}
	write(`${lang}/search.json`, JSON.stringify(search));
}
write('index.html', page('en', '', labels.en.home, homepage('en'), '', 'root'));
for (const lang of langs) {
	const t = labels[lang];
	const errorPage = page(lang, 'index', t.notFound, `<article class="prose"><h1>${t.notFound}</h1><p><a href="${route(lang, 'index')}">${t.all}</a></p></article>`);
	write(`${lang}/404.html`, errorPage);
	if (lang === 'en')
		write('404.html', errorPage);
}
console.log(`Built ${topics.length} topics in ${langs.length} locales from ${revision.slice(0, 12)}.`);
if (missingLinks.size)
	console.warn(`Unresolved repository links:\n${[...missingLinks].join('\n')}`);
if (process.argv[2] === '--snapshot') {
	const destination = process.argv[3];
	if (!destination || archived)
		throw new Error('Specify a Site checkout directory for the documentation snapshot.');
	const snapshotPath = path.resolve(destination, 'snapshot');
	for (const file of usedFiles) {
		const target = path.join(snapshotPath, file);
		mkdirSync(path.dirname(target), { recursive: true });
		writeFileSync(target, source(file));
	}
	writeFileSync(path.join(snapshotPath, 'source.json'), JSON.stringify({ revision, paths }, null, 2) + '\n');
}
