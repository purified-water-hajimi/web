<script setup>
import { onMounted, ref } from 'vue'
import { init } from './api'
import Members from './Members.vue'
import Review from './Review.vue'
import Ads from './Ads.vue'
import Interests from './Interests.vue'
import Slots from './Slots.vue'

const path = location.pathname
const admin = path.startsWith('/admin/')
const media = path === '/publisher/slots'
const links = [
    ['/admin/ads/pending', '广告审核'],
    ['/admin/members', '会员管理'],
    ['/admin/interests', '兴趣档案']
]
const user = ref('')
const error = ref('')
const title = links.find(([url]) => url === path)?.[1] ||
    (media ? '我的广告位' : path.endsWith('/edit') ? '修改并重新提交' : '我的广告')
document.title = title + ' · 广告投放平台'

onMounted(async () => {
    try {
        user.value = await init()
    } catch (err) {
        error.value = err.message
    }
})
</script>

<template>
    <header :class="{ admin }">
        <a class="brand" :href="admin ? links[0][0] : media ? path : '/advertiser/ads'">
            <svg width="30" height="30" viewBox="0 0 30 30" fill="none" aria-hidden="true">
                <rect width="30" height="30" rx="4" fill="#375cff"/>
                <path d="M6 13h5l11-5v14l-11-5H6zM11 17l2 6" stroke="white" stroke-width="2" stroke-linejoin="round"/>
            </svg>
            广告投放平台
        </a>
        <nav v-if="admin" aria-label="管理员菜单">
            <a v-for="[url, label] in links" :key="url" :href="url"
               :aria-current="path === url ? 'page' : null">{{ label }}</a>
        </nav>
        <span class="account"><i>{{ admin ? '管理员' : media ? '媒体' : '投放商' }}</i>{{ user }}</span>
    </header>
    <main v-if="error"><p class="error" role="alert">{{ error }}</p></main>
    <main v-else-if="!user" role="status">正在加载…</main>
    <Members v-else-if="path === '/admin/members'" />
    <Interests v-else-if="path === '/admin/interests'" />
    <Review v-else-if="path === '/admin/ads/pending'" />
    <Slots v-else-if="media" />
    <Ads v-else />
</template>

<style src="./admin.css"></style>
