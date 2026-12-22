import React, { useCallback, useEffect, useRef, useState } from 'react'
import { api } from '../api.js'
import { RESOURCE_CONFIG } from '../config.js'
import Modal from './Modal.jsx'

const EMPTY_FILTERS = {}
const SIZE = 20

function today() {
  const d = new Date()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${d.getFullYear()}-${m}-${day}`
}

function formatCell(col, value) {
  if (value === null || value === undefined || value === '') return <span className="muted">—</span>
  if (col.type === 'BOOLEAN') {
    const yes = value === true || value === '是' || value === 'true'
    return <span className={'badge ' + (yes ? 'badge-green' : 'badge-amber')}>{yes ? '已付款' : '未付款'}</span>
  }
  if (col.type === 'NUMBER') {
    const n = Number(value)
    return isNaN(n) ? String(value) : n.toLocaleString('zh-CN', { maximumFractionDigits: 3 })
  }
  return String(value)
}

function emptyForm(columns) {
  const form = {}
  columns.forEach(c => {
    if (c.type === 'BOOLEAN') form[c.field] = '否'
    else form[c.field] = ''
  })
  return form
}

function toFormValues(columns, row) {
  const form = {}
  columns.forEach(c => {
    const v = row ? row[c.field] : null
    if (v === null || v === undefined) form[c.field] = c.type === 'BOOLEAN' ? '否' : ''
    else if (c.type === 'BOOLEAN') form[c.field] = (v === true || v === '是') ? '是' : '否'
    else form[c.field] = String(v)
  })
  return form
}

function toPayload(columns, form) {
  const body = {}
  columns.forEach(c => {
    const raw = form[c.field]
    if (c.type === 'BOOLEAN') body[c.field] = raw === '是'
    else if (c.type === 'NUMBER') body[c.field] = (raw === '' || raw === null || raw === undefined) ? null : Number(raw)
    else body[c.field] = (raw === '' || raw === null || raw === undefined) ? null : String(raw)
  })
  return body
}

export default function ResourcePage({ resource, meta, options, onToast, onChanged }) {
  const cfg = RESOURCE_CONFIG[resource]
  const columns = meta ? meta.columns : []
  const [filters, setFilters] = useState(EMPTY_FILTERS)
  const [applied, setApplied] = useState(EMPTY_FILTERS)
  const [page, setPage] = useState(1)
  const [size, setSize] = useState(SIZE)
  const [result, setResult] = useState({ rows: [], total: 0, page: 1, size: SIZE })
  const [summary, setSummary] = useState(null)
  const [loading, setLoading] = useState(false)

  const [formOpen, setFormOpen] = useState(false)
  const [editingId, setEditingId] = useState(null)
  const [form, setForm] = useState({})
  const [formError, setFormError] = useState('')
  const [saving, setSaving] = useState(false)

  const [viewRow, setViewRow] = useState(null)
  const [importOpen, setImportOpen] = useState(false)
  const [importFile, setImportFile] = useState(null)
  const [importResult, setImportResult] = useState(null)
  const [importing, setImporting] = useState(false)
  const fileInput = useRef(null)

  useEffect(() => {
    setFilters({})
    setApplied({})
    setPage(1)
    setSummary(null)
  }, [resource])

  const load = useCallback(async () => {
    if (!meta) return
    setLoading(true)
    try {
      const data = await api.page(resource, { ...applied, page, size })
      setResult(data)
      if (cfg.summary) {
        const sums = {}
        cfg.summary.forEach(s => { sums[s.field] = 0 })
        const all = await fetchAll(resource, applied)
        all.forEach(row => cfg.summary.forEach(s => {
          const v = Number(row[s.field])
          if (!isNaN(v)) sums[s.field] += v
        }))
        setSummary({ count: all.length, values: sums })
      }
    } catch (e) {
      onToast(e.message, 'error')
    } finally {
      setLoading(false)
    }
  }, [resource, meta, applied, page, size, cfg, onToast])

  useEffect(() => { load() }, [load])

  async function fetchAll(res, appliedFilters) {
    const all = []
    let p = 1
    while (true) {
      const r = await api.page(res, { ...appliedFilters, page: p, size: 200 })
      all.push(...r.rows)
      if (all.length >= r.total || r.rows.length === 0) break
      p++
    }
    return all
  }

  function applyFilters(e) {
    if (e) e.preventDefault()
    setPage(1)
    setApplied({ ...filters })
  }

  function resetFilters() {
    setFilters({})
    setApplied({})
    setPage(1)
  }

  function openCreate() {
    setEditingId(null)
    setForm(emptyForm(columns))
    setFormError('')
    setFormOpen(true)
  }

  function openEdit(row) {
    setEditingId(row.id)
    setForm(toFormValues(columns, row))
    setFormError('')
    setFormOpen(true)
  }

  function handleFieldChange(field, value) {
    setForm(prev => {
      const next = { ...prev, [field]: value }
      if (resource === 'inbound' && (field === 'quantity' || field === 'unitPrice')) {
        const q = Number(next.quantity)
        const p = Number(next.unitPrice)
        if (next.quantity !== '' && next.unitPrice !== '' && !isNaN(q) && !isNaN(p)) {
          const amount = (q * p).toFixed(2)
          next.amount = amount
          if (!prev.settledAmount || Number(prev.settledAmount) === Number(prev.amount)) next.settledAmount = amount
        }
      }
      if (resource === 'sales' && field === 'paid') {
        if (value === '是') { if (!next.paymentDate) next.paymentDate = today() }
        else next.paymentDate = ''
      }
      return next
    })
  }

  async function save(e) {
    e.preventDefault()
    const missing = columns.filter(c => c.required && (form[c.field] === '' || form[c.field] === null))
    if (missing.length) {
      setFormError('请填写：' + missing.map(c => c.title).join('、'))
      return
    }
    setSaving(true)
    setFormError('')
    try {
      const payload = toPayload(columns, form)
      if (editingId) await api.update(resource, editingId, payload)
      else await api.create(resource, payload)
      setFormOpen(false)
      onToast(editingId ? '修改成功' : '录入成功', 'success')
      onChanged()
      load()
    } catch (err) {
      setFormError(err.message)
    } finally {
      setSaving(false)
    }
  }

  async function remove(row) {
    const label = row.name || row.goodsName || row.customerName || ('ID ' + row.id)
    if (!window.confirm(`确定删除「${label}」这条记录吗？`)) return
    try {
      await api.remove(resource, row.id)
      onToast('删除成功', 'success')
      onChanged()
      load()
    } catch (e) {
      onToast(e.message, 'error')
    }
  }

  async function doExport() {
    try {
      await api.exportExcel(resource, applied)
      onToast('已导出当前筛选结果', 'success')
    } catch (e) {
      onToast(e.message, 'error')
    }
  }

  async function doTemplate() {
    try {
      await api.downloadTemplate(resource)
    } catch (e) {
      onToast(e.message, 'error')
    }
  }

  async function doImport() {
    if (!importFile) { onToast('请先选择 Excel 文件', 'error'); return }
    setImporting(true)
    try {
      const r = await api.importExcel(resource, importFile)
      setImportResult(r)
      onToast(`导入完成：新增 ${r.inserted} 条，更新 ${r.updated} 条，失败 ${r.failed} 条`, r.failed ? 'error' : 'success')
      if (r.inserted + r.updated > 0) { onChanged(); load() }
    } catch (e) {
      onToast(e.message, 'error')
    } finally {
      setImporting(false)
    }
  }

  function listIdFor(field) {
    const cfgList = cfg.filters.find(f => f.field === field)
    if (cfgList && cfgList.list) return 'dl-' + cfgList.list
    if (options.goodsOptions.includes(field)) return 'dl-goods'
    if (options.customersOptions.includes(field)) return 'dl-customers'
    if (cfg.suggestions[field]) return 'dl-sug-' + field
    return null
  }

  function renderField(col, readOnly = false) {
    const value = form[col.field] ?? ''
    const common = {
      value,
      disabled: readOnly,
      onChange: e => handleFieldChange(col.field, e.target.value),
      placeholder: col.required ? '必填' : (col.placeholder || '选填')
    }
    let input
    if (col.type === 'BOOLEAN') {
      const { placeholder: _ignored, ...selectProps } = common
      input = <select {...selectProps}><option value="是">是</option><option value="否">否</option></select>
    } else if (col.type === 'DATE') {
      input = <input type="date" {...common} />
    } else if (col.type === 'NUMBER') {
      input = <input type="number" step="any" min="0" {...common} />
    } else if (col.field === 'remark') {
      input = <textarea rows="2" {...common} />
    } else {
      const listId = listIdFor(col.field)
      input = <input type="text" list={listId || undefined} {...common} />
    }
    return (
      <div className="form-field" key={col.field}>
        <label>{col.title}{col.required && <span className="req">*</span>}</label>
        {input}
      </div>
    )
  }

  function renderFilter(f) {
    const val = filters[f.field] ?? ''
    const onChange = e => setFilters(prev => ({ ...prev, [f.field]: e.target.value }))
    if (f.type === 'select') {
      return (
        <div className="filter-field" key={f.field}>
          <label>{f.label}</label>
          <select value={val} onChange={onChange}>
            <option value="">全部</option>
            {f.options.map(o => <option key={o} value={o}>{o}</option>)}
          </select>
        </div>
      )
    }
    const listId = f.list ? 'dl-' + f.list : null
    return (
      <div className="filter-field" key={f.field}>
        <label>{f.label}</label>
        <input type={f.type === 'date' ? 'date' : 'text'} value={val} onChange={onChange}
               list={listId || undefined} placeholder={f.placeholder || ''} />
      </div>
    )
  }

  const totalPages = Math.max(1, Math.ceil(result.total / size))
  const loadingText = loading ? '加载中...' : `共 ${result.total} 条记录`

  return (
    <div className="page">
      <div className="page-head">
        <div>
          <h2>{cfg.label}</h2>
          <p>{cfg.desc}</p>
        </div>
        <div className="toolbar">
          <button className="btn btn-primary" onClick={openCreate}>＋ 录入</button>
          <button className="btn" onClick={doExport}>导出 Excel</button>
          <button className="btn" onClick={() => { setImportFile(null); setImportResult(null); setImportOpen(true) }}>导入 Excel</button>
        </div>
      </div>

      <form className="filter-bar" onSubmit={applyFilters}>
        {cfg.filters.map(renderFilter)}
        <div className="filter-actions">
          <button type="submit" className="btn btn-primary">查询</button>
          <button type="button" className="btn" onClick={resetFilters}>重置</button>
        </div>
      </form>

      {summary && (
        <div className="summary-bar">
          <span>当前筛选合计（{summary.count} 条）：</span>
          {cfg.summary.map(s => (
            <span className="summary-item" key={s.field}>
              {s.label}：<strong>¥ {Number(summary.values[s.field] || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</strong>
            </span>
          ))}
        </div>
      )}

      <div className="table-card">
        <div className="table-meta">{loadingText}</div>
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th className="col-id">ID</th>
                {columns.map(c => <th key={c.field} className={c.type === 'NUMBER' ? 'num' : ''}>{c.title}</th>)}
                <th className="col-ops">操作</th>
              </tr>
            </thead>
            <tbody>
              {result.rows.map(row => (
                <tr key={row.id}>
                  <td className="muted">{row.id}</td>
                  {columns.map(c => <td key={c.field} className={c.type === 'NUMBER' ? 'num' : ''}>{formatCell(c, row[c.field])}</td>)}
                  <td className="ops">
                    <button className="link-btn" onClick={() => setViewRow(row)}>查看</button>
                    <button className="link-btn" onClick={() => openEdit(row)}>修改</button>
                    <button className="link-btn link-danger" onClick={() => remove(row)}>删除</button>
                  </td>
                </tr>
              ))}
              {!loading && result.rows.length === 0 && (
                <tr><td colSpan={columns.length + 2} className="empty">暂无数据，点击「录入」或「导入 Excel」开始</td></tr>
              )}
            </tbody>
          </table>
        </div>
        <div className="pager">
          <span>第 {page} / {totalPages} 页</span>
          <div>
            <button className="btn btn-sm" disabled={page <= 1} onClick={() => setPage(p => p - 1)}>上一页</button>
            <button className="btn btn-sm" disabled={page >= totalPages} onClick={() => setPage(p => p + 1)}>下一页</button>
          </div>
        </div>
      </div>

      <datalist id="dl-goods">{options.goods.map(g => <option key={g} value={g} />)}</datalist>
      <datalist id="dl-customers">{options.customers.map(c => <option key={c} value={c} />)}</datalist>
      {Object.entries(cfg.suggestions).map(([field, list]) => (
        <datalist key={field} id={'dl-sug-' + field}>{list.map(v => <option key={v} value={v} />)}</datalist>
      ))}

      {formOpen && (
        <Modal title={editingId ? '修改' + cfg.label : '录入' + cfg.label} onClose={() => setFormOpen(false)}
               footer={<>
                 <button className="btn" onClick={() => setFormOpen(false)}>取消</button>
                 <button className="btn btn-primary" disabled={saving} onClick={save}>{saving ? '保存中...' : '保存'}</button>
               </>}>
          {formError && <div className="form-error">{formError}</div>}
          <form className="form-grid" onSubmit={save}>
            {columns.map(c => renderField(c))}
          </form>
        </Modal>
      )}

      {viewRow && (
        <Modal title="查看详情" onClose={() => setViewRow(null)}
               footer={<button className="btn btn-primary" onClick={() => setViewRow(null)}>关闭</button>}>
          <dl className="detail-grid">
            <dt>ID</dt><dd>{viewRow.id}</dd>
            {columns.map(c => <React.Fragment key={c.field}>
              <dt>{c.title}</dt>
              <dd>{formatCell(c, viewRow[c.field])}</dd>
            </React.Fragment>)}
            <dt>创建时间</dt><dd className="muted">{viewRow.createdAt || '—'}</dd>
            <dt>更新时间</dt><dd className="muted">{viewRow.updatedAt || '—'}</dd>
          </dl>
        </Modal>
      )}

      {importOpen && (
        <Modal title={'导入' + cfg.label} onClose={() => setImportOpen(false)}
               footer={<>
                 <button className="btn" onClick={doTemplate}>下载导入模板</button>
                 <button className="btn" onClick={() => setImportOpen(false)}>关闭</button>
                 <button className="btn btn-primary" disabled={importing} onClick={doImport}>{importing ? '导入中...' : '开始导入'}</button>
               </>}>
          <div className="import-box">
            <p className="hint">支持 .xlsx 格式。若文件包含 ID 列且 ID 已存在，则更新原记录；否则新增记录。首次使用建议先下载模板。</p>
            <input ref={fileInput} type="file" accept=".xlsx" onChange={e => { setImportFile(e.target.files[0]); setImportResult(null) }} />
            {importFile && <p className="hint">已选择：<strong>{importFile.name}</strong></p>}
            {importResult && (
              <div className="import-result">
                <div>新增 <strong>{importResult.inserted}</strong> 条，更新 <strong>{importResult.updated}</strong> 条，失败 <strong>{importResult.failed}</strong> 条</div>
                {importResult.errors.length > 0 && (
                  <ul>{importResult.errors.map((err, i) => <li key={i}>{err}</li>)}</ul>
                )}
              </div>
            )}
          </div>
        </Modal>
      )}
    </div>
  )
}
