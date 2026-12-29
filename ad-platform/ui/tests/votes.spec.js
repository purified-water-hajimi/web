import { test, expect } from '@playwright/test'
import { execFileSync } from 'node:child_process'
import { randomUUID } from 'node:crypto'
import { readFileSync } from 'node:fs'
import { join, resolve } from 'node:path'

if (process.env.REVIEW_JM) {
    test('JMeter 8 个线程审批同一版本', async ({ browser, request }, info) => {
        test.setTimeout(90000)
        const title = '并发-' + randomUUID().slice(0, 8)
        const shop = await browser.newPage({
            httpCredentials: { username: 'merchant', password: process.env.AD_INIT_FIRST }
        })
        const img = 'https://example.org/qa.svg'
        await shop.route(img, route => route.fulfill({
            contentType: 'image/svg+xml',
            body: '<svg xmlns="http://www.w3.org/2000/svg" width="20" height="20"/>'
        }))
        await shop.goto('/advertiser/ads')
        await shop.getByLabel('广告名称').fill(title)
        await shop.getByLabel('投放类目').selectOption('收纳箱')
        await shop.getByLabel('素材地址').fill(img)
        await shop.getByLabel('预算（元）').fill('45.00')
        await shop.getByText('提交审核').click()
        await expect(shop.getByText(/广告已提交/)).toBeVisible()
        const auth = 'Basic ' + Buffer.from('admin:' + process.env.AD_INIT_ADMIN).toString('base64')
        const headers = { Authorization: auth }
        const session = await request.get('/api/session', { headers })
        expect(session.status()).toBe(200)
        const csrf = await session.json()
        expect(csrf.header).toBe('X-CSRF-TOKEN')
        const pending = await request.get('/api/admin/ads/pending', { headers })
        const row = (await pending.json()).find(ad => ad.name === title)
        expect(row.version).toBe(0)
        const { cookies } = await request.storageState()
        const cookie = cookies.map(c => c.name + '=' + c.value).join('; ')
        const jar = join(process.env.REVIEW_JM, 'bin', 'ApacheJMeter.jar')
        const results = info.outputPath('votes.jtl')
        execFileSync('java', ['-jar', jar, '-n', '-t', resolve('tests/review.jmx'),
            '-Jad=' + row.id, '-l', results, '-j', info.outputPath('votes.log')], {
            timeout: 55000,
            env: {
                ...process.env, QA_AUTH: auth, QA_COOKIE: cookie, QA_TOKEN: csrf.token,
                JMETER_HOME: process.env.REVIEW_JM
            }
        })
        const lines = readFileSync(results, 'utf8').trim().split(/\r?\n/)
        const fields = lines.shift().split(',')
        const entries = lines.map(line => line.split(','))
        const codes = entries.map(row => row[fields.indexOf('responseCode')])
        const times = entries.map(row => Number(row[fields.indexOf('elapsed')]))
        console.log('JMeter codes=' + codes.join('/') + ' elapsed(ms)=' + times.join('/'))
        expect(entries).toHaveLength(8)
        expect(codes.sort()).toEqual(['200', ...Array(7).fill('409')])
        await shop.reload()
        await expect(shop.getByRole('row').filter({ hasText: title })).toContainText('审核通过')
        await shop.close()
    })
}
