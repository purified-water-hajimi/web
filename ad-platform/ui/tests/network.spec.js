import { test, expect } from '@playwright/test'
import { randomUUID } from 'node:crypto'

const image = 'https://example.org/net-test.svg'

async function login(browser, username, password) {
    const page = await browser.newPage({ httpCredentials: { username, password } })
    await page.route(image, route => route.fulfill({
        contentType: 'image/svg+xml',
        body: '<svg xmlns="http://www.w3.org/2000/svg" width="10" height="10"/>'
    }))
    return page
}

for (const mode of ['请求中断', '响应丢失', '延迟返回']) {
    test('弱网审核 ' + mode, async ({ browser }) => {
        test.setTimeout(60000)
        const shop = await login(browser, 'merchant', process.env.AD_INIT_FIRST)
        const panel = await login(browser, 'admin', process.env.AD_INIT_ADMIN)
        const title = '弱网-' + randomUUID().slice(0, 8)
        try {
            await shop.goto('/advertiser/ads')
            await shop.getByLabel('广告名称').fill(title)
            await shop.getByLabel('投放类目').selectOption('收纳箱')
            await shop.getByLabel('素材地址').fill(image)
            await shop.getByLabel('预算（元）').fill('10.00')
            await shop.getByText('提交审核').click()
            await expect(shop.getByText(/广告已提交/)).toBeVisible()
            await panel.goto('/admin/ads/pending')
            const row = page => page.getByRole('row').filter({ hasText: title })
            const btn = row(panel).getByRole('button', { name: '批准' })
            let code = null
            let unlock
            const gate = new Promise(resolve => { unlock = resolve })
            await panel.route('**/api/admin/ads/*/approve', async route => {
                if (mode === '请求中断') return route.abort('internetdisconnected')
                const response = await route.fetch({ maxRetries: 0 })
                code = response.status()
                if (mode === '响应丢失') return route.abort('connectionreset')
                await gate
                return route.fulfill({ response })
            }, { times: 1 })
            await btn.click()
            if (mode === '延迟返回') {
                try {
                    await expect.poll(() => code).toBe(200)
                    await expect(btn).toBeDisabled()
                    await expect(row(panel).getByText('拒绝', { exact: true })).toBeDisabled()
                } finally {
                    unlock()
                }
                await expect(panel.getByText('广告已批准')).toBeVisible()
            } else {
                await expect(panel.getByRole('alert')).toBeVisible()
                expect(code).toBe(mode === '响应丢失' ? 200 : null)
                await expect(btn).toBeEnabled()
            }
            await shop.reload()
            await expect(row(shop)).toContainText(mode === '请求中断' ? '待审核' : '审核通过')
            if (mode === '响应丢失') {
                const retry = panel.waitForResponse(res => res.url().endsWith('/approve'))
                await btn.click()
                expect((await retry).status()).toBe(409)
                await expect(row(panel)).toHaveCount(0)
            }
            await panel.reload()
            await expect(panel.getByRole('heading', { name: '待审核广告' })).toBeVisible()
            await expect(panel.getByText('正在查询广告…')).toHaveCount(0)
            await expect(panel.getByRole('alert')).toHaveCount(0)
            await expect(row(panel)).toHaveCount(mode === '请求中断' ? 1 : 0)
        } finally {
            await Promise.all([shop.close(), panel.close()])
        }
    })
}
