const form = document.querySelector("#ad-submission-form");
const creativeUrl = document.querySelector("#ad-creative-url");
const feedback = document.querySelector("#ad-creative-url-feedback");
const submitButton = form.querySelector('button[type="submit"]');
const invalidUrlMessage = "请填写完整的 HTTP 或 HTTPS 素材地址。";

let checkedUrl;

creativeUrl.addEventListener("input", () => {
    feedback.textContent = "";
});

creativeUrl.addEventListener("invalid", () => {
    feedback.textContent = invalidUrlMessage;
});

form.addEventListener("submit", async (event) => {
    const enteredUrl = creativeUrl.value.trim();
    if (enteredUrl === checkedUrl) {
        return;
    }

    event.preventDefault();
    if (submitButton.disabled) {
        return;
    }

    const imageUrl = parseImageUrl(enteredUrl);
    if (!imageUrl) {
        feedback.textContent = invalidUrlMessage;
        creativeUrl.focus();
        return;
    }

    submitButton.disabled = true;
    feedback.textContent = "正在检查素材图片…";
    const loaded = await canLoadImage(imageUrl);
    submitButton.disabled = false;

    if (creativeUrl.value.trim() !== enteredUrl) {
        return;
    }
    if (!loaded) {
        feedback.textContent = "打不开这张图片，请填写可以直接打开图片的地址。";
        creativeUrl.focus();
        return;
    }

    feedback.textContent = "";
    checkedUrl = enteredUrl;
    form.requestSubmit(submitButton);
    checkedUrl = undefined;
});

function parseImageUrl(value) {
    if (/\s/.test(value)) {
        return null;
    }
    try {
        const url = new URL(value);
        return url.protocol === "http:" || url.protocol === "https:" ? url.href : null;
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
