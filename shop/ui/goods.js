const art = { 运动鞋: 'run', 衣服: 'tee', 篮球: 'ball', 燕麦: 'oats' }

export function picture(type) {
    return art[type] ? '/goods/' + art[type] + '.svg' : ''
}
