function qs(params = {}) {
  const sp = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && String(v).trim() !== '') sp.set(k, String(v).trim())
  })
  const s = sp.toString()
  return s ? '?' + s : ''
}

async function request(path, options = {}) {
  const res = await fetch('/api' + path, options)
  const type = res.headers.get('content-type') || ''
  if (type.includes('application/json')) {
    const json = await res.json()
    if (!res.ok || json.success === false) throw new Error(json.message || '请求失败')
    return json.data
  }
  if (!res.ok) throw new Error('请求失败（HTTP ' + res.status + '）')
  return res
}

async function downloadFile(path, fallbackName) {
  const res = await fetch('/api' + path)
  if (!res.ok) {
    let msg = '下载失败'
    try { msg = (await res.json()).message || msg } catch (e) { /* ignore */ }
    throw new Error(msg)
  }
  const disposition = res.headers.get('content-disposition') || ''
  const match = disposition.match(/filename\*=UTF-8''([^;]+)/i)
  let filename = fallbackName
  if (match) {
    try { filename = decodeURIComponent(match[1]) } catch (e) { /* ignore */ }
  }
  const blob = await res.blob()
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

export const api = {
  health: () => request('/health'),
  meta: () => request('/meta'),
  page: (resource, params) => request('/' + resource + qs(params)),
  get: (resource, id) => request(`/${resource}/${id}`),
  create: (resource, body) => request('/' + resource, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }),
  update: (resource, id, body) => request(`/${resource}/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }),
  remove: (resource, id) => request(`/${resource}/${id}`, { method: 'DELETE' }),
  exportExcel: (resource, params) => downloadFile('/' + resource + '/export' + qs(params), resource + '.xlsx'),
  downloadTemplate: (resource) => downloadFile('/' + resource + '/template', resource + '_导入模板.xlsx'),
  importExcel: (resource, file) => {
    const form = new FormData()
    form.append('file', file)
    return request('/' + resource + '/import', { method: 'POST', body: form })
  }
}
