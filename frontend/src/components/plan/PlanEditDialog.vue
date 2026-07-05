<script setup>
import { ref, watch, computed } from 'vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  plan: { type: Object, default: null },
})

const emit = defineEmits(['close', 'save'])

const isEdit = computed(() => !!props.plan)

const form = ref({
  title: '',
  description: '',
  deadline: '',
  importance: 'NORMAL',
  courseId: null,
  relationType: null,
  estimatedHours: null,
})

const subtasks = ref([])
const newStTitle = ref('')

function resetForm() {
  form.value = {
    title: '', description: '', deadline: '',
    importance: 'NORMAL', courseId: null, relationType: null, estimatedHours: null,
  }
  subtasks.value = []
  newStTitle.value = ''
}

watch(() => props.visible, (val) => {
  if (val) {
    if (props.plan) {
      form.value = {
        title: props.plan.title || '',
        description: props.plan.description || '',
        deadline: props.plan.deadline || '',
        importance: props.plan.importance || 'NORMAL',
        courseId: props.plan.courseId || null,
        relationType: props.plan.relationType || null,
        estimatedHours: props.plan.estimatedHours || null,
      }
      subtasks.value = (props.plan.subtasks || []).map(s => ({ title: s.title }))
    } else {
      resetForm()
    }
  }
})

function addSubTask() {
  const title = newStTitle.value.trim()
  if (!title) return
  subtasks.value.push({ title })
  newStTitle.value = ''
}

function removeSubTask(index) {
  subtasks.value.splice(index, 1)
}

function handleSubmit() {
  if (!form.value.title.trim()) return

  emit('save', {
    ...form.value,
    deadline: form.value.deadline ? new Date(form.value.deadline).toISOString() : null,
    subtasks: subtasks.value,
  })
  emit('close')
}
</script>

<template>
  <el-dialog
    :model-value="visible"
    :title="isEdit ? '编辑计划' : '新建计划'"
    width="520px"
    @close="emit('close')"
  >
    <el-form :model="form" label-width="80px" size="default">
      <el-form-item label="标题" required>
        <el-input v-model="form.title" placeholder="输入计划标题" maxlength="200" />
      </el-form-item>

      <el-form-item label="截止日期" required>
        <el-date-picker
          v-model="form.deadline"
          type="datetime"
          placeholder="选择截止日期"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="重要性">
        <div class="flex gap-2">
          <el-button
            v-for="opt in [{ v: 'URGENT', l: '🔴 特别重要' }, { v: 'IMPORTANT', l: '🟡 重要' }, { v: 'NORMAL', l: '⚪ 普通' }]"
            :key="opt.v"
            :type="form.importance === opt.v ? 'primary' : 'default'"
            :plain="form.importance !== opt.v"
            size="small"
            @click="form.importance = opt.v"
          >
            {{ opt.l }}
          </el-button>
        </div>
      </el-form-item>

      <el-form-item label="预计耗时">
        <el-input-number v-model="form.estimatedHours" :min="0" :step="0.5" placeholder="小时" style="width: 100%" />
      </el-form-item>

      <el-form-item label="描述">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="3"
          placeholder="详细描述（选填）"
          maxlength="2000"
          show-word-limit
        />
      </el-form-item>

      <el-form-item label="子任务">
        <div class="w-full">
          <div v-for="(st, i) in subtasks" :key="i" class="flex items-center gap-2 mb-2">
            <span class="text-sm text-gray-500 flex-1">{{ st.title }}</span>
            <el-button size="small" text type="danger" @click="removeSubTask(i)">删除</el-button>
          </div>
          <div class="flex gap-2">
            <el-input
              v-model="newStTitle"
              size="small"
              placeholder="添加子任务"
              maxlength="200"
              @keyup.enter="addSubTask"
            />
            <el-button size="small" @click="addSubTask">添加</el-button>
          </div>
        </div>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="emit('close')">取消</el-button>
      <el-button type="primary" :disabled="!form.title.trim()" @click="handleSubmit">
        {{ isEdit ? '保存' : '创建' }}
      </el-button>
    </template>
  </el-dialog>
</template>
