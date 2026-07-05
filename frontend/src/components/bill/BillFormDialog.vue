<script setup>
import { ref, computed, watch } from 'vue'
import { useBillStore } from '@/stores/bill'

const store = useBillStore()

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  editBill: { type: Object, default: null },
  initialData: { type: Object, default: null }
})

const emit = defineEmits(['update:modelValue'])

const formRef = ref(null)
const saving = ref(false)

const form = ref({
  amount: '',
  categoryId: null,
  date: new Date().toISOString().slice(0, 10),
  remark: '',
  tags: '',
  saveAsTemplate: false
})

const isEdit = computed(() => !!props.editBill)
const title = computed(() => isEdit.value ? '编辑账单' : '记一笔')

watch(() => props.modelValue, (val) => {
  if (val) {
    if (props.editBill) {
      form.value = {
        amount: String(props.editBill.amount || ''),
        categoryId: props.editBill.categoryId,
        date: props.editBill.date || '',
        remark: props.editBill.remark || '',
        tags: props.editBill.tags || '',
        saveAsTemplate: false
      }
    } else if (props.initialData) {
      form.value = {
        amount: String(props.initialData.amount || ''),
        categoryId: props.initialData.categoryId || null,
        date: new Date().toISOString().slice(0, 10),
        remark: '',
        tags: '',
        saveAsTemplate: props.initialData.saveAsTemplate || false
      }
    } else {
      form.value = {
        amount: '',
        categoryId: null,
        date: new Date().toISOString().slice(0, 10),
        remark: '',
        tags: '',
        saveAsTemplate: false
      }
    }
  }
})

async function handleSubmit() {
  if (!formRef.value) return
  try { await formRef.value.validate() } catch { return }

  saving.value = true
  try {
    const data = {
      amount: Number(form.value.amount),
      categoryId: form.value.categoryId,
      date: form.value.date || undefined,
      remark: form.value.remark || undefined,
      tags: form.value.tags || undefined,
      saveAsTemplate: form.value.saveAsTemplate
    }

    if (isEdit.value) {
      await store.updateBill(props.editBill.id, data)
    } else {
      await store.createBill(data)
    }

    if (form.value.saveAsTemplate && !isEdit.value) {
      try {
        await store.createTemplate({
          name: form.value.remark || store.categories.find(c => c.id === form.value.categoryId)?.name || '快捷记账',
          amount: Number(form.value.amount),
          categoryId: form.value.categoryId
        })
      } catch { /* 已存在忽略 */ }
    }

    emit('update:modelValue', false)
  } finally {
    saving.value = false
  }
}

function handleClose() {
  emit('update:modelValue', false)
}
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    @update:model-value="emit('update:modelValue', $event)"
    :title="title"
    width="420px"
    :close-on-click-modal="false"
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" label-width="70px" :disabled="saving">
      <el-form-item label="金额" prop="amount" :rules="[
        { required: true, message: '请输入金额', trigger: 'blur' },
        { pattern: /^\d+(\.\d{1,2})?$/, message: '金额格式不正确', trigger: 'blur' }
      ]">
        <el-input v-model="form.amount" placeholder="0.00" type="number" :min="0.01" :step="0.01">
          <template #prefix>¥</template>
        </el-input>
      </el-form-item>

      <el-form-item label="分类" prop="categoryId" :rules="[{ required: true, message: '请选择分类', trigger: 'change' }]">
        <el-select v-model="form.categoryId" placeholder="选择分类" class="w-full">
          <el-option v-for="cat in store.categories" :key="cat.id" :label="`${cat.icon || ''} ${cat.name}`" :value="cat.id" />
        </el-select>
      </el-form-item>

      <el-form-item label="日期">
        <el-date-picker v-model="form.date" type="date" placeholder="选择日期" class="w-full"
          format="YYYY-MM-DD" value-format="YYYY-MM-DD" />
      </el-form-item>

      <el-form-item label="备注">
        <el-input v-model="form.remark" placeholder="可选，如 午餐" maxlength="200" show-word-limit />
      </el-form-item>

      <el-form-item label="标签">
        <el-input v-model="form.tags" placeholder="可选，如 外卖,聚餐" maxlength="200" />
      </el-form-item>

      <el-form-item v-if="!isEdit">
        <el-checkbox v-model="form.saveAsTemplate">保存为快速记账模板</el-checkbox>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose" :disabled="saving">取消</el-button>
      <el-button type="primary" @click="handleSubmit" :loading="saving">
        {{ isEdit ? '保存修改' : '记一笔' }}
      </el-button>
    </template>
  </el-dialog>
</template>
