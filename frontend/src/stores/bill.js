import { defineStore } from 'pinia'
import {
  getBills, createBill, updateBill, deleteBill, getBillStats,
  getCategories, createCategory, updateCategory, deleteCategory,
  getFixedExpenses, createFixedExpense, updateFixedExpense,
  toggleFixedExpense, deleteFixedExpense,
  getBillTemplates, createBillTemplate, deleteBillTemplate
} from '@/api/bill'
import { ElMessage } from 'element-plus'

export const useBillStore = defineStore('bill', {
  state: () => ({
    currentView: 'month',
    currentDate: new Date().toISOString().slice(0, 7),
    bills: [],
    billTotal: 0,
    billPage: 1,
    billPageSize: 20,
    stats: null,
    categories: [],
    fixedExpenses: [],
    templates: [],
    loading: false
  }),

  getters: {
    groupedBills(state) {
      const groups = {}
      for (const bill of state.bills) {
        const key = bill.date
        if (!groups[key]) groups[key] = []
        groups[key].push(bill)
      }
      return Object.entries(groups).sort((a, b) => b[0].localeCompare(a[0]))
    }
  },

  actions: {
    async fetchBills(params = {}) {
      this.loading = true
      try {
        const res = await getBills({
          month: this.currentView === 'month' ? this.currentDate : undefined,
          ...params,
          page: this.billPage,
          pageSize: this.billPageSize
        })
        this.bills = res.data.records || []
        this.billTotal = res.data.total || 0
      } finally {
        this.loading = false
      }
    },

    async fetchStats(params = {}) {
      try {
        const res = await getBillStats({
          type: this.currentView,
          date: this.currentDate,
          ...params
        })
        this.stats = res.data
      } catch {
        this.stats = null
      }
    },

    async createBill(data) {
      await createBill(data)
      ElMessage.success('记账成功')
      await Promise.all([this.fetchBills(), this.fetchStats(), this.fetchTemplates()])
    },

    async updateBill(id, data) {
      await updateBill(id, data)
      ElMessage.success('账单更新成功')
      await Promise.all([this.fetchBills(), this.fetchStats()])
    },

    async deleteBill(id) {
      await deleteBill(id)
      ElMessage.success('账单已删除')
      await Promise.all([this.fetchBills(), this.fetchStats()])
    },

    async fetchCategories() {
      const res = await getCategories()
      this.categories = res.data || []
    },

    async createCategory(data) {
      await createCategory(data)
      ElMessage.success('分类创建成功')
      await this.fetchCategories()
    },

    async updateCategory(id, data) {
      await updateCategory(id, data)
      ElMessage.success('分类更新成功')
      await this.fetchCategories()
    },

    async deleteCategory(id) {
      await deleteCategory(id)
      ElMessage.success('分类已删除')
      await this.fetchCategories()
    },

    async fetchFixedExpenses() {
      const res = await getFixedExpenses()
      this.fixedExpenses = res.data || []
    },

    async createFixedExpense(data) {
      await createFixedExpense(data)
      ElMessage.success('固定支出创建成功')
      await this.fetchFixedExpenses()
    },

    async updateFixedExpense(id, data) {
      await updateFixedExpense(id, data)
      ElMessage.success('固定支出更新成功')
      await this.fetchFixedExpenses()
    },

    async toggleFixedExpense(id) {
      await toggleFixedExpense(id)
      await this.fetchFixedExpenses()
    },

    async deleteFixedExpense(id) {
      await deleteFixedExpense(id)
      ElMessage.success('固定支出已删除')
      await this.fetchFixedExpenses()
    },

    async fetchTemplates() {
      const res = await getBillTemplates()
      this.templates = res.data || []
    },

    async createTemplate(data) {
      await createBillTemplate(data)
      ElMessage.success('模板保存成功')
      await this.fetchTemplates()
    },

    async deleteTemplate(id) {
      await deleteBillTemplate(id)
      await this.fetchTemplates()
    },

    setView(view) {
      this.currentView = view
    },

    setDate(date) {
      this.currentDate = date
      this.billPage = 1
    }
  }
})
