const form = document.querySelector("#ad-submission-form");
const urlInput = document.querySelector("#ad-creative-url");
const feedback = document.querySelector("#ad-creative-url-feedback");
const submitBtn = form.querySelector('button[type="submit"]');
const urlErr = "请填写完整的 HTTP 或 HTTPS 素材地址。";

let validUrl;

urlInput.addEventListener("input", () => {
	feedback.textContent = "";
});

urlInput.addEventListener("invalid", () => {
	feedback.textContent = urlErr;
});

form.addEventListener("submit", async (event) => {
	const inputUrl = urlInput.value.trim();
	if (inputUrl === validUrl) {
		return;
	}

	event.preventDefault();
	if (submitBtn.disabled) {
		return;
	}

	const imgUrl = parseImageUrl(inputUrl);
	if (!imgUrl) {
		feedback.textContent = urlErr;
		urlInput.focus();
		return;
	}

	submitBtn.disabled = true;
	feedback.textContent = "正在检查素材图片…";
	const loaded = await canLoadImage(imgUrl);
	submitBtn.disabled = false;

	if (urlInput.value.trim() !== inputUrl) {
		return;
	}
	if (!loaded) {
		feedback.textContent = "打不开这张图片，请填写可以直接打开图片的地址。";
		urlInput.focus();
		return;
	}

	feedback.textContent = "";
	validUrl = inputUrl;
	form.requestSubmit(submitBtn);
	validUrl = undefined;
});

function parseImageUrl(value) {
	if (/\s/.test(value)) {
		return null;
	}
	try {
		const url = new URL(value);
		return url.protocol === "http:" || url.protocol === "https:"
			? url.href
			: null;
	} catch {
		return null;
	}
}

function canLoadImage(source) {
	return new Promise((resolve) => {
		const image = new Image();
		image.referrerPolicy = "no-referrer";
		const timeout = window.setTimeout(() => finish(false), 8000);

		function finish(loaded) {
			window.clearTimeout(timeout);
			image.onload = null;
			image.onerror = null;
			resolve(loaded);
		}

		image.onload = () => finish(true);
		image.onerror = () => finish(false);
		image.src = source;
	});
}
