import { test, expect } from '@playwright/test'

const ads = '/advertiser/ads'
const pending = '/admin/ads/pending'
const members = '/admin/members'
const image = 'https://example.org/test.svg'

async function open(browser, username, password) {
    const page = await browser.newPage({ httpCredentials: { username, password } })
    await page.route(image, route => route.fulfill({
        contentType: 'image/svg+xml',
        body: '<svg xmlns="http://www.w3.org/2000/svg" width="10" height="10"><rect width="10" height="10"/></svg>'
    }))
    return page
}

const admin = browser => open(browser, 'admin', process.env.AD_INIT_ADMIN)
const merchant = browser => open(browser, 'merchant', process.env.AD_INIT_FIRST)

test('会员停用、恢复和筛选', async ({ browser }) => {
    const page = await admin(browser)
    await page.goto(members)
    await page.getByRole('link', { name: '媒体' }).click()
    await expect(page.getByText('暂无媒体会员。')).toBeVisible()
    await page.getByRole('link', { name: '电商' }).click()
    const row = page.getByRole('row').filter({ hasText: '演示商家 A' })
    await row.locator('summary').click()
    await row.getByText('确认停用').click()
    await expect(row.getByText('已停用')).toBeVisible()
    await expect(page).toHaveURL(/type=ADVERTISER/)
    await row.getByRole('button').click()
    await expect(row.getByText('已启用')).toBeVisible()
    await page.getByRole('link', { name: '广告审核' }).click()
    await expect(page).toHaveURL(new RegExp(pending + '$'))
    await page.close()
})

test('筛选、回填、非法预算和重新提交', async ({ browser }) => {
    const page = await merchant(browser)
    await page.setViewportSize({ width: 390, height: 844 })
    await page.goto(ads)
    await page.getByLabel('审核状态').selectOption('REJECTED')
    await page.getByRole('button', { name: '筛选' }).click()
    await expect(page.getByText('咖啡机广告')).toHaveCount(0)
    await page.getByRole('link', { name: /篮球广告/ }).click()
    await expect(page).toHaveURL(/\/ads\/3\/edit$/)
    await page.reload()
    await expect(page.getByText('图片未显示完整商品')).toBeVisible()
    await expect(page.getByLabel('广告名称')).toHaveCount(0)
    await page.getByLabel('素材地址').fill(image)
    await page.getByLabel('预算（元）').fill('abc')
    await page.getByText('重新提交审核').click()
    await expect(page.getByRole('alert')).toContainText('预算格式')
    await expect(page.getByLabel('预算（元）')).toHaveValue('abc')
    await expect(page.getByLabel('素材地址')).toHaveValue(image)
    await page.getByLabel('预算（元）').fill('18.50')
    await page.getByText('重新提交审核').click()
    await expect(page.getByText(/已重新提交，正在等待审核/)).toBeVisible()
    await expect(page.getByLabel('审核状态')).toHaveValue('PENDING')
    await expect(page.locator('tr.saved')).toContainText('篮球广告')
    await expect(page.getByRole('link', { name: /篮球广告/ })).toHaveCount(0)
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
    await page.reload()
    await expect(page.getByText('篮球广告')).toBeVisible()
    await expect(page.locator('tr.saved')).toHaveCount(0)
    await expect(page.getByText(/已重新提交，正在等待审核/)).toHaveCount(0)
    await page.close()
})

test('图片检查、新建、拒绝和批准', async ({ browser }) => {
    const shop = await merchant(browser)
    const review = await admin(browser)
    await shop.goto(ads)
    await shop.route('https://example.org/bad.png', route => route.abort())
    await shop.getByLabel('广告名称').fill('新款运动鞋')
    await shop.getByLabel('素材地址').fill('https://example.org/bad.png')
    await shop.getByLabel('预算（元）').fill('45.00')
    await shop.getByText('提交审核').click()
    await expect(shop.getByText(/打不开这张图片/)).toBeVisible()
    await shop.getByLabel('素材地址').fill(image)
    await shop.getByText('提交审核').click()
    await expect(shop.getByText(/广告已提交/)).toBeVisible()
    await review.goto(pending)
    const row = review.getByRole('row').filter({ hasText: '新款运动鞋' })
    await row.getByLabel('拒绝原因').fill('请展示鞋底')
    await row.getByText('拒绝', { exact: true }).click()
    await expect(review.getByText('广告已拒绝')).toBeVisible()
    await expect(row).toHaveCount(0)
    await shop.reload()
    await expect(shop.getByText('请展示鞋底')).toBeVisible()
    const other = review.getByRole('row').filter({ hasText: '运动鞋广告' })
    await other.getByText('批准').click()
    await expect(review.getByText('广告已批准')).toBeVisible()
    await expect(other).toHaveCount(0)
    await shop.close()
    await review.close()
})
