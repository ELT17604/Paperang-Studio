(() => {
	const locales = ['en', 'zh-CN', 'ja', 'sv'];
	const read = key => {
		try { return localStorage.getItem('wiki-' + key); }
		catch { return null; }
	};
	const save = (key, value) => {
		try { localStorage.setItem('wiki-' + key, value); }
		catch { /* Preferences work for this page when storage is unavailable. */ }
	};
	const browserLocale = () => {
		for (const language of navigator.languages ?? [navigator.language]) {
			const tag = language?.toLowerCase();
			if (tag === 'zh' || /^zh-(?:hans|cn|sg)(?:-|$)/.test(tag))
				return 'zh-CN';
			const base = tag?.split('-')[0];
			if (locales.includes(base))
				return base;
		}
		return 'en';
	};
	const theme = read('theme');
	if (theme === 'light' || theme === 'dark')
		document.documentElement.dataset.theme = theme;
	const active = document.documentElement.lang;
	const preference = read('language');
	if (location.pathname === '/' && document.documentElement.dataset.entry === 'root') {
		const preferred = locales.includes(preference) ? preference : browserLocale();
		if (preferred !== active)
			location.replace('/' + preferred + '/' + location.search + location.hash);
	}
	window.wikiPreferences = { active, read, save, browserLocale };
})();
