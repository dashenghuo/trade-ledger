export const RESOURCE_ORDER = ['customers', 'goods', 'inbound', 'sales']

export const RESOURCE_CONFIG = {
  customers: {
    label: '客户管理',
    short: '客',
    desc: '录入、查询、维护客户档案，支持 Excel 导入导出',
    filters: [
      { field: 'keyword', label: '关键词', placeholder: '客户名字 / 联系方式 / 微信号 / 备注' },
      { field: 'gender', label: '性别', type: 'select', options: ['男', '女'] },
      { field: 'level', label: '客户级别', type: 'select', options: ['核心客户', 'VIP', '普通', '潜在客户'] }
    ],
    suggestions: {
      gender: ['男', '女'],
      level: ['核心客户', 'VIP', '普通', '潜在客户']
    },
    summary: null
  },
  goods: {
    label: '商品货物管理',
    short: '货',
    desc: '维护商品大类、细类与名称，供入库和销售单据关联',
    filters: [
      { field: 'keyword', label: '关键词', placeholder: '商品大类 / 细类 / 商品名称' },
      { field: 'category', label: '商品大类', type: 'select', options: ['海鲜', '冻品', '干货', '粮油', '其他'] },
      { field: 'subCategory', label: '商品细类', placeholder: '输入细类' }
    ],
    suggestions: {
      category: ['海鲜', '冻品', '干货', '粮油', '其他']
    },
    summary: null
  },
  inbound: {
    label: '入库明细',
    short: '入',
    desc: '按日期与船只登记入库货物、数量、单价与结账金额',
    filters: [
      { field: 'keyword', label: '关键词', placeholder: '船只 / 商品名称 / 备注' },
      { field: 'dateFrom', label: '开始日期', type: 'date' },
      { field: 'dateTo', label: '结束日期', type: 'date' },
      { field: 'vessel', label: '所属船只', placeholder: '输入船只' },
      { field: 'goodsName', label: '商品名称', list: 'goods' }
    ],
    suggestions: {},
    summary: [
      { field: 'amount', label: '金额合计' },
      { field: 'settledAmount', label: '结账金额合计' }
    ]
  },
  sales: {
    label: '销售明细',
    short: '销',
    desc: '登记客户销售单据、金额与付款状态',
    filters: [
      { field: 'keyword', label: '关键词', placeholder: '客户 / 商品 / 单据 / 备注' },
      { field: 'dateFrom', label: '付款日期起', type: 'date' },
      { field: 'dateTo', label: '付款日期止', type: 'date' },
      { field: 'customerName', label: '客户名字', list: 'customers' },
      { field: 'goodsName', label: '商品名称', list: 'goods' },
      { field: 'paid', label: '是否付款', type: 'select', options: ['是', '否'] }
    ],
    suggestions: {},
    summary: [
      { field: 'amount', label: '销售金额合计' }
    ]
  }
}
