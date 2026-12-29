<script setup>
import { onMounted, ref } from 'vue'
import { get, post } from './api'

const path = '/admin/interests'
const visitor = ref('demo-a')
const profile = ref(null)
const choice = ref('')
const busy = ref(false)
const error = ref('')
const msg = ref('')

function clear() {
    profile.value = null
    msg.value = error.value = ''
}

async function search() {
    if (busy.value) return
    clear()
    busy.value = true
    try {
        profile.value = await get(path + '?visitor=' + encodeURIComponent(visitor.value))
        choice.value = profile.value.category || ''
    } catch (err) {
        error.value = err.message
    } finally {
        busy.value = false
    }
}

async function save() {
    if (busy.value || !profile.value) return
    busy.value = true
    msg.value = error.value = ''
    try {
        profile.value = await post(path, { visitor: profile.value.visitor, category: choice.value })
        msg.value = profile.value.visitor + ' 的兴趣已保存为“' + profile.value.category + '”。'
    } catch (err) {
        error.value = err.message
    } finally {
        busy.value = false
    }
}

onMounted(search)
</script>

<template>
    <main class="profiles">
        <h1 class="heading">用户兴趣档案</h1>
        <section class="panel">
            <form @submit.prevent="search">
                <div>
                    <label for="visitor">用户标识</label>
                    <div class="actions">
                        <input id="visitor" v-model="visitor" required maxlength="64" placeholder="例如 demo-b"
                               :disabled="busy" @input="clear">
                        <button :disabled="busy">查询</button>
                    </div>
                    <small>请输入访客标识，如 demo-a 或 demo-b，区分大小写。</small>
                </div>
            </form>
            <p v-if="error" role="alert" class="error">{{ error }}</p>
            <p v-if="busy" role="status">正在处理…</p>
            <form v-if="profile" @submit.prevent="save">
                <div class="current">
                    <h2>{{ profile.visitor }}</h2>
                    <p>当前兴趣　<strong>{{ profile.category || '暂无档案' }}</strong></p>
                    <p v-if="profile.tag">商品标签　{{ profile.tag }}</p>
                    <small v-else-if="profile.category">暂无细分标签，按类目匹配</small>
                </div>
                <fieldset :disabled="busy">
                    <legend>选择兴趣类目</legend>
                    <div class="choices">
                        <label v-for="item in profile.choices" :key="item">
                            <input v-model="choice" type="radio" name="category" :value="item"
                                   @change="msg = error = ''">{{ item }}
                        </label>
                    </div>
                </fieldset>
                <button class="primary" :disabled="busy || !choice || choice === profile.category">保存兴趣</button>
                <p v-if="msg" class="success" role="status">{{ msg }}</p>
            </form>
        </section>
    </main>
</template>

<style scoped>
.profiles { max-width: 680px; }
.panel form:first-child { margin: 0; }
.actions button { white-space: nowrap; }
small, .error { margin-top: 10px; }
.current { padding-top: 20px; border-top: 1px solid var(--line); }
.current p { color: var(--muted); }
strong { color: var(--brand); }
fieldset { border: 0; padding: 0; margin: 0; min-width: 0; }
legend { margin-bottom: 12px; font-weight: 600; }
.choices { display: grid; grid-template-columns: repeat(auto-fit, minmax(110px, 1fr)); gap: 10px; }
.choices label { cursor: pointer; border: 1px solid var(--line); border-radius: 6px; margin: 0; padding: 10px; }
.choices label:has(:checked) { background: #e2f5ef; border-color: var(--brand); color: var(--brand); }
.choices input { width: auto; margin-right: 8px; accent-color: var(--brand); }
button:disabled { cursor: default; }
</style>
