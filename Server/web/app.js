'use strict';
const $ = (id) => document.getElementById(id);
let identity = null,
	policy = null,
	sending = false,
	connectionOK = false,
	refreshing = false;
let trackingTimer = null,
	trackingID = null,
	trackingUntil = 0;
let drawMode = false,
	drawHasInk = false,
	supportsRaster = false,
	drawActive = false,
	drawUndo = [];
const canvas = $('draw-canvas'),
	drawContext = canvas.getContext('2d', { willReadFrequently: true });
const countCharacters = () => Array.from($('text').value).length;
// The managed Relay ships one script. Keep the UI catalog separate from API values.
const translations = {
	"Language": ["语言", "言語", "Språk"],
	"System": ["跟随系统", "システム", "System"],
	"Skip to note editor": ["跳到纸条编辑器", "エディターに移動", "Gå till redigeraren"],
	"Connecting": ["正在连接", "接続中", "Ansluter"],
	"Write a note": ["写纸条", "メモを作成", "Skriv en lapp"],
	"Leave a note": ["留张纸条", "メモを残す", "Lämna en lapp"],
	"Content": ["内容", "内容", "Innehåll"],
	"Text note": ["文字", "テキスト", "Text"],
	"Drawing": ["手绘", "手描き", "Teckning"],
	"Drawing editor": ["手绘编辑器", "手描きエディター", "Ritverktyg"],
	"Pen": ["笔宽", "線幅", "Penna"],
	"Height": ["高度", "高さ", "Höjd"],
	"Undo": ["撤销", "元に戻す", "Ångra"],
	"Clear": ["清空", "消去", "Rensa"],
	"Draw here with a finger, stylus or mouse": ["用手指、触控笔或鼠标在这里绘制", "指、ペン、マウスで描画", "Rita med finger, penna eller mus"],
	"576-pixel print area. Draw with a finger, stylus or mouse. Each row uses one quota unit; a caption uses one per character. The receiving client applies the owner's template.": ["打印宽度为 576 像素。可用手指、触控笔或鼠标绘制。每行图像和每个说明文字各占一个配额单位。接收端会应用机主模板。", "印刷幅は576ピクセルです。指やペン、マウスで描けます。画像は1行、説明は1文字につき1単位を使用します。受信側で所有者のテンプレートが適用されます。", "Utskriftsbredden är 576 pixlar. Rita med finger, penna eller mus. Varje bildrad och varje tecken i bildtexten använder en enhet. Mottagaren använder ägarens mall."],
	"Something worth putting on paper\u2026": ["写点想印在纸上的话…", "紙に残したいことを入力…", "Något att spara på papper…"],
	"Optional caption\u2026": ["添加说明（可选）…", "説明（任意）…", "Valfri bildtext…"],
	"Content used and limit": ["已用量与上限", "使用量と上限", "Använt och gräns"],
	"Use a submission key": ["使用投稿密钥", "送信キーを使う", "Använd en inlämningsnyckel"],
	"Submission key": ["投稿密钥", "送信キー", "Inlämningsnyckel"],
	"Paste your key": ["粘贴密钥", "キーを貼り付け", "Klistra in nyckeln"],
	"Use a key or full passphrase. Only the session is remembered.": ["请输入密钥或完整口令。仅保留会话。", "キーまたは完全なパスフレーズを入力。セッションのみ保持します。", "Ange nyckeln eller hela lösenfrasen. Bara sessionen sparas."],
	"Sign in": ["登录", "ログイン", "Logga in"],
	"Sign out": ["退出登录", "ログアウト", "Logga ut"],
	"Send note": ["发送纸条", "送信", "Skicka lapp"],
	"Sending\u2026": ["正在发送…", "送信中…", "Skickar…"],
	"Preparing identity\u2026": ["正在准备身份…", "認証の準備中…", "Förbereder identitet…"],
	"Identity & privacy": ["身份与隐私", "認証とプライバシー", "Identitet och integritet"],
	"The owner can inspect your note and delivery metadata. This page shows only your own task status. Task content is never returned.": ["机主可以查看纸条及投递信息。本页仅显示你自己的任务状态，不会返回纸条内容。", "所有者はメモと配信情報を確認できます。このページには自分の送信状況だけが表示され、本文は返されません。", "Ägaren kan se din lapp och leveransinformation. Här visas bara status för dina egna jobb. Innehållet skickas aldrig tillbaka."],
	"Recent submissions": ["最近投稿", "最近の送信", "Senaste inlämningar"],
	"Recent IDs": ["最近编号", "最近のID", "Senaste ID:n"],
	"Track a note": ["查询纸条", "メモを追跡", "Spåra en lapp"],
	"12-character note ID": ["12 位纸条编号", "12文字のメモID", "Lapp-ID med 12 tecken"],
	"Track ID \u00b7 ABCD-EF12-3456": ["查询编号 · ABCD-EF12-3456", "追跡ID · ABCD-EF12-3456", "Spårnings-ID · ABCD-EF12-3456"],
	"Track": ["查询", "追跡", "Spåra"],
	"Delivery progress": ["投递进度", "配信状況", "Leveransförlopp"],
	"In the inbox": ["已入收件箱", "受信済み", "I inkorgen"],
	"Delivery stage": ["投递阶段", "配信段階", "Leveranssteg"],
	"Delivery workflow": ["投递流程", "配信の流れ", "Leveransflöde"],
	"Queued": ["排队中", "待機中", "I kö"],
	"Waiting for the recipient to accept your note.": ["正在等待接收方领取纸条。", "受信者の受け取りを待っています。", "Väntar på att mottagaren hämtar lappen."],
	"Task details": ["任务详情", "ジョブの詳細", "Jobbdetaljer"],
	"Created": ["创建时间", "作成日時", "Skapad"],
	"Updated": ["更新时间", "更新日時", "Uppdaterad"],
	"The note content is private.": ["纸条内容不公开。", "メモの内容は非公開です。", "Lappens innehåll är privat."],
	"Contact": ["联系", "お問い合わせ", "Kontakt"],
	"Inbox online": ["收件箱在线", "受信箱はオンライン", "Inkorgen är online"],
	"Inbox unavailable": ["收件箱不可用", "受信箱を利用できません", "Inkorgen är inte tillgänglig"],
	"Identity not ready": ["身份尚未就绪", "認証の準備中", "Identiteten är inte klar"],
	"notes this hour": ["本小时纸条数", "この1時間のメモ数", "lappar denna timme"],
	"Anonymous browser": ["匿名浏览器", "匿名ブラウザー", "Anonym webbläsare"],
	"Signed in": ["已登录", "ログイン済み", "Inloggad"],
	"No active identity": ["暂无有效身份", "認証されていません", "Ingen aktiv identitet"],
	"Accepted by inbox": ["收件箱已接收", "受信箱に届きました", "Mottagen i inkorgen"],
	"Accepted. Tracking your delivery status\u2026": ["已接收，正在跟踪投递状态…", "受信済み。配信状況を確認中…", "Mottagen. Spårar leveransen…"],
	"Acceptance receipt only. This A key has no status permission.": ["仅提供接收回执。此 A 密钥无权查询状态。", "受領証のみです。このAキーでは状況を確認できません。", "Endast kvitto. Denna A-nyckel saknar behörighet att se status."],
	"Status only. Content and delivery metadata are available only in the owner\u2019s C management panel.": ["仅显示状态。内容与投递信息仅机主可在 C 管理面板查看。", "状態のみ表示します。本文と配信情報は所有者のC管理画面でのみ確認できます。", "Endast status visas. Innehåll och leveransdata finns bara i ägarens C-panel."],
	"partitions": ["分区", "ブロック", "delar"],
	"Accepted": ["已接收", "受信済み", "Mottagen"],
	"Content is never returned to this webpage.": ["本页不会返回纸条内容。", "本文はこのページに返されません。", "Innehållet skickas aldrig tillbaka till sidan."],
	"Status could not be refreshed. The last result remains visible.": ["刷新失败，仍显示上次结果。", "更新できません。前回の結果を表示しています。", "Kunde inte uppdatera. Senaste resultatet visas."],
	"Enter the 12-character note ID from your receipt.": ["请输入回执上的 12 位纸条编号。", "受領証の12文字のメモIDを入力してください。", "Ange lappens ID med 12 tecken från kvittot."],
	"This A key allows submission only; delivery status is unavailable.": ["此 A 密钥仅可投稿，无法查询投递状态。", "このAキーは送信専用です。配信状況は確認できません。", "Denna A-nyckel kan bara skicka, inte visa status."],
	"A network failure may hide an accepted task; do not resend automatically.": ["网络故障时任务可能已被接收，请勿自动重发。", "通信障害でも受信済みの場合があります。自動再送しないでください。", "Jobbet kan ha tagits emot trots nätverksfel. Skicka inte om automatiskt."],
	"queued": ["排队中", "待機中", "I kö"],
	"claimed": ["已领取", "取得済み", "Hämtad"],
	"printing": ["正在打印", "印刷中", "Skriver ut"],
	"sent": ["已发送", "送信済み", "Skickad"],
	"confirmed": ["已确认", "確認済み", "Bekräftad"],
	"rejected": ["已拒绝", "拒否されました", "Avvisad"],
	"unknown": ["状态未知", "状態不明", "Okänd status"],
	"Failed to fetch": ["网络请求失败", "通信に失敗しました", "Nätverksfel"],
	"csrf_required": ["会话已过期，请刷新页面。", "セッションが切れました。再読み込みしてください。", "Sessionen har gått ut. Ladda om sidan.", "Session expired. Reload the page."],
	"network_failure": ["无法连接服务器，请检查网络。", "サーバーに接続できません。接続を確認してください。", "Kan inte nå servern. Kontrollera anslutningen.", "Cannot reach the server. Check your connection."],
	"job_not_found": ["未找到纸条，请检查编号。", "メモが見つかりません。IDを確認してください。", "Lappen hittades inte. Kontrollera ID:t.", "Note not found. Check the ID."],
	"invalid_credential": ["密钥或口令无效。", "キーまたはパスフレーズが無効です。", "Ogiltig nyckel eller lösenfras.", "Invalid key or passphrase."],
	"identity_size_limit": ["内容超过长度上限。", "内容が長すぎます。", "Innehållet är för långt.", "Content exceeds the length limit."],
	"authentication_rate_limited": ["登录过于频繁，请稍后重试。", "しばらくしてから再試行してください。", "För många försök. Försök igen senare.", "Too many sign-in attempts. Try again later."],
	"identity_or_global_quota_reached": ["已超出配额。", "利用上限に達しました。", "Kvoten är förbrukad.", "Quota reached."],
};
const languages = ['zh', 'ja', 'sv', 'en'];
const picker = $('language');
try { picker.value = localStorage.getItem('paperang.relay.language') || 'auto'; } catch {}
if (!picker.value) picker.value = 'auto';
let locale;
function t(key) {
	return translations[key]?.[languages.indexOf(locale)] ?? key;
}

// Capture only the original UI copy, before the first API response or user edit.
const labels = [];
const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
while (walker.nextNode()) {
	const node = walker.currentNode;
	const key = node.data.trim();
	const original = node.data;
	if (Object.hasOwn(translations, key)) labels.push(() => { node.data = original.replace(key, () => t(key)); });
}
for (const el of document.querySelectorAll('[aria-label], [placeholder]')) {
	for (const attr of ['aria-label', 'placeholder']) {
		const key = el.getAttribute(attr);
		if (key) labels.push(() => el.setAttribute(attr, t(key)));
	}
}
let currentJob, currentError = '', uncertain = false, stale = false;
function localize() {
	locale = picker.value === 'auto'
		? navigator.languages.map(tag => tag.toLowerCase().split('-')[0]).find(tag => languages.includes(tag)) || 'en'
		: picker.value;
	document.documentElement.lang = locale === 'zh' ? 'zh-CN' : locale;
	document.title = 'etel — ' + t('Leave a note') + ' · v' + document.querySelector('meta[name=application-version]').content;
	for (const apply of labels) apply();
	$('printer').textContent = t(connectionOK ? 'Inbox online' : refreshing ? 'Connecting' : 'Inbox unavailable');
	if (drawMode) $('text').placeholder = t('Optional caption…');
	updateForm();
	if (currentJob) renderJob(currentJob);
	if (stale) $('detail').textContent = t('Status could not be refreshed. The last result remains visible.');
	error(currentError, uncertain);
}
picker.onchange = () => {
	try { localStorage.setItem('paperang.relay.language', picker.value); } catch {}
	localize();
};
window.addEventListener('languagechange', () => { if (picker.value === 'auto') localize(); });

function error(message = '', pending = false)
{
	if (['invalid_or_revoked_credential', 'invalid_or_expired_credential', 'invalid_session'].includes(message))
		message = 'invalid_credential';
	currentError = message;
	uncertain = pending;
	$('error').textContent = t(message) + (pending ? ' ' + t('A network failure may hide an accepted task; do not resend automatically.') : '');
	$('error').hidden = !message;
}
async function request(path, body)
{
	const response = await fetch('/v2/' + path, {
		method: body ? 'POST' : 'GET',
		credentials: 'same-origin',
		cache: 'no-store',
		signal: AbortSignal.timeout(8000),
		headers: body ? { 'Content-Type': 'application/json', 'X-CSRF-Token': identity?.csrf || '' } : {},
		body: body ? JSON.stringify(body) : undefined,
	}).catch(() => { throw new Error("network_failure"); });
	const value = await response.json();
	if (!response.ok)
	{
		const error = new Error(value.error || `HTTP ${response.status}`);
		error.status = response.status;
		throw error;
	}
	return value;
}
function browserID()
{
	let value = localStorage.getItem('paperang.browser.v2');
	if (!/^psb_[a-f0-9]{32}$/.test(value || ''))
	{
		value =
			'psb_' +
			Array.from(crypto.getRandomValues(new Uint8Array(16)), (n) =>
				n.toString(16).padStart(2, '0'),
			).join('');
		localStorage.setItem('paperang.browser.v2', value);
	}
	return value;
}
function updateForm()
{
	const limit =
		identity?.quota?.effective?.max_length ??
		policy?.[identity?.anonymous ? 'anonymous_max_length' : 'authenticated_max_length'];
	const length = countCharacters() + (drawMode ? canvas.height : 0);
	const quota = identity?.quota;
	const exhausted =
		quota &&
		Date.now() / 1000 < quota.resetAt &&
		(quota.usage.jobs >= quota.effective.hourly_limit ||
			quota.usage.units + length > quota.effective.hourly_chars);
	$('count').textContent = `${length} / ${limit ?? '—'}`;
	$('send').disabled =
		exhausted ||
		sending ||
		!identity ||
		!connectionOK ||
		!limit ||
		length > limit ||
		(drawMode ? !drawHasInk : !$('text').value.trim());
	$('send-label').textContent = sending ? t('Sending…') : t('Send note');
	for (const id of ['text', 'compose-mode', 'draw-height', 'pen-size', 'draw-clear', 'draw-undo'])
		$(id).disabled = sending;
	$('identity-status').textContent = identity ? (identity.anonymous ? t('Anonymous browser') : identity.name) : t('Identity not ready');
	$('quota-status').textContent = quota
		? `${quota.usage.jobs} / ${quota.effective.hourly_limit} ${t('notes this hour')}`
		: '';
	$('identity-reference').textContent = identity
		? `${identity.anonymous ? t('Anonymous browser') : t('Signed in')} · ${identity.role} · ${identity.user_id}`
		: t('No active identity');
	$('count').classList.toggle('over', Boolean(limit && length > limit));
}
function showHistory()
{
	const list = $('history-list');
	list.replaceChildren();
	try
	{
		const rows = JSON.parse(localStorage.getItem('paperang.history.v2') || '[]');
		if (!Array.isArray(rows)) return;
		for (const row of rows.slice(0, 20))
		{
			if (!/^[A-F0-9]{12}$/.test(row.shortID || '')) continue;
			const button = document.createElement('button');
			button.type = 'button';
			button.textContent = row.shortID;
			button.addEventListener('click', () => lookup(row.shortID));
			list.append(button);
		}
	} catch
	{}
}
function remember(job)
{
	try
	{
		const saved = JSON.parse(localStorage.getItem('paperang.history.v2') || '[]');
		const rows = Array.isArray(saved) ? saved : [];
		localStorage.setItem(
			'paperang.history.v2',
			JSON.stringify(
				[{ id: job.id, shortID: job.shortID }, ...rows.filter((x) => x.id !== job.id)].slice(0, 20),
			),
		);
		showHistory();
	} catch
	{}
}
function renderJob(job)
{
	if (currentJob !== job) stale = false;
	currentJob = job;
	$('delivery').hidden = false;
	$('result').textContent = job.accepted ? t('Accepted by inbox') : t(job.state);
	$('reference').textContent = job.shortID || job.id;
	$('detail').textContent = job.accepted
		? job.statusReadable
			? t('Accepted. Tracking your delivery status…')
			: t('Acceptance receipt only. This A key has no status permission.')
		: t('Status only. Content and delivery metadata are available only in the owner’s C management panel.');
	$('task-created').textContent = job.created ? new Date(job.created * 1000).toLocaleString(document.documentElement.lang) : '—';
	$('task-updated').textContent = job.updated ? new Date(job.updated * 1000).toLocaleString(document.documentElement.lang) : '—';
	const order = ['queued', 'claimed', 'printing', 'sent', 'confirmed'];
	const stage = order.indexOf(job.state) + 1;
	const counted = job.progress && Number.isFinite(job.progress.percent);
	const showProgress = !job.accepted && stage > 0;
	document.querySelector('.progress-heading').hidden = !showProgress;
	document.querySelector('.progress-track').hidden = !showProgress;
	$('progress').value = counted
		? 40 + Math.min(100, Math.max(0, job.progress.percent)) * 0.2
		: Math.max(0, stage) * 20;
	$('progress-count').textContent = counted
		? `${job.progress.completed} / ${job.progress.total} ${t('partitions')} · ${job.progress.percent}%`
		: t(job.state) || t('Accepted');
	$('detail-access').textContent = t('Content is never returned to this webpage.');
}
async function pollCurrent()
{
	clearTimeout(trackingTimer);
	if (!trackingID || Date.now() > trackingUntil) return;
	const active = trackingID;
	try
	{
		const job = await request('jobs/lookup/' + active);
		if (active !== trackingID) return;
		renderJob(job);
		if (['confirmed', 'unknown', 'rejected'].includes(job.state)) return;
	} catch (e)
	{
		stale = true;
		$('detail').textContent = t('Status could not be refreshed. The last result remains visible.');
		if (e.status === 401 || e.status === 403 || e.status === 404)
		{
			error(e.message);
			return;
		}
	}
	if (active === trackingID) trackingTimer = setTimeout(pollCurrent, document.hidden ? 5000 : 2000);
}
async function lookup(id)
{
	clearTimeout(trackingTimer);
	trackingID = null;
	try
	{
		const normalized = id.trim().replace(/-/g, '').toUpperCase();
		if (!/^[0-9A-Z]{12}$/.test(normalized)) {
			error('Enter the 12-character note ID from your receipt.');
			return;
		}
		const job = await request('jobs/lookup/' + normalized);
		renderJob(job);
		error();
		trackingID = normalized;
		trackingUntil = Date.now() + 15 * 60 * 1000;
		trackingTimer = setTimeout(pollCurrent, 2000);
	} catch (e)
	{
		error(
			e.message === 'status_read_forbidden'
				? 'This A key allows submission only; delivery status is unavailable.'
				: e.message,
		);
	}
}
$('lookup').addEventListener('submit', (e) =>
{
	e.preventDefault();
	lookup($('lookup-id').value);
});
$('login').addEventListener('click', async () =>
{
	try
	{
		await request('auth/login', { credential: $('key').value.trim() });
		$('key').value = '';
		identity = await request('auth/me');
		error();
		updateForm();
	} catch (e)
	{
		error(e.message);
	}
});
$('logout').addEventListener('click', async () =>
{
	try
	{
		await request('auth/logout', {});
		identity = null;
		trackingID = null;
		currentJob = null;
		stale = false;
		$('delivery').hidden = true;
		clearTimeout(trackingTimer);
		await initialize();
	} catch (e)
	{
		error(e.message);
	}
});
$('note').addEventListener('submit', async (e) =>
{
	e.preventDefault();
	if ($('send').disabled) return;
	sending = true;
	updateForm();
	error();
	try
	{
		const body = {
			text: $('text').value,
			request_id: crypto.randomUUID(),
			browser: {
				language: navigator.language || '',
				platform: navigator.userAgentData?.platform || navigator.platform || '',
			},
		};
		if (drawMode) body.content = await drawingContent();
		const job = await request('jobs', body);
		remember(job);
		renderJob(job);
		try
		{
			identity = await request('auth/me');
		} catch
		{}
		$('text').value = '';
		if (drawMode) clearDrawing();
		if (job.statusReadable) await lookup(job.shortID);
	} catch (e)
	{
		error(e.message, true);
	} finally
	{
		sending = false;
		updateForm();
	}
});
async function initialize()
{
	if (refreshing) return;
	refreshing = true;
	try
	{
		const data = await request('public/status');
		policy = data.policy;
		supportsRaster = data.capabilities.contentTypes.includes('raster1');
		$('compose-mode').querySelector('option[value="raster1"]').disabled = !supportsRaster;
		try
		{
			identity = await request('auth/me');
		} catch (e)
		{
			if (e.status !== 401) throw e;
			identity = null;
			if (policy.allow_anonymous)
			{
				await request('auth/anonymous', { browser_id: browserID() });
				identity = await request('auth/me');
			}
		}
		connectionOK = true;
		$('printer').textContent = t('Inbox online');
		$('dot').className = 'online';
	} catch (e)
	{
		connectionOK = false;
		$('printer').textContent = t('Inbox unavailable');
		$('dot').className = '';
		error(e.message);
	} finally
	{
		refreshing = false;
		updateForm();
	}
}
function clearDrawing()
{
	drawContext.fillStyle = '#fff';
	drawContext.fillRect(0, 0, canvas.width, canvas.height);
	drawHasInk = false;
	drawActive = false;
	drawUndo = [];
	updateForm();
}
function drawSnapshot()
{
	drawUndo.push({ pixels: drawContext.getImageData(0, 0, canvas.width, canvas.height), ink: drawHasInk });
	if (drawUndo.length > 10) drawUndo.shift();
}
function drawPoint(event)
{
	const rect = canvas.getBoundingClientRect();
	return [
		((event.clientX - rect.left) * canvas.width) / rect.width,
		((event.clientY - rect.top) * canvas.height) / rect.height,
	];
}
canvas.addEventListener('pointerdown', (event) =>
{
	if (sending || drawActive) return;
	event.preventDefault();
	drawSnapshot();
	canvas.setPointerCapture(event.pointerId);
	drawActive = true;
	const [x, y] = drawPoint(event);
	drawContext.strokeStyle = '#000';
	drawContext.fillStyle = '#000';
	drawContext.lineWidth = Number($('pen-size').value);
	drawContext.lineCap = 'round';
	drawContext.lineJoin = 'round';
	drawContext.beginPath();
	drawContext.arc(x, y, drawContext.lineWidth / 2, 0, Math.PI * 2);
	drawContext.fill();
	drawContext.beginPath();
	drawContext.moveTo(x, y);
	drawHasInk = true;
	updateForm();
});
canvas.addEventListener('pointermove', (event) =>
{
	if (!drawActive || sending) return;
	event.preventDefault();
	const [x, y] = drawPoint(event);
	drawContext.lineTo(x, y);
	drawContext.stroke();
});
for (const kind of ['pointerup', 'pointercancel', 'lostpointercapture'])
	canvas.addEventListener(kind, () =>
	{
		drawActive = false;
	});
$('draw-undo').addEventListener('click', () =>
{
	if (sending) return;
	const previous = drawUndo.pop();
	if (previous)
	{
		drawContext.putImageData(previous.pixels, 0, 0);
		drawHasInk = previous.ink;
		updateForm();
	}
});
$('draw-clear').addEventListener('click', () =>
{
	if (!sending) clearDrawing();
});
$('draw-height').addEventListener('change', () =>
{
	if (sending) return;
	const image = drawContext.getImageData(0, 0, canvas.width, canvas.height);
	canvas.height = Number($('draw-height').value);
	drawContext.fillStyle = '#fff';
	drawContext.fillRect(0, 0, canvas.width, canvas.height);
	drawContext.putImageData(image, 0, 0);
	drawUndo = [];
	drawHasInk = drawContext
		.getImageData(0, 0, canvas.width, canvas.height)
		.data.some((v, i) => i % 4 !== 3 && v < 128);
	updateForm();
});
$('compose-mode').addEventListener('change', () =>
{
	if (sending) return;
	drawMode = $('compose-mode').value === 'raster1';
	$('drawing').hidden = !drawMode;
	$('text').required = !drawMode;
	$('text').placeholder = drawMode ? t('Optional caption…') : t('Something worth putting on paper…');
	updateForm();
});
async function drawingContent()
{
	// Snapshot pixels before any await. Always composite white and pack MSB first.
	const width = canvas.width,
		height = canvas.height,
		pixels = drawContext.getImageData(0, 0, width, height).data;
	const data = new Uint8Array((width / 8) * height);
	for (let i = 0; i < width * height; i++)
	{
		const offset = i * 4;
		const gray =
			(pixels[offset] * 0.2126 + pixels[offset + 1] * 0.7152 + pixels[offset + 2] * 0.0722) *
				(pixels[offset + 3] / 255) +
			255 * (1 - pixels[offset + 3] / 255);
		if (gray < 128) data[i >> 3] |= 1 << (7 - (i % 8));
	}
	// Base64 stays small (at most 134400 characters at the protocol's height limit).
	let raw = '';
	for (let start = 0; start < data.length; start += 8192)
		raw += String.fromCharCode(...data.subarray(start, start + 8192));
	const result = {
		schemaVersion: 1,
		type: 'raster1',
		width,
		height,
		encoding: 'base64',
		bitOrder: 'msb-first',
		blackIsOne: true,
		data: btoa(raw),
	};
	if (globalThis.crypto?.subtle)
		result.sha256 = Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256', data)))
			.map((v) => v.toString(16).padStart(2, '0'))
			.join('');
	return result;
}
clearDrawing();

$('text').addEventListener('input', updateForm);
showHistory();
localize();
initialize();
setInterval(() =>
{
	if (!sending && !document.hidden) initialize();
}, 30000);
document.addEventListener('visibilitychange', () =>
{
	if (!document.hidden && !sending) initialize();
});
