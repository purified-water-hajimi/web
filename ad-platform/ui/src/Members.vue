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
const dialog = ref(null)
const target = ref(null)
const draft = ref({})
const issue = ref('')

function start(row) {
    target.value = row
    issue.value = error.value = msg.value = ''
    draft.value = { name: '', type: type || 'ADVERTISER', login: '', password: '' }
    dialog.value.showModal()
}

async function save() {
    if (busy.value) return
    busy.value = true
    issue.value = ''
    const { login, password } = draft.value
    try {
        const row = target.value
        if (row) {
            await post(base + '/' + row.id + '/accounts', { login, password })
            saved.value = row.id
            msg.value = '已为' + row.name + '分配账号 ' + login
        } else {
            const result = await post(base, draft.value)
            if (!type || type === result.type) rows.value.push(result)
            saved.value = result.id
            msg.value = '已创建' + types[result.type] + '会员 ' + result.name + '，首个账号 ' + login
            if (type && type !== result.type) msg.value += '。请切换会员类型查看。'
        }
        dialog.value.close()
    } catch (err) {
        issue.value = err.message
    } finally {
        busy.value = false
    }
}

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
            <button class="primary" :disabled="busy || !rows" @click="start(null)">新增会员</button>
        </div>
        <dialog ref="dialog" aria-labelledby="member-title" @cancel="busy && $event.preventDefault()"
                @close="draft = {}; target = null">
            <form @submit.prevent="save">
                <h2 id="member-title">{{ target ? '分配账号' : '新增会员' }}</h2>
                <p v-if="target">{{ target.name }} · {{ types[target.type] }} · #{{ target.id }}</p>
                <template v-else>
                    <label>会员名称<input v-model.trim="draft.name" required maxlength="120"></label>
                    <label>会员类型<select v-model="draft.type">
                        <option value="ADVERTISER">电商</option>
                        <option value="PUBLISHER">媒体</option>
                    </select></label>
                </template>
                <p class="note">{{ target ? '员工' : '首个' }}账号将获得{{
                    (target?.type || draft.type) === 'PUBLISHER' ? '广告位提供者' : '广告投放商'
                }}权限。</p>
                <label>登录账号<input v-model.trim="draft.login" required minlength="3" maxlength="64"
                    autocomplete="off" placeholder="3–64 位字母、数字或 . _ -"></label>
                <label>初始密码<input v-model="draft.password" type="password" required minlength="8"
                    autocomplete="new-password" placeholder="至少 8 个字符，最多 72 字节"></label>
                <p v-if="issue" role="alert" class="error">{{ issue }}</p>
                <div class="actions">
                    <button type="button" :disabled="busy" @click="dialog.close()">取消</button>
                    <button class="primary" :disabled="busy">{{ busy ? '正在创建…' : '确认创建' }}</button>
                </div>
            </form>
        </dialog>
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
                            <button v-if="row.enabled" :disabled="busy" @click="start(row)">分配账号</button>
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

<style scoped>
.heading .primary { flex:none }
dialog { width:min(420px,92vw); border:0; border-radius:14px; color:inherit; padding:24px }
dialog::backdrop { background:#102c3e88 }
dialog form, dialog label { display:grid; gap:8px }
dialog form { gap:16px }
dialog h2, dialog p { margin:0; overflow-wrap:anywhere }
dialog input, dialog select { width:100%; min-width:0 }
.actions { display:flex; justify-content:flex-end; gap:10px }
</style>
