<script setup>
import { ref, onMounted, onUnmounted } from 'vue'

const props = defineProps({ visitor: String })
const ad = ref(null)
let seq = 0
let observer
let exposure
const preview = ref(null)
const ready = ref(false)

async function report(id, type) {
    try {
        const res = await fetch('/api/events', {
            method: 'POST', headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ deliveryId: id, type }), keepalive: true
        })
        return res.ok && (await res.json()).accepted
    } catch {
        return false
    }
}

function show(id) {
    if (!exposure) exposure = report(id, 'view')
    return exposure
}

function watchImage(event) {
    ready.value = true
    const id = ad.value.deliveryId
    observer = new IntersectionObserver(([entry], obs) => {
        if (!entry.isIntersecting || ad.value?.deliveryId !== id) return
        obs.disconnect()
        show(id)
    })
    observer.observe(event.target)
}

async function expand() {
    const id = ad.value.deliveryId
    preview.value.showModal()
    if (await show(id) || await report(id, 'view')) await report(id, 'click')
}

onUnmounted(() => observer?.disconnect())

async function requestAd() {
    ready.value = false
    observer?.disconnect()
    exposure = null
    const id = ++seq
    ad.value = null
    try {
        const res = await fetch('/api/ad', { method: 'POST', body: new URLSearchParams({ visitor: props.visitor }) })
        if (!res.ok) return
        const data = await res.json()
        if (seq === id && data.filled) ad.value = data
    } catch {
        if (seq === id) ad.value = null
    }
}

onMounted(requestAd)
</script>

<template>
    <aside v-if="ad" aria-label="推广内容" class="card promo">
        <div class="by"><b>推荐好物</b><small>广告</small></div>
        <button class="creative" :disabled="!ready" @click="expand">
            <img :src="ad.imgUrl" :alt="ad.name" referrerpolicy="no-referrer" @load="watchImage" @error="ad = null">
            <strong>{{ ad.name }}</strong>
        </button>
        <dialog ref="preview" aria-label="广告大图">
            <button @click="preview.close()">关闭</button>
            <img :src="ad.imgUrl" alt="" referrerpolicy="no-referrer">
        </dialog>
    </aside>
</template>