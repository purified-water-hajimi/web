import { defineConfig } from '@playwright/test'
import { randomUUID } from 'node:crypto'

const baseURL = 'http://127.0.0.1:18652'
const db = process.env.SPRING_DATASOURCE_URL || ''
if (!/^jdbc:mysql:\/\/127\.0\.0\.1:\d+\/ad_checks$/.test(db)) {
    throw new Error('Use check-ad.ps1 -Browser with an isolated test database.')
}
for (const name of ['ADMIN', 'FIRST', 'SECOND']) {
    process.env['AD_INIT_' + name] ??= randomUUID()
}

export default defineConfig({
    testDir: './tests',
    workers: 1,
    use: { baseURL, channel: 'chrome', headless: true },
    webServer: {
        command: 'mvn -B -ntp -f ../demo/pom.xml spring-boot:run',
        url: baseURL + '/admin/members',
        timeout: 120000,
        reuseExistingServer: false,
        env: { AD_INIT_ENABLED: 'true', SERVER_PORT: '18652', SERVER_ADDRESS: '127.0.0.1' }
    }
})
