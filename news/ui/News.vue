<script setup>
import { ref, onMounted, onUnmounted } from 'vue'

const stories = ref([])
const today = new Intl.DateTimeFormat('zh-CN', { dateStyle: 'full' }).format(new Date())
const visitor = ref('demo-a')
const ad = ref(null)
const opened = ref(null)
const error = ref(false)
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

async function load() {
    error.value = false
    try {
        const res = await fetch('/api/stories')
        if (!res.ok) throw new Error()
        stories.value = await res.json()
    } catch {
        error.value = true
    }
}

async function requestAd() {
    ready.value = false
    observer?.disconnect()
    exposure = null
    const id = ++seq
    ad.value = null
    try {
        const res = await fetch('/api/ad', { method: 'POST', body: new URLSearchParams({ visitor: visitor.value }) })
        if (!res.ok) return
        const data = await res.json()
        if (seq === id && data.filled) ad.value = data
    } catch {
        if (seq === id) ad.value = null
    }
}

onMounted(() => {
    load()
    requestAd()
})
</script>

<template>
    <header>
        <strong>江岸日报</strong>
        <span>{{ today }}</span>
        <label>当前访客
            <select v-model="visitor" @change="requestAd">
                <option v-for="id in ['demo-a','demo-b','demo-c','demo-d']" :key="id">{{ id }}</option>
            </select>
        </label>
    </header>
    <main>
        <button v-if="error" @click="load">新闻加载失败，点击重试</button>
        <p v-else-if="!stories.length">正在加载新闻…</p>
        <template v-for="s in stories" :key="s.id">
            <article :class="{ lead: s.id === 1 }">
                <svg v-if="s.id === 1" class="river" viewBox="0 0 500 300" aria-hidden="true">
                    <path fill="#fad5ae" d="M0 0h500v300H0z"/>
                    <circle cx="350" cy="105" r="65" fill="#ed5d36"/>
                    <path fill="#b38473" d="M0 180V90h36v27h25V64h45v76h23V89h36v44h50v47zM410 180v-50h22V96h37v46h31v38z"/>
                    <path fill="#508788" d="M0 173h500v127H0z"/>
                    <path stroke="#1a3743" stroke-width="7" fill="none" d="M0 165h500M140 202V55m235 130V55M0 150Q90 142 140 69Q257 219 375 69Q438 156 500 149"/>
                    <path class="light" stroke="#ffedb2" stroke-width="5" d="M308 194h64m-47 13h54m-78 19h41m-60 19h104m-62 21h35"/>
                    <path fill="#142e38" d="M0 193l287 107H0z"/>
                    <path stroke="#102f50" stroke-width="5" d="M0 168l298 109M60 189v34m73-6v35m80-6v35"/>
                    <g stroke="#102f50" fill="none" stroke-width="3"><path d="M210 68q10 0 14 9q6-9 16-9M246 43q6 0 11 6q4-6 11-6"/></g>
                </svg>
                <div>
                    <small>{{ s.section }}</small>
                    <h2><button :aria-expanded="opened === s.id" @click="opened = opened === s.id ? null : s.id">{{ s.title }}</button></h2>
                    <p>{{ s.intro }}</p>
                    <p v-if="opened === s.id">{{ s.body }}</p>
                </div>
            </article>
            <aside v-if="s.id === 1 && ad" :key="ad.deliveryId" aria-label="广告">
                <button class="creative" :disabled="!ready" @click="expand">
                    <img :src="ad.imgUrl" :alt="ad.name" referrerpolicy="no-referrer" @load="watchImage" @error="ad = null">
                    <b>{{ ad.name }}</b>
                </button>
                <span>广告</span>
            </aside>
        </template>
        <dialog v-if="ad" ref="preview" aria-label="广告大图">
            <button @click="preview.close()">关闭</button>
            <img :src="ad.imgUrl" alt="" referrerpolicy="no-referrer">
        </dialog>
    </main>
</template>

<style>
body { margin: 0; color: #22221f; background: #f8f5ed; font: 16px system-ui, sans-serif; }
header, main { width: min(1150px, 92%); margin: auto; }
header, aside { display: flex; align-items: center; gap: 18px; }
header { padding: 20px 0; border-block: 6px solid #22221f; border-bottom: 4px double; }
strong, h2 { font-family: "Songti SC", SimSun, serif; font-weight: 900; }
strong { font-size: clamp(27px,5.4vw,68px); letter-spacing: .06em; }
label, aside span { margin-left: auto; font-size: 14px; }
select { padding: 7px; color: inherit; border: 1px solid #a3bbca; border-radius: 0; background: transparent; }
article { padding: 26px 0; border-bottom: 1px solid #a4a297; }
.lead { display: grid; grid-template-columns: 1.3fr 1fr; align-items: center; gap: 4%; padding: 34px 0; }
svg { width: 100%; }
small { color:#9c3020; font-weight:bold; border-top:3px solid; padding-top:4px; }
h2 { margin: 8px 0; }
.lead h2 { font-size: clamp(26px,3.5vw,48px); line-height:1.32; }
button { text-align: left; border: 0; padding: 0; color: inherit; background: none; font: inherit; cursor: pointer; }
h2 button:is(:hover,:focus-visible) { color:#9c3020; text-decoration:underline; text-underline-offset:6px }
:focus-visible { outline:2px solid #9c3020; outline-offset:3px }
p, header span { color: #59584e; line-height: 1.8; margin: 6px 0; }
aside { padding:12px 0; border-bottom:4px double; }
aside b { overflow-wrap: anywhere; }
.creative { display: flex; align-items: center; gap: 16px; flex: 1; min-width: 0; }
.creative img { width: 28%; max-height: 135px; object-fit: contain; }
dialog { border: none; padding: 18px; }
dialog::backdrop { background: #102f50ac; }
dialog img { display: block; max-width: 78vw; max-height: 75vh; margin-top: 12px; }
aside span { white-space: nowrap; border: 1px solid #7494a6; padding: 2px 6px; }
@media(max-width: 680px) {
    .lead { display: block; padding: 20px 0; }
    svg { margin-bottom: 16px; }
    header span { display: none; }
    header, aside { gap: 8px; }
    label { font-size: 12px; }
}
h2 button { text-wrap:balance }
h2 button:after { content:' ＋'; font:500 18px sans-serif; color:#9c3020 }
h2 button[aria-expanded=true]:after { content:' －' }
article p + p { border-left:2px solid #9c3020; padding-left:16px; color:#232420 }
@media(min-width:850px) {
    main { display:grid; grid-template-columns:repeat(3,minmax(0,1fr)); gap:0 26px }
    main > :is(.lead,aside,p) { grid-column:1 / -1 }
    header span { font-family:SimSun,serif; border-left:1px solid #a4a297; padding-left:20px }
    article:not(.lead) { border-bottom:0; padding-top:32px }
}
@media(prefers-reduced-motion:no-preference) {
    .light { animation:swell 2s ease-in-out 2 alternate }
    @keyframes swell { to { transform:translateX(10px); opacity:.64 } }
    article p + p { animation:read .25s ease-out }
    @keyframes read { from { opacity:0; transform:translateY(-5px) } }
}
</style>
