import { defineConfig } from '@playwright/test'
import { randomUUID } from 'node:crypto'

const baseURL = 'http://127.0.0.1:18652'
const db = process.env.SPRING_DATASOURCE_URL || ''
if (process.env.SHOP_TEST_URL) process.env.SELLER_TEST_PWD ??= randomUUID()
const news = process.env.NEWS_TEST_URL
const feed = process.env.FEED_TEST_URL
if (feed && !/^jdbc:mysql:\/\/127\.0\.0\.1:\d+\/feed_checks$/.test(feed)) {
    throw new Error('Use check-feed.ps1 -Browser with an isolated feed database.')
}
if (news && !/^jdbc:mysql:\/\/127\.0\.0\.1:\d+\/news_checks$/.test(news)) {
    throw new Error('Use check-news.ps1 -Browser with an isolated news database.')
}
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
            SELLER_INIT: process.env.SELLER_TEST_PWD,
            SHOP_PASSWORD: process.env.AD_INIT_FIRST,
            AD_INIT_ADMIN: '', AD_INIT_SECOND: '', AD_DB_PASSWORD: '', MYSQL_PASSWORD: ''
        }
    }] : []), ...(news ? [{
        command: 'mvn -B -ntp -f ../../news/pom.xml spring-boot:run',
        url: 'http://127.0.0.1:18654/api/stories',
        timeout: 150000,
        reuseExistingServer: false,
        env: {
            SERVER_PORT: '18654',
            SPRING_DATASOURCE_URL: news,
            SPRING_DATASOURCE_USERNAME: 'news',
            SPRING_DATASOURCE_PASSWORD: process.env.NEWS_TEST_PWD,
            NEWS_PLATFORM: baseURL,
            NEWS_PASSWORD: process.env.AD_INIT_NEWS,
            AD_INIT_ADMIN: '', AD_INIT_FIRST: '', AD_INIT_SECOND: '', AD_INIT_FEED: '',
            AD_DB_PASSWORD: '', MYSQL_PASSWORD: '', SHOP_TEST_PWD: ''
        }
    }] : []), ...(feed ? [{
        command: 'mvn -B -ntp -f ../../feed/pom.xml spring-boot:run',
        url: 'http://127.0.0.1:18655/api/posts?visitor=demo-a',
        timeout: 150000,
        reuseExistingServer: false,
        env: {
            SERVER_PORT: '18655',
            SPRING_DATASOURCE_URL: feed,
            SPRING_DATASOURCE_USERNAME: 'feed',
            SPRING_DATASOURCE_PASSWORD: process.env.FEED_TEST_PWD,
            FEED_PLATFORM: baseURL,
            FEED_PASSWORD: process.env.AD_INIT_FEED,
            AD_INIT_ADMIN: '', AD_INIT_FIRST: '', AD_INIT_SECOND: '', AD_INIT_NEWS: '',
            AD_DB_PASSWORD: '', MYSQL_PASSWORD: '', SHOP_TEST_PWD: '', NEWS_TEST_PWD: ''
        }
    }] : [])]
})
