<script setup>
import { onMounted, ref } from 'vue'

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
const icons = { 运动鞋:'👟', 衣服:'👕', 篮球:'🏀', 燕麦:'🥣', 裤子:'👖', 方便面:'🍜', 坚果:'🥜', 收纳箱:'📦', 咖啡机:'☕' }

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
        <b>日日选物</b>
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
            <h1>日常好物</h1>
            <p>{{ items.length }} 件在售商品</p>
            <section>
                <button v-for="item in items" :key="item.id" :disabled="busy" @click="open(item)">
                    <span aria-hidden="true">{{ icons[item.category] || '📦' }}</span>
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
                <span aria-hidden="true">{{ icons[detail.product.category] || '📦' }}</span>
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
body { margin: 0; background: #faf9f5; color: #203c35; font: 16px/1.6 "Microsoft YaHei", sans-serif; }
header, main { width: min(90%, 1080px); margin: auto; }
header { display: flex; flex-wrap: wrap; gap: 10px; justify-content: space-between; align-items: center; padding: 22px 0; border-bottom: 1px solid #d5dcd5; }
header a { color: inherit; }
strong, h1 { overflow-wrap: anywhere; }
b { font-size: 22px; letter-spacing: 3px; }
select, button { cursor: pointer; color: inherit; font: inherit; }
select { padding: 5px 10px; border-radius: 6px; margin-left: 6px; background: white; }
main { margin-block: 44px; }
h1, p { margin: 6px 0; }
p, small { color: #51675e; }
section, article { display: grid; grid-template-columns: repeat(auto-fit,minmax(min(220px,100%),1fr)); gap: 20px; margin: 30px 0; }
button { background: white; border: 1px solid #e6e7df; border-radius: 14px; padding: 14px; text-align: left; }
button:hover { border-color: #32685c; }
button:disabled { cursor: progress; }
span { background: #e3ede9; display: grid; place-items: center; min-height: 190px; border-radius: 9px; font-size: 92px; margin-bottom: 15px; }
button:nth-child(even) span { background: #f6ebd8; }
strong, em { display: block; font-size: 18px; }
em { color: #9f4423; font-style: normal; margin-top: 8px; }
article span { min-height: 300px; font-size: 135px; }
article div { align-self: center; }
[role=status] { font-size: 14px; margin-top: 26px; }
.back { background: none; border: none; padding: 0; }
</style>
