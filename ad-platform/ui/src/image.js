export function parseImageUrl(value) {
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

export function canLoadImage(source) {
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
