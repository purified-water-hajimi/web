<script setup>
import { onMounted, ref } from 'vue'
import { get, post } from './api'

const base = '/admin/members'
const types = { '': '全部', ADVERTISER: '电商', PUBLISHER: '媒体' }
const type = new URLSearchParams(location.search).get('type') || ''
const rows = ref(null)
const error = ref('')
const msg = ref('')
const saved = ref(null)
const busy = ref(false)

onMounted(async () => {
    try {
        rows.value = await get(base + '?type=' + encodeURIComponent(type))
    } catch (err) {
        error.value = err.message
    }
})

async function change(row) {
    if (busy.value) return
    busy.value = true
    msg.value = error.value = ''
    const action = row.enabled ? 'disable' : 'enable'
    try {
        const result = await post(base + '/' + row.id + '/' + action)
        row.enabled = result.enabled
        saved.value = row.id
        const state = result.enabled ? '启用' : '停用'
        msg.value = '会员 #' + row.id + ' 已' + state + (result.changed ? '' : '，无需重复操作')
    } catch (err) {
        error.value = err.message
    } finally {
        busy.value = false
    }
}
</script>

<template>
    <main>
        <div class="heading">
            <h1>会员管理</h1>
            <nav class="tabs" aria-label="会员类型">
                <a v-for="(label, code) in types" :key="code" :href="code ? base + '?type=' + code : base"
                   :aria-current="type === code ? 'page' : null">{{ label }}</a>
            </nav>
        </div>
        <p v-if="error" class="error" role="alert">{{ error }}</p>
        <p v-if="msg" class="success" role="status">{{ msg }}</p>
        <section v-if="rows" class="listing" aria-label="会员列表">
            <p v-if="!rows.length" class="empty">暂无{{ type ? types[type] : '' }}会员。</p>
            <table v-else>
                <thead><tr>
                    <th>会员名称（{{ rows.length }}）</th><th>类型</th><th>登录状态</th><th>操作</th>
                </tr></thead>
                <tbody>
                    <tr v-for="row in rows" :key="row.id" :class="{ saved: row.id === saved }">
                        <th scope="row">{{ row.name }}<small>会员 #{{ row.id }}</small></th>
                        <td>{{ types[row.type] }}</td>
                        <td><span class="status" :class="row.enabled ? 'on' : 'off'">
                            {{ row.enabled ? '已启用' : '已停用' }}
                        </span></td>
                        <td class="controls">
                            <details v-if="row.enabled">
                                <summary :aria-label="'停用 ' + row.name">停用</summary>
                                <p>停用后，{{ row.name }} 的所有员工将无法登录。</p>
                                <button class="danger" :disabled="busy" @click="change(row)">确认停用</button>
                            </details>
                            <button v-else class="primary" :aria-label="'启用 ' + row.name"
                                    :disabled="busy" @click="change(row)">启用</button>
                        </td>
                    </tr>
                </tbody>
            </table>
        </section>
        <p v-else-if="!error" role="status">正在查询会员…</p>
        <p class="note">停用会员会限制该组织所有账号的访问。重新启用后，单独停用的员工账号仍保持停用。</p>
    </main>
</template>
