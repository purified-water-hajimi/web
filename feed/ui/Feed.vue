<script setup>
import { computed, ref, onMounted } from 'vue'
import Promo from './Promo.vue'
import './feed.css'

const visitor = ref('demo-a')
const posts = ref([])
const mode = ref('广场')
const search = ref('')
const body = ref('')
const art = ref('')
const images = { bay: '海岸', court: '球场', sun: '早餐' }
const busy = ref(false)
const error = ref('')
const active = ref(null)
const replies = ref([])
const reply = ref('')
const visible = computed(() => posts.value.filter(p =>
    (mode.value === '广场' || (mode.value === '我的动态' ? p.author === visitor.value : p.liked))
    && (p.body + p.author).includes(search.value.trim())))
const topics = computed(() => {
    const counts = new Map()
    for (const p of posts.value) {
        for (const tag of new Set(p.body.match(/#[^#\n]{1,16}#/g) || [])) {
            counts.set(tag, (counts.get(tag) || 0) + 1)
        }
    }
    return [...counts].sort((a,b) => b[1] - a[1]).slice(0, 6)
})

async function request(path, data) {
    const res = await fetch('/api/posts' + path, data
        ? { method: 'POST', body: new URLSearchParams({ visitor: visitor.value, ...data }) } : {})
    if (!res.ok) throw new Error()
    if (!data) return res.json()
}

async function run(work) {
    if (busy.value) return
    busy.value = true
    error.value = ''
    try {
        await work()
    } catch {
        error.value = '操作未完成，请刷新动态后重试。'
    } finally {
        busy.value = false
    }
}

async function load() {
    posts.value = await request('?visitor=' + visitor.value)
}

function reset(tab = '广场', term = '') {
    mode.value = tab
    search.value = term
    active.value = null
    reply.value = ''
}

function switchUser() {
    reset()
    body.value = art.value = ''
    posts.value = []
    run(load)
}

function publish() {
    run(async () => {
        await request('', { body: body.value, art: art.value })
        body.value = art.value = ''
        reset()
        await load()
    })
}

function like(p) {
    run(async () => {
        await request('/' + p.id + '/like', { liked: !p.liked })
        await load()
    })
}

function comments(p, send = false) {
    run(async () => {
        if (!send && active.value === p.id) {
            active.value = null
            return
        }
        const path = '/' + p.id + '/replies'
        if (send) {
            await request(path, { body: reply.value })
            reply.value = ''
            await load()
        }
        replies.value = await request(path)
        active.value = p.id
        reply.value = ''
    })
}

onMounted(() => run(load))
</script>

<template>
    <header><div class="bar">
        <h1><svg viewBox="0 0 40 40" aria-hidden="true"><path fill="#de4326" d="M3 18Q2 2 21 3Q40 3 37 22Q34 37 17 34L5 39L7 29Q3 25 3 18"/><path fill="white" d="M11 16h17v9H11zM14 10h11v4H14z"/></svg>拾刻</h1>
        <input type="search" v-model="search" placeholder="搜索动态、作者或话题" aria-label="搜索动态">
        <label>当前访客 <select v-model="visitor" @change="switchUser" :disabled="busy">
            <option v-for="id in ['demo-a','demo-b','demo-c','demo-d']" :key="id">{{ id }}</option>
        </select></label>
    </div></header>
    <main>
        <section>
            <form class="card write" @submit.prevent="publish">
                <div class="author"><span>{{ visitor.slice(-1).toUpperCase() }}</span>{{ visitor }}</div>
                <textarea v-model="body" maxlength="280" aria-label="动态内容" placeholder="此刻，想分享点什么？" :disabled="busy"></textarea>
                <div class="tools">
                    <select aria-label="选择配图" v-model="art" :disabled="busy">
                        <option value="">＋ 配图</option>
                        <option v-for="(label,key) in images" :key="key" :value="key">{{ label }}</option>
                    </select>
                    <img v-if="art" :src="'/' + art + '.svg'" :alt="images[art]">
                    <small>{{ body.length }}/280</small>
                    <button class="send" :disabled="busy || !body.trim()">发布</button>
                </div>
            </form>
            <nav>
                <button v-for="tab in ['广场','我的动态','我赞过的']" :key="tab" :aria-pressed="mode === tab" @click="reset(tab)">{{ tab }}</button>
                <button class="refresh" @click="run(load)" :disabled="busy">刷新</button>
            </nav>
            <p v-if="error" role="alert">{{ error }}</p>
            <p v-else-if="!visible.length" class="card">{{ busy ? '正在加载…' : '这里还没有动态。' }}</p>
            <template v-for="(p,i) in visible" :key="p.id">
                <article class="card">
                    <div class="by">
                        <span class="avatar" :class="p.art">{{ p.author[0] }}</span>
                        <div><b>{{ p.author }}</b><small>{{ p.stamp }}</small></div>
                    </div>
                    <p>{{ p.body }}</p>
                    <img class="art" v-if="p.art" :src="'/' + p.art + '.svg'" :alt="images[p.art]">
                    <footer>
                        <button :disabled="busy" @click="comments(p)">
                            <svg viewBox="0 0 24 24"><path d="M4 17a9 9 0 1 1 5 3l-6 1z"/></svg>评论 {{ p.replies }}
                        </button>
                        <button :disabled="busy" :aria-pressed="p.liked" @click="like(p)">
                            <svg viewBox="0 0 24 24"><path d="M12 21 3 12C-1 5 7 0 12 6c5-6 13-1 9 6Z"/></svg>{{ p.liked ? '已赞' : '点赞' }} {{ p.likes }}
                        </button>
                    </footer>
                    <div v-if="active === p.id" class="comments">
                        <form @submit.prevent="comments(p,true)">
                            <input v-model="reply" placeholder="说说你的想法" aria-label="评论内容" maxlength="160" :disabled="busy">
                            <button class="send" :disabled="busy || !reply.trim()">发送</button>
                        </form>
                        <p v-for="(r,index) in replies" :key="index"><b>{{ r.author }}</b> {{ r.body }}</p>
                    </div>
                </article>
                <Promo v-if="i === 0 && mode === '广场' && !search" :key="visitor" :visitor="visitor"/>
            </template>
        </section>
        <aside class="side">
            <div class="card">
                <h2>大家在聊</h2>
                <button v-for="([tag,n],i) in topics" :key="tag" @click="reset('广场',tag)">
                    <i>{{ i+1 }}</i>{{ tag }}<small>{{ n }} 条</small>
                </button>
            </div>
            <p>拾刻 · 图文社区</p>
        </aside>
    </main>
</template>
