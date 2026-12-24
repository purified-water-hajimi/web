import { defineConfig } from '@playwright/test'
import { randomUUID } from 'node:crypto'

const baseURL = 'http://127.0.0.1:18652'
const db = process.env.SPRING_DATASOURCE_URL || ''
if (!/^jdbc:mysql:\/\/127\.0\.0\.1:\d+\/ad_checks$/.test(db)) {
    throw new Error('Use check-ad.ps1 -Browser with an isolated test database.')
}
for (const name of ['ADMIN', 'FIRST', 'SECOND', 'NEWS', 'FEED']) {
    process.env['AD_INIT_' + name] ??= randomUUID()
}

export default defineConfig({
    testDir: './tests',
    workers: 1,
    use: { baseURL, channel: 'chrome', headless: true },
    webServer: [{
        command: 'mvn -B -ntp -f ../demo/pom.xml spring-boot:run',
        url: baseURL + '/admin/members',
        timeout: 120000,
        reuseExistingServer: false,
        env: { AD_INIT_ENABLED: 'true', SERVER_PORT: '18652', SERVER_ADDRESS: '127.0.0.1' }
    }, ...(process.env.SHOP_TEST_URL ? [{
        command: 'mvn -B -ntp -f ../../shop/pom.xml spring-boot:run',
        url: 'http://127.0.0.1:18653/products',
        timeout: 150000,
        reuseExistingServer: false,
        env: {
            SERVER_PORT: '18653',
            SPRING_DATASOURCE_URL: process.env.SHOP_TEST_URL,
            SPRING_DATASOURCE_USERNAME: 'shop',
            SPRING_DATASOURCE_PASSWORD: process.env.SHOP_TEST_PWD,
            SHOP_PLATFORM: baseURL,
            SHOP_PASSWORD: process.env.AD_INIT_FIRST,
            AD_INIT_ADMIN: '', AD_INIT_SECOND: '', AD_DB_PASSWORD: '', MYSQL_PASSWORD: ''
        }
    }] : [])]
})
