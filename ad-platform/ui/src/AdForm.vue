<script setup>
import { onMounted, ref } from 'vue'
import { get, post } from './api'
import { parseImageUrl, canLoadImage } from './image'

const props = defineProps({ id: String, edit: Object })
const emit = defineEmits(['saved'])
const name = ref('')
const choices = ref([])
const category = ref('通用')
const url = ref(props.edit?.imgUrl || '')
const budget = ref(props.edit?.budget == null ? '' : props.edit.budget.toFixed(2))
const busy = ref(false)
const error = ref('')
const feedback = ref('')
const urlErr = '请填写完整的 HTTP 或 HTTPS 素材地址。'

onMounted(async () => {
    if (props.id) return
    try {
        choices.value = await get('/advertiser/ads/categories')
    } catch (err) {
        error.value = '投放类目加载失败，请刷新页面。' + err.message
    }
})

async function submit() {
    if (busy.value) return
    error.value = ''
    const img = parseImageUrl(url.value.trim())
    if (!img) {
        feedback.value = urlErr
        return
    }
    busy.value = true
    try {
        feedback.value = '正在检查素材图片…'
        if (!await canLoadImage(img)) {
            feedback.value = '打不开这张图片，请填写可以直接打开图片的地址。'
            return
        }
        feedback.value = ''
        const path = '/advertiser/ads' + (props.id ? '/' + props.id + '/resubmit' : '')
        const body = { creativeUrl: url.value.trim(), budgetAmount: budget.value }
        if (!props.id) {
            body.name = name.value
            body.category = category.value
        }
        emit('saved', await post(path, body))
    } catch (err) {
        error.value = err.message
    } finally {
        busy.value = false
    }
}
</script>

<template>
    <section class="panel">
        <div v-if="edit" class="review">
            <h2>{{ edit.name }}</h2>
            <p>拒绝原因<span>{{ edit.reason || '未填写' }}</span></p>
        </div>
        <h2 v-else>提交广告</h2>
        <form id="ad-submission-form" @submit.prevent="submit">
            <p v-if="error" class="error" role="alert">{{ error }}</p>
            <div v-if="!edit">
                <label for="ad-name">广告名称</label>
                <input id="ad-name" v-model="name" name="name" maxlength="120" placeholder="填写商品或活动名称" required :disabled="busy">
                <label for="category">投放类目</label>
                <select id="category" v-model="category" required :disabled="busy">
                    <option v-for="item in choices" :key="item" :value="item">{{ item }}</option>
                </select>
            </div>
            <div>
                <label for="ad-creative-url">素材地址</label>
                <input id="ad-creative-url" v-model="url" name="creativeUrl" type="url" maxlength="500"
                       aria-describedby="ad-creative-url-feedback" placeholder="https://example.com/ad.jpg"
                       required :disabled="busy" @input="feedback = ''" @invalid="feedback = urlErr">
                <p id="ad-creative-url-feedback" role="status">{{ feedback }}</p>
            </div>
            <div>
                <label for="ad-budget">预算（元）</label>
                <input id="ad-budget" v-model="budget" name="budgetAmount" inputmode="decimal"
                       type="text" placeholder="0.00" required :disabled="busy">
            </div>
            <div class="actions">
                <button class="primary" type="submit" :disabled="busy || (!id && !choices.length)">{{ edit ? '重新提交审核' : '提交审核' }}</button>
                <a v-if="edit" href="/advertiser/ads?status=REJECTED">取消</a>
            </div>
        </form>
    </section>
</template>
