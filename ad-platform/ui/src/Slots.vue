<script setup>
import { onMounted, ref } from 'vue'
import { get, post } from './api'

const path = '/publisher/slots'
const rows = ref(null)
const name = ref('')
const code = ref('')
const busy = ref(false)
const error = ref('')
const msg = ref('')
const visitor = ref('demo-a')
const result = ref(null)
const broken = ref(false)

async function deliver(row) {
    if (busy.value) return
    busy.value = true
    result.value = null
    broken.value = false
    msg.value = error.value = ''
    try {
        const data = await post(path + '/' + row.code + '/deliver', { visitor: visitor.value })
        result.value = { ...data, code: row.code, visitor: visitor.value }
    } catch (err) {
        error.value = err.message
    } finally {
        busy.value = false
    }
}

async function load() {
    try {
        rows.value = await get(path)
    } catch (err) {
        error.value = err.message + ' 请刷新列表。'
    }
}

async function save(row) {
    if (busy.value) return
    result.value = null
    busy.value = true
    msg.value = error.value = ''
    try {
        const result = row
            ? await post(path + '/' + row.code + (row.enabled ? '/disable' : '/enable'))
            : await post(path, { name: name.value, code: code.value })
        if (!row) name.value = code.value = ''
        msg.value = result.message
        await load()
    } catch (err) {
        error.value = err.message
    } finally {
        busy.value = false
    }
}

onMounted(load)
</script>

<template>
    <main>
        <div class="heading"><h1>我的广告位</h1></div>
        <form class="panel slot-form" @submit.prevent="save()">
            <label>广告位名称<input v-model.trim="name" placeholder="首页推荐" maxlength="60" required :disabled="busy"></label>
            <label>广告位编号<input v-model.trim="code" placeholder="feed-card-01" maxlength="48"
                pattern="[a-z0-9][a-z0-9_\-]*" required :disabled="busy"></label>
            <button class="primary" :disabled="busy">新增广告位</button>
        </form>
        <p class="note">编号用于请求广告，同一媒体内不可重复。请用小写字母或数字开头，可包含短横线和下划线。</p>
        <p v-if="error" class="error" role="alert">{{ error }}</p>
        <p v-if="msg" class="success" role="status">{{ msg }}</p>
        <section v-if="rows" class="listing" aria-label="广告位列表">
            <div v-if="rows.length" class="trial">
                <label>试投访客<input v-model.trim="visitor" maxlength="64" :disabled="busy" @input="result = null"></label>
                <p class="note">试投会记录分发，不计曝光和费用。</p>
                <article v-if="result" role="status">
                    <strong>{{ result.code }} · {{ result.visitor }}</strong>
                    <template v-if="result.filled">
                        <p>{{ result.name }}</p>
                        <img v-if="!broken" :src="result.imgUrl" :alt="result.name" referrerpolicy="no-referrer" @error="broken = true">
                        <p v-else>素材加载失败</p>
                        <small>投放编号 {{ result.deliveryId }}</small>
                    </template>
                    <p v-else>暂无可投放广告</p>
                </article>
            </div>
            <p v-if="!rows.length" class="empty">还没有广告位，请先添加一个展示位置。</p>
            <table v-else>
                <thead><tr><th>名称</th><th>编号</th><th>状态</th><th>操作</th></tr></thead>
                <tbody><tr v-for="row in rows" :key="row.code">
                    <th scope="row">{{ row.name }}
                        <small>曝光 {{ row.views }} · 点击 {{ row.clicks }} · 收入 ¥{{ row.income.toFixed(2) }}</small>
                    </th>
                    <td>{{ row.code }}</td>
                    <td><span class="status" :class="row.enabled ? 'on' : 'off'">{{ row.enabled ? '已启用' : '已停用' }}</span></td>
                    <td>
                        <button :disabled="busy || !row.enabled || !visitor" @click="deliver(row)">试投</button>
                        <button :disabled="busy" @click="save(row)">{{ row.enabled ? '停用' : '启用' }}</button>
                    </td>
                </tr></tbody>
            </table>
        </section>
    </main>
</template>

<style scoped>
.slot-form { display: flex; flex-wrap: wrap; align-items: end; gap: 16px; }
.slot-form label { flex: 1 1 220px; margin: 0; }
.slot-form input { display: block; width: 100%; margin-top: 8px; }
.listing { overflow-x: auto; }
.trial { padding: 18px; }
.trial input { margin-left: 12px; width: 160px; }
.trial article { padding: 16px; background: #f1f6f7; border-radius: 10px; overflow-wrap: anywhere; }
.trial img { display: block; max-width: 100%; max-height: 200px; margin-bottom: 12px; }
td, th { overflow-wrap: anywhere; }
</style>
