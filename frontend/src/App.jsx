import React, { useCallback, useEffect, useState } from 'react'
import { api } from './api.js'
import { RESOURCE_CONFIG, RESOURCE_ORDER } from './config.js'
import ResourcePage from './components/ResourcePage.jsx'

export default function App() {
  const [resource, setResource] = useState('customers')
  const [meta, setMeta] = useState(null)
  const [health, setHealth] = useState(null)
  const [options, setOptions] = useState({
    customers: [], goods: [], customersOptions: ['customerName'], goodsOptions: ['goodsName']
  })
  const [toast, setToast] = useState(null)

  const showToast = useCallback((message, type = 'success') => {
    setToast({ message, type })
    setTimeout(() => setToast(null), 3600)
  }, [])

  const refreshOptions = useCallback(async () => {
    try {
      const [c, g] = await Promise.all([
        api.page('customers', { page: 1, size: 500 }),
        api.page('goods', { page: 1, size: 500 })
      ])
      setOptions({
        customers: c.rows.map(r => r.name),
        goods: g.rows.map(r => r.name),
        customersOptions: ['customerName'],
        goodsOptions: ['goodsName']
      })
    } catch (e) {
      // 后端未启动时静默，由页面提示
    }
  }, [])

  useEffect(() => {
    api.meta().then(setMeta).catch(e => showToast(e.message, 'error'))
    api.health().then(setHealth).catch(() => {})
    refreshOptions()
  }, [refreshOptions, showToast])

  const storageLabel = health?.storage === 'excel' ? 'Excel 文件存储' : 'MySQL 数据库'

  return (
    <div className="layout">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-mark">贸</div>
          <div>
            <div className="brand-title">货物买卖记录</div>
            <div className="brand-sub">进销存台账系统</div>
          </div>
        </div>
        <div className="nav-title">业务模块</div>
        <nav>
          {RESOURCE_ORDER.map(key => (
            <button key={key} className={'nav-item' + (resource === key ? ' active' : '')}
                    onClick={() => setResource(key)}>
              <span className="nav-icon">{RESOURCE_CONFIG[key].short}</span>
              <span>{RESOURCE_CONFIG[key].label}</span>
            </button>
          ))}
        </nav>
        <div className="sidebar-foot">
          <div className="storage-pill"><span className="dot" />{storageLabel}</div>
          <div className="foot-note">Java 8 · Spring Boot · MyBatis · React</div>
        </div>
      </aside>

      <main className="main">
        {meta ? (
          <ResourcePage key={resource} resource={resource} meta={meta[resource]}
                        options={options} onToast={showToast} onChanged={refreshOptions} />
        ) : (
          <div className="loading">正在连接后端服务...</div>
        )}
      </main>

      {toast && <div className={'toast toast-' + toast.type}>{toast.message}</div>}
    </div>
  )
}
