const input = document.querySelector('#search');
const results = document.querySelector('#search-results');
const lang = document.documentElement.lang;
const normalize = value => value.toLocaleLowerCase(lang).normalize('NFKC');
let request;
let generation = 0;

input.disabled = false;
function closeSearch() {
	generation++;
	results.hidden = true;
}

async function updateSearch() {
	const current = ++generation;
	const terms = normalize(input.value.trim()).split(/\s+/).filter(Boolean);
	if (terms.length === 0) {
		results.hidden = true;
		return;
	}
	request ??= fetch(`/${lang}/search.json`).then(response => {
		if (!response.ok)
			throw new Error('Search index unavailable');
		return response.json();
	});
	let index;
	try {
		index = await request;
	} catch {
		request = undefined;
		if (current === generation)
			showSearchMessage(input.parentElement.dataset.error);
		return;
	}
	if (current !== generation)
		return;
	const matches = [];
	for (const entry of index) {
		const title = normalize(entry.title);
		const group = normalize(entry.group);
		const text = normalize(entry.text);
		let score = 0;
		for (const term of terms) {
			const weight = title.includes(term) ? 8 : group.includes(term) ? 4 : text.includes(term) ? 1 : 0;
			if (!weight) {
				score = 0;
				break;
			}
			score += weight;
		}
		if (score)
			matches.push({ ...entry, score });
	}
	results.replaceChildren();
	for (const entry of matches.sort((a, b) => b.score - a.score).slice(0, 12)) {
		const item = document.createElement('li');
		const link = document.createElement('a');
		link.href = entry.url;
		link.textContent = entry.title;
		const group = document.createElement('small');
		group.textContent = entry.group;
		link.append(group);
		item.append(link);
		results.append(item);
	}
	if (!matches.length)
		showSearchMessage(input.parentElement.dataset.empty);
	results.hidden = false;
}

function showSearchMessage(message) {
	const item = document.createElement('li');
	const text = document.createElement('span');
	text.textContent = message;
	text.setAttribute('role', 'status');
	item.append(text);
	results.replaceChildren(item);
	results.hidden = false;
}

input.addEventListener('input', updateSearch);
input.addEventListener('focus', updateSearch);
document.addEventListener('click', event => {
	if (!input.parentElement.contains(event.target))
		closeSearch();
});
document.addEventListener('focusin', event => {
	if (!input.parentElement.contains(event.target))
		closeSearch();
});
document.addEventListener('keydown', event => {
	if (event.key === '/' && !event.altKey && !event.metaKey && !event.ctrlKey &&
	    !event.target.closest('input, textarea, [contenteditable]')) {
		event.preventDefault();
		input.focus();
	}
	if (event.key === 'Escape' && input.parentElement.contains(event.target)) {
		input.focus();
		closeSearch();
	}
	if (event.key === 'ArrowDown' && event.target === input && !results.hidden) {
		event.preventDefault();
		results.querySelector('a')?.focus();
	}
});

const navigation = document.querySelector('.nav-shell');
const compact = matchMedia('(max-width: 51.99rem)');
const { read, save, browserLocale } = window.wikiPreferences;
function syncNavigation() {
	navigation.open = !compact.matches && read('navigation') !== 'closed';
}
syncNavigation();
compact.addEventListener('change', syncNavigation);
navigation.querySelector('summary').addEventListener('click', () => {
	if (!compact.matches)
		save('navigation', navigation.open ? 'closed' : 'open');
});

const preferences = document.querySelector('.preferences');
const theme = document.querySelector('#theme');
theme.value = document.documentElement.dataset.theme ?? 'system';
theme.addEventListener('change', () => {
	save('theme', theme.value);
	if (theme.value === 'system')
		delete document.documentElement.dataset.theme;
	else
		document.documentElement.dataset.theme = theme.value;
});
const locale = document.querySelector('#language');
const language = read('language') ?? 'system';
locale.value = language === 'system' && browserLocale() !== lang ? lang : language;
locale.addEventListener('change', () => {
	const preference = locale.value;
	save('language', preference);
	const target = preference === 'system' ? browserLocale() : preference;
	if (target === lang)
		return;
	const topic = locale.dataset.topic;
	const sameDocument = [lang, target].every(code => code !== 'zh-CN');
	window.location.assign('/' + target + '/' + (topic ? topic + '/' : '') + location.search + (sameDocument ? location.hash : ''));
});
document.addEventListener('pointerdown', event => {
	if (!preferences.contains(event.target))
		preferences.open = false;
});
preferences.addEventListener('keydown', event => {
	if (preferences.open && event.key === 'Escape') {
		preferences.open = false;
		preferences.querySelector('summary').focus();
	}
});

const inlineDirectory = document.querySelector('.inline-toc');
const progress = document.querySelector('.reading');
if (progress && inlineDirectory) {
	const article = document.querySelector('.prose');
	const header = document.querySelector('.top');
	const links = Array.from(inlineDirectory.querySelectorAll('a'));
	const positions = links.map(link => document.getElementById(decodeURIComponent(link.hash.slice(1))));
	const directories = [links, Array.from(document.querySelectorAll('.toc a'))];
	let scheduled = false;
	let lastActive = -2;
	function updateReading() {
		scheduled = false;
		const line = header.getBoundingClientRect().bottom + 32;
		const bounds = article.getBoundingClientRect();
		const distance = Math.max(bounds.height - window.innerHeight + line, 1);
		progress.value = Math.max(0, Math.min(100, (line - bounds.top) * 100 / distance));
		const active = positions.findLastIndex(heading => heading.getBoundingClientRect().top <= line + 1);
		if (active !== lastActive) {
			for (const list of directories) {
				list[lastActive]?.removeAttribute('aria-current');
				list[active]?.setAttribute('aria-current', 'location');
			}
			lastActive = active;
		}
	}
	function scheduleReading() {
		if (scheduled)
			return;
		scheduled = true;
		requestAnimationFrame(updateReading);
	}
	window.addEventListener('scroll', scheduleReading, { passive: true });
	const readingObserver = new ResizeObserver(scheduleReading);
	readingObserver.observe(article);
	readingObserver.observe(header);
	scheduleReading();
}
