<script setup>
import { computed, onMounted, ref } from 'vue'
import { picture } from './goods'

const visitor = ref('demo-a')
const items = ref([])
const detail = ref(null)
const busy = ref(false)
const error = ref('')
const notes = new Map([
    ['轻量网面跑鞋', '透气网面，轻盈贴脚，适合日常慢跑。'],
    ['纯棉圆领短袖', '柔软纯棉，宽松剪裁，适合夏季穿着。'],
    ['室内外训练篮球', '标准七号球，细纹表面，适合日常训练。'],
    ['原味即食燕麦', '独立小包装，加入温牛奶即可享用。']
])
const filter = ref('')
const groups = computed(() => [...new Set(items.value.map(p => p.category))])
const stock = computed(() => items.value.filter(p => !filter.value || p.category === filter.value))

onMounted(async () => {
    try {
        const res = await fetch('/products')
        if (!res.ok) throw new Error()
        items.value = await res.json()
    } catch {
        error.value = '商品加载失败，请刷新重试。'
    }
})

async function open(item) {
    if (busy.value) return
    busy.value = true
    error.value = ''
    try {
        const res = await fetch('/products/' + item.id + '/views', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ visitor: visitor.value })
        })
        if (!res.ok) throw new Error()
        detail.value = await res.json()
    } catch {
        error.value = '商品详情加载失败，请稍后重试。'
    } finally {
        busy.value = false
    }
}
</script>

<template>
    <header>
        <b class="mark">日日选物</b>
        <a href="/seller">商家后台</a>
        <label>当前访客
            <select v-model="visitor" :disabled="busy" @change="detail = null">
                <option>demo-a</option><option>demo-b</option><option>demo-c</option><option>demo-d</option>
            </select>
        </label>
    </header>
    <main>
        <p v-if="error" role="alert">{{ error }}</p>
        <template v-if="!detail">
            <div class="title">
                <h1>日常好物<sup>{{ stock.length }}</sup></h1>
                <select aria-label="商品分类" v-model="filter">
                    <option value="">全部分类</option>
                    <option v-for="group in groups" :key="group">{{ group }}</option>
                </select>
            </div>
            <section aria-label="商品货架">
                <button v-for="item in stock" :key="item.id" :disabled="busy" @click="open(item)">
                    <span class="print">
                        <img v-if="picture(item.category)" :src="picture(item.category)" alt="">
                        <i v-else>{{ item.category }}</i>
                    </span>
                    <small>{{ item.category }}</small>
                    <strong>{{ item.name }}</strong>
                    <em>¥ {{ item.price }}</em>
                </button>
            </section>
            <p role="status">{{ busy ? '正在打开商品…' : '打开商品详情时，本站会向广告平台上报测试访客标识和商品浏览记录。' }}</p>
        </template>
        <template v-else>
            <button class="back" @click="detail = null">‹ 全部商品</button>
            <article>
                <span class="print">
                    <img v-if="picture(detail.product.category)" :src="picture(detail.product.category)" alt="">
                    <i v-else>{{ detail.product.category }}</i>
                </span>
                <div>
                    <small>{{ detail.product.category }}</small>
                    <h1>{{ detail.product.name }}</h1>
                    <em>¥ {{ detail.product.price }}</em>
                    <p>{{ notes.get(detail.product.name) || '商品编号 #' + detail.product.id }}</p>
                    <p role="status">{{ visitor }} · {{ detail.reported ? '浏览已上报' : '暂未确认上报，请稍后重新打开商品' }}</p>
                </div>
            </article>
        </template>
    </main>
</template>

<style>
body { margin:0; background:#faf9f5; color:#21241e; font:16px/1.55 "Microsoft YaHei",sans-serif }
header,main { width:min(92%,1380px); margin:auto }
header,.title { display:flex; align-items:center; gap:18px; flex-wrap:wrap }
header { padding:20px 0; border-bottom:2px solid; justify-content:space-between }
header a { color:inherit; margin-left:auto; text-underline-offset:5px }
header b { font-size:24px; letter-spacing:-1px }
header b:before { content:""; display:inline-block; width:22px; height:21px; border:3px solid; margin-right:9px; vertical-align:-4px; transform:skew(-12deg); background:linear-gradient(transparent 42%,#21241e 42% 57%,transparent 57%),#d6f471 }
button,select { cursor:pointer; font:inherit; color:inherit }
select { padding:6px 12px; border:1px solid; background:transparent; margin-left:5px }
main { margin-block:38px }
.title { justify-content:space-between; align-items:baseline }
main h1 { font-size:clamp(38px,6.3vw,94px); margin:0; line-height:1.14; letter-spacing:-.065em; overflow-wrap:anywhere }
sup { font:600 20px monospace; vertical-align:top; padding-left:10px; letter-spacing:0 }
main section, main article { display:grid; grid-template-columns:repeat(4,minmax(0,1fr)); gap:32px 15px; margin:32px 0 }
main button { background:none; padding:0; border:0; text-align:left }
main section button { position:relative; align-self:start }
.print { background:#e2e2d8; display:grid; place-items:center; overflow:hidden; aspect-ratio:600/560; margin-bottom:16px }
.print i { font-size:2rem; font-weight:900; transform:rotate(-12deg); border-block:3px solid; padding:.25em }
.print img { display:block; width:100%; height:100%; object-fit:contain }
main section button:after { content:'↗'; position:absolute; right:10px; top:10px; font:26px/36px Arial; width:36px; text-align:center }
main section button:is(:hover,:focus-visible):after { background:#202220; color:white }
main section button:is(:hover,:focus-visible) strong { text-decoration:underline; text-underline-offset:4px }
main small,main p { color:#636357 }
main strong,main em { display:block; overflow-wrap:anywhere; font-size:clamp(16px,1.5vw,22px) }
main em { font:600 18px/2 monospace }
main article { grid-template-columns:1fr 1fr; align-items:center; gap:5% }
main article h1 { font-size:clamp(30px,4vw,61px); margin-block:18px }
main [role=status] { padding-block:15px; border-top:1px solid #c5c5b9; font-size:14px }
:focus-visible { outline:3px solid #274be0; outline-offset:4px }
@media(prefers-reduced-motion:no-preference) {
    main section button:after { transition:transform .2s ease-out, background-color .2s, color .2s }
    main section button:is(:hover,:focus-visible):after { transform:translate(3px,-3px) }
    main article,main section button { animation:arrive .35s ease-out both }
    main section button:nth-child(2) { animation-delay:45ms }
    main section button:nth-child(3) { animation-delay:90ms }
    main section button:nth-child(4) { animation-delay:135ms }
    @keyframes arrive { from { opacity:0; transform:translateY(14px) } }
}
@media(max-width:900px) { main section { grid-template-columns:repeat(2,minmax(0,1fr)) } }
@media(max-width:600px) {
    header { gap:10px; font-size:14px }
    header b { font-size:20px }
    main article { display:block }
    main { margin-top:24px }
    main section { gap:20px 10px; margin-top:22px }
    main section button:after { font-size:18px; right:6px; top:6px; width:28px; line-height:28px }
    .title { gap:8px }
    .title select { font-size:14px }
}
</style>
