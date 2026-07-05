<script setup>
import { ref, watch, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useCourseStore } from '@/stores/course'

const props = defineProps({
  visible: { type: Boolean, default: false },
  course: { type: Object, default: null },
})
const emit = defineEmits(['update:visible', 'saved'])

const store = useCourseStore()
const formRef = ref(null)
const loading = ref(false)
const conflicts = ref([])

const isEdit = computed(() => !!props.course)

const colors = [
  '#4A90D9', '#5CB85C', '#F0AD4E', '#9B59B6', '#E91E63',
  '#5BC0DE', '#7F8C8D', '#E74C3C', '#8D6E63', '#3F51B5',
]

const form = ref(getDefaultForm())

function getDefaultForm() {
  return {
    name: '', teacher: '', location: '', dayOfWeek: [], periodStart: 1, periodEnd: 2,
    weekStart: 1, weekEnd: 16, weekType: 'ALL', color: '#4A90D9',
    courseType: '', semester: store.currentSemester, remark: '',
  }
}

const rules = {
  name: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  dayOfWeek: [{ required: true, message: '请选择上课周几', trigger: 'change' }],
  periodStart: [{ required: true, message: '请选择起始节次', trigger: 'change' }],
  periodEnd: [{ required: true, message: '请选择结束节次', trigger: 'change' }],
  weekStart: [{ required: true, message: '请填写起始周', trigger: 'blur' }],
  weekEnd: [{ required: true, message: '请填写结束周', trigger: 'blur' }],
  weekType: [{ required: true, message: '请选择单双周', trigger: 'change' }],
}

const weekDayOptions = [
  { label: '周一', value: 1 }, { label: '周二', value: 2 }, { label: '周三', value: 3 },
  { label: '周四', value: 4 }, { label: '周五', value: 5 }, { label: '周六', value: 6 }, { label: '周日', value: 7 },
]

watch(() => props.visible, (val) => {
  if (val) {
    conflicts.value = []
    if (props.course) {
      form.value = {
        name: props.course.name || '',
        teacher: props.course.teacher || '',
        location: props.course.location || '',
        dayOfWeek: [...(props.course.dayOfWeek || [])],
        periodStart: props.course.periodStart || 1,
        periodEnd: props.course.periodEnd || 2,
        weekStart: props.course.weekStart || 1,
        weekEnd: props.course.weekEnd || 16,
        weekType: props.course.weekType || 'ALL',
        color: props.course.color || '#4A90D9',
        courseType: props.course.courseType || '',
        semester: props.course.semester || store.currentSemester,
        remark: props.course.remark || '',
      }
    } else {
      form.value = getDefaultForm()
    }
  }
})

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const data = { ...form.value }
    let result
    if (isEdit.value) {
      result = await store.editCourse(props.course.id, data)
    } else {
      result = await store.addCourse(data)
    }

    if (result.conflicts?.length) {
      conflicts.value = result.conflicts
      try {
        await ElMessageBox.confirm(
          `该时段已有 ${result.conflicts.map(c => c.name).join('、')}，确认保存？`,
          '时间冲突警告',
          { confirmButtonText: '仍然保存', cancelButtonText: '取消', type: 'warning' }
        )
        // Force save without conflict check: just do a direct add
        await store.addCourse(data)
        emit('saved')
        emit('update:visible', false)
      } catch { /* 取消 */ }
      return
    }
    emit('saved')
    emit('update:visible', false)
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('保存失败')
  } finally {
    loading.value = false
  }
}

async function handleDelete() {
  try {
    await ElMessageBox.confirm('确定删除该课程？', '确认删除', { type: 'warning' })
    await store.removeCourse(props.course.id)
    ElMessage.success('删除成功')
    emit('saved')
    emit('update:visible', false)
  } catch { /* 取消 */ }
}
</script>

<template>
  <el-dialog
    :model-value="visible"
    @update:model-value="$emit('update:visible', $event)"
    :title="isEdit ? '编辑课程' : '添加课程'"
    width="580px"
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
      <el-form-item label="课程名称" prop="name">
        <el-input v-model="form.name" placeholder="如：高等数学" maxlength="100" />
      </el-form-item>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="教师">
            <el-input v-model="form.teacher" placeholder="选填" maxlength="50" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="地点">
            <el-input v-model="form.location" placeholder="选填" maxlength="100" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="上课周几" prop="dayOfWeek">
        <el-checkbox-group v-model="form.dayOfWeek">
          <el-checkbox v-for="d in weekDayOptions" :key="d.value" :label="d.value">{{ d.label }}</el-checkbox>
        </el-checkbox-group>
      </el-form-item>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="起始节次" prop="periodStart">
            <el-input-number v-model="form.periodStart" :min="1" :max="12" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="结束节次" prop="periodEnd">
            <el-input-number v-model="form.periodEnd" :min="1" :max="12" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="起始周" prop="weekStart">
            <el-input-number v-model="form.weekStart" :min="1" :max="20" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="结束周" prop="weekEnd">
            <el-input-number v-model="form.weekEnd" :min="1" :max="20" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="单双周" prop="weekType">
        <el-radio-group v-model="form.weekType">
          <el-radio label="ALL">每周</el-radio>
          <el-radio label="ODD">单周</el-radio>
          <el-radio label="EVEN">双周</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="颜色标签">
        <div class="color-picker">
          <span
            v-for="c in colors" :key="c"
            class="color-dot"
            :class="{ active: form.color === c }"
            :style="{ backgroundColor: c }"
            @click="form.color = c"
          />
        </div>
      </el-form-item>
      <el-form-item label="课程类型">
        <el-select v-model="form.courseType" placeholder="选填" clearable style="width: 100%">
          <el-option label="必修" value="REQUIRED" />
          <el-option label="选修" value="ELECTIVE" />
          <el-option label="公选" value="PUBLIC" />
        </el-select>
      </el-form-item>
      <el-form-item label="学期">
        <el-input :model-value="form.semester" disabled />
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="200" show-word-limit placeholder="选填" />
      </el-form-item>

      <el-alert
        v-if="conflicts.length > 0"
        title="时间冲突"
        type="warning"
        :description="`该时段已有：${conflicts.map(c => c.name).join('、')}`"
        show-icon
        :closable="false"
        style="margin-bottom: 12px"
      />
    </el-form>

    <template #footer>
      <el-button @click="$emit('update:visible', false)">取消</el-button>
      <el-button v-if="isEdit" type="danger" @click="handleDelete">删除</el-button>
      <el-button type="primary" :loading="loading" @click="handleSubmit">
        {{ isEdit ? '保存' : '添加' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.color-picker { display: flex; gap: 10px; flex-wrap: wrap; }
.color-dot {
  width: 28px; height: 28px; border-radius: 50%;
  cursor: pointer; border: 2px solid transparent; transition: all 0.2s;
}
.color-dot:hover {
  transform: scale(1.18);
  box-shadow: 0 0 0 2px var(--jade-light), 0 2px 8px rgba(61,122,124,0.15);
}
.color-dot.active {
  border-color: #fff;
  box-shadow: 0 0 0 3px var(--jade-mid), 0 0 12px rgba(61,122,124,0.25), 0 2px 8px rgba(0,0,0,0.12);
}
</style>
