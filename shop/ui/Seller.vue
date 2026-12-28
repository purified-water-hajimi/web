<script setup>
import { ref, onMounted } from 'vue'

document.title = '商家后台 · 日日选物'
const session = ref(null)
const login = ref('seller')
const password = ref('')
const items = ref([])
const categories = ref([])
const busy = ref(false)
const error = ref('')
const notice = ref('')
const draft = ref({})

async function refresh() {
    const res = await fetch('/seller/session')
    if (!res.ok) throw new Error('登录状态加载失败，请刷新。')
    session.value = await res.json()
}

async function load() {
    const res = await fetch('/seller/products')
    if (!res.ok) throw new Error('商品加载失败，请刷新。')
    const data = await res.json()
    items.value = data.items
    categories.value = data.categories
}

function edit(item) {
    draft.value = item ? { ...item } : { name: '', category: categories.value[0], price: '' }
}

async function run(fn) {
    if (busy.value) return
    busy.value = true
    error.value = notice.value = ''
    try {
        await fn()
    } catch (err) {
        error.value = err.message
    } finally {
        busy.value = false
    }
}

async function post(path, data) {
    const auth = data instanceof URLSearchParams
    const headers = { [session.value.header]: session.value.token }
    if (!auth) headers['Content-Type'] = 'application/json'
    const res = await fetch('/seller/' + path, {
        method: 'POST', headers, body: auth ? data : JSON.stringify(data)
    })
    if (res.status === 401 || res.status === 403) {
        await refresh()
        throw new Error(path === 'login' ? '账号或密码错误，请重新输入。' : '登录状态已变化，请重试。')
    }
    if (res.status === 404) throw new Error('找不到该商品，请刷新。')
    if (!res.ok) throw new Error('保存失败，请检查名称、类目和价格。')
}

async function init() {
    await refresh()
    if (session.value.login) await load()
    else items.value = []
    edit()
}

async function signIn() {
    const data = new URLSearchParams({ username: login.value, password: password.value })
    password.value = ''
    await post('login', data)
    await init()
}

async function save() {
    const { id, name, category, price } = draft.value
    await post('products' + (id ? '/' + id : ''), { name, category, price })
    await load()
    edit()
    notice.value = id ? '商品已更新。' : '新增商品已上架。'
}

async function toggle(item) {
    await post('products/' + item.id + (item.listed ? '/hide' : '/show'))
    await load()
    notice.value = item.listed ? '商品已下架。' : '商品已上架。'
}

async function logout() {
    await post('logout')
    await init()
}

onMounted(() => run(init))
</script>

<template>
    <div class="seller">
        <header><b>日日选物</b><a href="/">返回商城</a>
            <button v-if="session?.login" :disabled="busy" @click="run(logout)">退出登录</button>
        </header>
        <p v-if="error" role="alert">{{ error }}</p>
        <p v-if="notice" role="status">{{ notice }}</p>
        <form v-if="session && !session.login" class="login" @submit.prevent="run(signIn)">
            <h1>商家登录</h1>
            <label>电商账号<input v-model.trim="login" autocomplete="username" required></label>
            <label>密码<input v-model="password" type="password" autocomplete="current-password" required></label>
            <button class="primary" :disabled="busy">登录</button>
        </form>
        <template v-if="session?.login">
            <h1>商品管理</h1>
            <p>{{ session.login }} · 共 {{ items.length }} 件商品，{{ items.filter(p => p.listed).length }} 件在售</p>
            <div class="grid">
                <form @submit.prevent="run(save)">
                    <h2>{{ draft.id ? '编辑商品 #' + draft.id : '新增商品' }}</h2>
                    <fieldset :disabled="busy">
                        <label>商品名称<input v-model.trim="draft.name" required maxlength="80"></label>
                        <label>商品类目<select v-model="draft.category" required>
                            <option v-for="c in categories" :key="c">{{ c }}</option>
                        </select></label>
                        <label>售价（元）<input v-model="draft.price" type="number" min="0.01" max="99999999.99" step="0.01" required></label>
                        <button class="primary">{{ draft.id ? '保存修改' : '新增并上架' }}</button>
                        <button v-if="draft.id" type="button" @click="edit()">取消</button>
                    </fieldset>
                </form>
                <ul>
                    <li v-for="p in items" :key="p.id">
                        <div><strong>{{ p.name }}</strong><small>{{ p.category }} · ¥{{ p.price.toFixed(2) }}</small></div>
                        <span :class="{ off: !p.listed }">{{ p.listed ? '在售' : '已下架' }}</span>
                        <button :disabled="busy" @click="edit(p)">编辑</button>
                        <button :disabled="busy" @click="run(() => toggle(p))">{{ p.listed ? '下架' : '上架' }}</button>
                    </li>
                </ul>
            </div>
        </template>
    </div>
</template>

<style scoped>
.seller { max-width:1080px; margin:auto; width:92%; padding-bottom:36px }
header { width:100%; gap:16px; flex-wrap:wrap; margin-bottom:30px }
a { margin-left:auto; color:#28594b }
.grid { display:grid; grid-template-columns:310px 1fr; gap:24px; align-items:start; margin-top:24px }
form,ul { background:white; border:1px solid #dde5de; border-radius:16px; padding:24px; margin:0; min-width:0 }
.login { max-width:360px; margin:9vh auto }
fieldset { border:none; margin:0; padding:0; min-width:0 }
h2 { margin-top:0 }
label,small { display:block }
label { margin:16px 0 }
input,select { box-sizing:border-box; padding:10px; font:inherit; width:100%; margin:5px 0 0; border:1px solid #bdcdc3; border-radius:6px }
button { border:1px solid #bacbc0; border-radius:8px; padding:8px 12px; background:white; text-align:center }
.primary { background:#205845; color:white; margin-right:8px }
li { display:flex; align-items:center; flex-wrap:wrap; gap:10px; padding:15px 0 }
li + li { border-top:1px solid #e2e9e5 }
li div { flex:1; min-width:120px; overflow-wrap:anywhere }
li strong { font-size:17px; margin:0 }
li span { color:#187049; font-size:14px; min-height:0; padding:3px 8px; margin:0 }
li .off,[role=alert] { color:#99382e }
@media(max-width:800px) { .grid { grid-template-columns:1fr } form,ul { padding:16px } }
</style>
