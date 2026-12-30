<script setup>
import { onMounted, ref } from 'vue'
import { get, post } from './api'

const rows = ref(null)
const msg = ref('')
const error = ref('')
const busy = ref(false)

onMounted(async () => {
    try {
        rows.value = await get('/admin/ads/pending')
    } catch (err) {
        error.value = err.message
    }
})

async function review(row, action) {
    if (busy.value) return
    busy.value = true
    error.value = msg.value = ''
    try {
        const data = await post('/admin/ads/' + row.id + '/' + action, {
            version: row.version, reason: action === 'reject' ? row.reason : undefined
        })
        msg.value = data.message
        remove(row)
    } catch (err) {
        error.value = err.message
        if (err.status === 409) remove(row)
    } finally {
        busy.value = false
    }
}

function remove(row) {
    rows.value = rows.value.filter(item => item.id !== row.id)
}
</script>

<template>
    <main>
        <h1 class="heading">待审核广告</h1>
        <p v-if="msg" class="success" role="status">{{ msg }}</p>
        <p v-if="error" class="error" role="alert">{{ error }}</p>
        <p v-if="!rows && !error" role="status">正在查询广告…</p>
        <p v-if="rows && !rows.length" class="listing empty">暂无待审核广告。</p>
        <table v-if="rows?.length" class="listing">
            <thead><tr><th>广告编号</th><th>广告名称</th><th>操作</th></tr></thead>
            <tbody>
                <tr v-for="row in rows" :key="row.id">
                    <td>{{ row.id }}</td>
                    <td>{{ row.name }}<small>投放类目 · {{ row.category }}</small>
                        <small>预算 {{ row.budget == null ? '未设置' : '¥' + row.budget.toFixed(2) }}</small>
                        <a v-if="row.imgUrl" :href="row.imgUrl" target="_blank" rel="noreferrer">
                            <img :src="row.imgUrl" alt="查看广告素材" referrerpolicy="no-referrer" width="100" loading="lazy">
                        </a>
                        <small v-else>未提供素材</small>
                    </td>
                    <td class="review-cell">
                        <div class="review-row">
                            <button class="primary" :disabled="busy" @click="review(row, 'approve')">批准</button>
                            <form @submit.prevent="review(row, 'reject')">
                                <label>拒绝原因
                                    <input v-model="row.reason" name="reason" placeholder="请输入拒绝原因" maxlength="255" required>
                                </label>
                                <button :disabled="busy">拒绝</button>
                            </form>
                        </div>
                    </td>
                </tr>
            </tbody>
        </table>
    </main>
</template>
