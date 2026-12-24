<script setup>
import { onMounted, ref } from 'vue'
import { get } from './api'
import AdForm from './AdForm.vue'

const base = '/advertiser/ads'
const id = location.pathname.match(/\/ads\/(\d+)\/edit$/)?.[1]
const state = new URLSearchParams(location.search).get('status') || ''
const labels = { PENDING: '待审核', APPROVED: '审核通过', REJECTED: '审核拒绝' }
const rows = ref(null)
const edit = ref(null)
const error = ref('')
const msg = sessionStorage.getItem('adNotice')
const savedId = sessionStorage.getItem('savedId')
sessionStorage.removeItem('adNotice')
sessionStorage.removeItem('savedId')

onMounted(async () => {
    try {
        if (id) edit.value = await get(base + '/' + id + '/edit')
        else rows.value = await get(base + '?status=' + encodeURIComponent(state))
    } catch (err) {
        error.value = err.message
    }
})

function saved(data) {
    if (id) sessionStorage.setItem('savedId', String(data.savedId))
    sessionStorage.setItem('adNotice', id
        ? '广告 #' + data.savedId + ' 已重新提交，正在等待审核。'
        : data.message)
    location.assign(id ? base + '?status=PENDING' : base)
}
</script>

<template>
    <main :class="{ editing: id }">
        <a v-if="id" class="back" :href="base + '?status=REJECTED'">‹ 返回被拒广告</a>
        <div class="heading">
            <h1>{{ id ? '修改并重新提交' : '我的广告' }}</h1>
            <form v-if="!id" class="filter" :action="base" method="get">
                <label for="status">审核状态</label>
                <select id="status" name="status" :value="state">
                    <option value="">全部</option>
                    <option v-for="(label, code) in labels" :key="code" :value="code">{{ label }}</option>
                </select>
                <button>筛选</button>
            </form>
        </div>
        <p v-if="msg" class="success" role="status">{{ msg }}</p>
        <p v-if="error" class="error" role="alert">{{ error }} <a :href="base">查看全部广告</a></p>
        <p v-else-if="!rows && !edit" role="status">正在查询广告…</p>
        <div v-else class="layout">
            <section v-if="rows" class="listing" aria-label="广告列表">
                <table>
                    <thead><tr><th>广告名称</th><th>审核状态</th><th>拒绝原因</th><th>操作</th></tr></thead>
                    <tbody>
                        <tr v-for="row in rows" :key="row.id" :class="{ saved: String(row.id) === savedId }">
                            <th scope="row">{{ row.name }}<small>#{{ row.id }} · {{ row.category }}</small>
                                <small>曝光 {{ row.views }} · 点击 {{ row.clicks }}</small>
                                <small>花费 ¥{{ row.spent.toFixed(2) }} · 剩余 {{ row.remaining == null ? '—' : '¥' + row.remaining.toFixed(2) }}</small>
                            </th>
                            <td><span class="status" :class="row.status">{{ labels[row.status] }}</span></td>
                            <td class="reason">{{ row.reason || '—' }}</td>
                            <td class="action">
                                <a v-if="row.status === 'REJECTED'" :href="base + '/' + row.id + '/edit'"
                                   :aria-label="'修改并重新提交：' + row.name">修改并重新提交</a>
                                <span v-else>—</span>
                            </td>
                        </tr>
                        <tr v-if="!rows.length"><td colspan="4" class="empty">
                            暂无符合条件的广告。<a :href="base">查看全部广告</a>
                        </td></tr>
                    </tbody>
                </table>
            </section>
            <AdForm :id="id" :edit="edit" @saved="saved" />
        </div>
    </main>
</template>
