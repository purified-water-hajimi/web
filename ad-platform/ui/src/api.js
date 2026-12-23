let session

async function request(path, opts) {
    const res = await fetch('/api' + path, opts)
    const data = await res.json().catch(() => null)
    if (!res.ok) {
        const msg = {
            400: '请检查输入内容。',
            401: '请重新登录。',
            403: '无权执行或验证已过期，请刷新页面。',
            404: '找不到请求的记录。',
            409: '记录已变化，请刷新页面。'
        }
        const err = new Error(data?.message || msg[res.status] || '请求失败，请稍后重试。')
        err.status = res.status
        throw err
    }
    if (!data) throw new Error('没有收到有效数据，请刷新页面。')
    return data
}

export async function init() {
    session = await request('/session')
    return session.username
}

export const get = path => request(path)

export function post(path, body = {}) {
    return request(path, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            [session.header]: session.token
        },
        body: JSON.stringify(body)
    })
}
