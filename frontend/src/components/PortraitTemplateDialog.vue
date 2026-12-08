<template>
  <el-dialog
    :model-value="modelValue"
    title="角色形象模板管理"
    width="1080px"
    top="3vh"
    destroy-on-close
    @update:model-value="(v) => emit('update:modelValue', v)"
  >
    <div v-loading="loading" class="ptd-layout">
      <aside class="ptd-sidebar">
        <div class="ptd-sidebar-head">
          <span>模板列表</span>
          <el-button size="small" type="primary" link @click="createTemplate">新建</el-button>
        </div>
        <div class="ptd-template-list">
          <button
            v-for="t in templates"
            :key="t.id"
            :class="['ptd-template-item', { on: selectedId === t.id }]"
            @click="selectTemplate(t.id)"
          >
            <span>{{ t.name }}</span>
            <small>{{ t.canvasWidth }}×{{ t.canvasHeight }} · {{ t.code }}</small>
          </button>
          <div v-if="!templates.length" class="ptd-hint">暂无模板，点击「新建」创建第一套形象模板。</div>
        </div>
      </aside>

      <section v-if="form" class="ptd-editor">
        <div class="ptd-block">
          <div class="ptd-block-title">
            <span>模板设置</span>
            <div class="ptd-actions">
              <el-button size="small" @click="saveTemplate" :loading="saving">保存模板</el-button>
              <el-button size="small" type="danger" plain @click="removeTemplate">删除</el-button>
              <el-button size="small" type="primary" @click="bindTemplate">绑定到此种族</el-button>
            </div>
          </div>
          <el-row :gutter="14">
            <el-col :span="8">
              <el-form-item label="名称"><el-input v-model="form.name" size="small" maxlength="100" /></el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="代号"><el-input v-model="form.code" size="small" maxlength="64" /></el-form-item>
            </el-col>
            <el-col :span="5">
              <el-form-item label="画布宽"><el-input-number v-model="form.canvasWidth" size="small" :min="64" :max="2048" controls-position="right" /></el-form-item>
            </el-col>
            <el-col :span="5">
              <el-form-item label="画布高"><el-input-number v-model="form.canvasHeight" size="small" :min="64" :max="2048" controls-position="right" /></el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="锚点X"><el-input-number v-model="form.anchorX" size="small" :min="0" :max="2048" controls-position="right" /></el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="锚点Y"><el-input-number v-model="form.anchorY" size="small" :min="0" :max="2048" controls-position="right" /></el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="背景色">
                <div class="ptd-color-row">
                  <el-color-picker v-model="form.backgroundColor" size="small" />
                  <el-button size="small" link @click="form.backgroundColor = null">透明</el-button>
                </div>
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="排序"><el-input-number v-model="form.sortOrder" size="small" :min="0" controls-position="right" /></el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="说明"><el-input v-model="form.description" size="small" maxlength="500" placeholder="这套模板适用的种族形象风格" /></el-form-item>
            </el-col>
          </el-row>
        </div>

        <div class="ptd-block">
          <div class="ptd-block-title">
            <span>部件库</span>
            <div class="ptd-tabs">
              <button :class="{ on: partTab === 'HEAD' }" @click="switchTab('HEAD')">头部</button>
              <button :class="{ on: partTab === 'BODY' }" @click="switchTab('BODY')">身体服饰</button>
            </div>
          </div>
          <div class="ptd-parts-body">
            <div class="ptd-part-grid">
              <button
                v-for="p in tabParts"
                :key="p.id"
                :class="['ptd-part-card', { on: partForm?.id === p.id }]"
                @click="editPart(p)"
              >
                <img :src="p.imageUrl" :alt="p.name" />
                <span>{{ p.name }}</span>
                <small>{{ partGenderLabel(p.gender) }}<i v-if="p.enabled === false"> · 停用</i></small>
              </button>
              <button class="ptd-part-card ptd-add" @click="newPart">
                <span class="ptd-add-sign">＋</span>
                <span>添加{{ partTab === 'HEAD' ? '头部' : '身体服饰' }}</span>
              </button>
            </div>
            <div v-if="partForm" class="ptd-part-form">
              <div class="ptd-part-form-head">
                <span>{{ partForm.id ? '编辑部件' : '新建部件' }}</span>
                <el-button size="small" type="danger" link v-if="partForm.id" @click="removePart">删除部件</el-button>
              </div>
              <el-form-item label="名称"><el-input v-model="partForm.name" size="small" maxlength="100" /></el-form-item>
              <el-form-item label="代号"><el-input v-model="partForm.code" size="small" maxlength="64" placeholder="留空自动生成" /></el-form-item>
              <el-form-item label="适用性别">
                <el-select v-model="partForm.gender" size="small" style="width:100%">
                  <el-option v-for="g in PART_GENDERS" :key="g.value" :label="g.label" :value="g.value" />
                </el-select>
              </el-form-item>
              <el-row :gutter="10">
                <el-col :span="12"><el-form-item label="锚点X"><el-input-number v-model="partForm.anchorX" size="small" controls-position="right" /></el-form-item></el-col>
                <el-col :span="12"><el-form-item label="锚点Y"><el-input-number v-model="partForm.anchorY" size="small" controls-position="right" /></el-form-item></el-col>
                <el-col :span="12"><el-form-item label="偏移X"><el-input-number v-model="partForm.offsetX" size="small" controls-position="right" /></el-form-item></el-col>
                <el-col :span="12"><el-form-item label="偏移Y"><el-input-number v-model="partForm.offsetY" size="small" controls-position="right" /></el-form-item></el-col>
                <el-col :span="12"><el-form-item label="缩放"><el-input-number v-model="partForm.scale" size="small" :min="0.1" :max="5" :step="0.05" controls-position="right" /></el-form-item></el-col>
                <el-col :span="12"><el-form-item label="排序"><el-input-number v-model="partForm.sortOrder" size="small" :min="0" controls-position="right" /></el-form-item></el-col>
              </el-row>
              <el-form-item label="启用"><el-switch v-model="partForm.enabled" /></el-form-item>
              <el-form-item label="素材">
                <div class="ptd-upload">
                  <el-upload
                    :show-file-list="false"
                    :auto-upload="true"
                    accept=".png,image/png"
                    :http-request="handleUpload"
                  >
                    <el-button size="small" :loading="uploading">上传 PNG</el-button>
                  </el-upload>
                  <span v-if="partForm.imageUrl" class="ptd-url">{{ partForm.imageUrl }}</span>
                  <span v-else class="ptd-hint">透明底 PNG，不超过 2MB</span>
                </div>
              </el-form-item>
              <div v-if="partForm.imageUrl" class="ptd-preview"><img :src="partForm.imageUrl" alt="部件预览" /></div>
              <el-button size="small" type="primary" :disabled="!partForm.imageUrl" @click="savePart">保存部件</el-button>
            </div>
          </div>
        </div>
      </section>

      <el-empty v-else description="请选择或新建一套模板" class="ptd-empty" />
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listPortraitTemplates, createPortraitTemplate, updatePortraitTemplate, deletePortraitTemplate,
  listPortraitParts, createPortraitPart, updatePortraitPart, deletePortraitPart, uploadPortraitImage
} from '../api/portrait'
import { PART_GENDERS, partGenderLabel } from '../utils/portrait'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  race: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue', 'bound', 'changed'])

const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)
const templates = ref([])
const selectedId = ref(null)
const form = ref(null)
const parts = ref([])
const partTab = ref('HEAD')
const partForm = ref(null)

const tabParts = computed(() => parts.value.filter((p) => p.partType === partTab.value))

function clone (value) {
  return value ? JSON.parse(JSON.stringify(value)) : null
}

function selectTemplate (id) {
  selectedId.value = id
  const t = templates.value.find((x) => x.id === id)
  form.value = clone(t)
  partForm.value = null
  loadParts()
}

async function loadTemplates (preferredId) {
  loading.value = true
  try {
    templates.value = await listPortraitTemplates()
    const target = preferredId
      || (props.race?.portraitTemplateId && templates.value.some((t) => t.id === props.race.portraitTemplateId)
        ? props.race.portraitTemplateId : null)
      || selectedId.value
      || templates.value[0]?.id
    if (target && templates.value.some((t) => t.id === target)) selectTemplate(target)
    else { form.value = null; parts.value = [] }
  } catch (e) { ElMessage.error('加载模板失败：' + e.message) } finally { loading.value = false }
}

async function loadParts () {
  if (!selectedId.value) { parts.value = []; return }
  try { parts.value = await listPortraitParts(selectedId.value) } catch (e) { ElMessage.error(e.message) }
}

async function createTemplate () {
  try {
    const created = await createPortraitTemplate({
      name: '未命名形象模板', description: '', canvasWidth: 512, canvasHeight: 512,
      anchorX: 256, anchorY: 220, backgroundColor: null, sortOrder: templates.value.length
    })
    await loadTemplates(created.id)
    emit('changed')
    ElMessage.success('模板已创建')
  } catch (e) { ElMessage.error('创建失败：' + e.message) }
}

async function saveTemplate () {
  if (!form.value) return
  saving.value = true
  try {
    await updatePortraitTemplate(form.value.id, form.value)
    await loadTemplates(form.value.id)
    emit('changed')
    ElMessage.success('模板已保存')
  } catch (e) { ElMessage.error('保存失败：' + e.message) } finally { saving.value = false }
}

async function removeTemplate () {
  if (!form.value) return
  try {
    await ElMessageBox.confirm(`删除模板「${form.value.name}」？其部件与角色对该模板的引用会一并清除。`, '删除确认', { type: 'warning' })
    await deletePortraitTemplate(form.value.id)
    selectedId.value = null
    await loadTemplates()
    emit('changed')
    ElMessage.success('模板已删除')
  } catch (e) { if (e !== 'cancel' && e !== 'close') ElMessage.error(e.message) }
}

function bindTemplate () {
  if (!selectedId.value) return
  emit('bound', selectedId.value)
  emit('update:modelValue', false)
}

function switchTab (type) {
  partTab.value = type
  partForm.value = null
}

function newPart () {
  partForm.value = {
    partType: partTab.value, name: '', code: '', imageUrl: '', gender: 'ANY',
    anchorX: form.value?.anchorX ?? 256, anchorY: form.value?.anchorY ?? 220,
    offsetX: 0, offsetY: 0, scale: 1, sortOrder: parts.value.length, enabled: true
  }
}

function editPart (part) {
  partTab.value = part.partType
  partForm.value = clone(part)
}

async function handleUpload ({ file }) {
  if (!file.name.toLowerCase().endsWith('.png')) { ElMessage.error('仅支持 PNG 图片'); return }
  uploading.value = true
  try {
    const result = await uploadPortraitImage(file)
    partForm.value.imageUrl = result.url
    const image = new Image()
    image.onload = () => {
      if (!partForm.value) return
      partForm.value.anchorX = Math.round(image.naturalWidth / 2)
      partForm.value.anchorY = Math.round(image.naturalHeight / 2)
    }
    image.src = result.url
    ElMessage.success('素材已上传')
  } catch (e) { ElMessage.error('上传失败：' + e.message) } finally { uploading.value = false }
}

async function savePart () {
  if (!partForm.value) return
  try {
    const saved = partForm.value.id
      ? await updatePortraitPart(partForm.value.id, partForm.value)
      : await createPortraitPart(selectedId.value, partForm.value)
    await loadParts()
    partForm.value = clone(saved)
    ElMessage.success('部件已保存')
  } catch (e) { ElMessage.error('保存失败：' + e.message) }
}

async function removePart () {
  if (!partForm.value?.id) return
  try {
    await ElMessageBox.confirm(`删除部件「${partForm.value.name}」？`, '删除确认', { type: 'warning' })
    await deletePortraitPart(partForm.value.id)
    partForm.value = null
    await loadParts()
    ElMessage.success('部件已删除')
  } catch (e) { if (e !== 'cancel' && e !== 'close') ElMessage.error(e.message) }
}

watch(() => props.modelValue, (visible) => { if (visible) loadTemplates() })
</script>

<style scoped>
.ptd-layout { display: grid; grid-template-columns: 210px 1fr; gap: 16px; min-height: 520px; }
.ptd-sidebar { border: 1px solid var(--border); border-radius: 12px; padding: 12px; display: flex; flex-direction: column; }
.ptd-sidebar-head { display: flex; align-items: center; justify-content: space-between; font-size: 13px; font-weight: 500; margin-bottom: 10px; }
.ptd-template-list { display: flex; flex-direction: column; gap: 6px; overflow: auto; max-height: 540px; }
.ptd-template-item { display: flex; flex-direction: column; gap: 2px; text-align: left; padding: 9px 10px; border: 1px solid var(--border); border-radius: 8px; background: var(--card); color: var(--foreground); cursor: pointer; font-size: 13px; }
.ptd-template-item.on { border-color: var(--status-info); background: var(--status-info-surface); }
.ptd-template-item small { color: var(--muted-foreground); font-size: 11px; }
.ptd-hint { font-size: 12px; color: var(--muted-foreground); line-height: 1.5; }
.ptd-editor { display: flex; flex-direction: column; gap: 14px; min-width: 0; }
.ptd-block { border: 1px solid var(--border); border-radius: 12px; padding: 14px; }
.ptd-block-title { display: flex; align-items: center; justify-content: space-between; font-size: 14px; font-weight: 500; margin-bottom: 12px; }
.ptd-actions, .ptd-tabs { display: flex; gap: 8px; }
.ptd-tabs button { border: 1px solid var(--border); background: var(--card); color: var(--foreground); border-radius: 6px; padding: 4px 12px; font-size: 12px; cursor: pointer; }
.ptd-tabs button.on { border-color: var(--status-info); background: var(--status-info-surface); }
.ptd-color-row { display: flex; align-items: center; gap: 8px; }
.ptd-parts-body { display: grid; grid-template-columns: 1fr 300px; gap: 14px; }
.ptd-part-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(88px, 1fr)); gap: 10px; align-content: start; }
.ptd-part-card { display: flex; flex-direction: column; align-items: center; gap: 4px; padding: 8px; border: 1px solid var(--border); border-radius: 8px; background: var(--card); color: var(--foreground); cursor: pointer; font-size: 12px; }
.ptd-part-card.on { border-color: var(--status-info); background: var(--status-info-surface); }
.ptd-part-card img { width: 64px; height: 64px; object-fit: contain; }
.ptd-part-card small { color: var(--muted-foreground); font-size: 11px; }
.ptd-add { justify-content: center; min-height: 104px; }
.ptd-add-sign { font-size: 22px; color: var(--muted-foreground); }
.ptd-part-form { border: 1px solid var(--border); border-radius: 10px; padding: 12px; background: var(--muted); }
.ptd-part-form-head { display: flex; justify-content: space-between; align-items: center; font-size: 13px; font-weight: 500; margin-bottom: 8px; }
.ptd-upload { display: flex; flex-direction: column; gap: 4px; }
.ptd-url { font-size: 11px; color: var(--muted-foreground); word-break: break-all; }
.ptd-preview { margin: 6px 0 10px; border: 1px solid var(--border); border-radius: 8px; background: var(--card); height: 120px; display: flex; align-items: center; justify-content: center; }
.ptd-preview img { max-width: 100%; max-height: 100%; object-fit: contain; }
.ptd-empty { min-height: 300px; }
</style>
