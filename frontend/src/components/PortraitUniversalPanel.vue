<template>
  <div v-loading="loading" class="pup-layout">
    <div class="pup-head">
      <div>
        <h2>通用部件库</h2>
        <p>跨模板共享的素材：背景铺满画布，配件按锚点叠加。所有部件均可通过 Z 层控制遮挡关系。</p>
      </div>
      <span class="pup-meta">{{ backgrounds.length }} 个背景 · {{ accessories.length }} 个配件</span>
    </div>

    <div class="pup-tabs">
      <button :class="{ on: library === 'BACKGROUND' }" @click="switchLibrary('BACKGROUND')">背景</button>
      <button :class="{ on: library === 'ACCESSORY' }" @click="switchLibrary('ACCESSORY')">通用配件</button>
    </div>

    <div class="pup-grid">
      <button
        v-for="p in currentParts"
        :key="p.id"
        :class="['pup-card', { on: partForm?.id === p.id }]"
        @click="editPart(p)"
      >
        <img :src="p.imageUrl" :alt="p.name" />
        <span>{{ p.name }}</span>
        <small>{{ partGenderLabel(p.gender) }} · Z{{ p.zIndex ?? 0 }}<i v-if="p.enabled === false"> · 停用</i></small>
      </button>
      <button class="pup-card pup-add" @click="newPart">
        <span class="pup-add-sign">＋</span>
        <span>添加{{ library === 'BACKGROUND' ? '背景' : '配件' }}</span>
      </button>
    </div>
    <div v-if="!currentParts.length" class="pup-hint">当前库暂无部件，点击「添加」创建。</div>

    <el-dialog
      v-model="dialogVisible"
      :title="partForm?.id ? '编辑通用部件' : '新建通用部件'"
      width="960px"
      top="4vh"
      class="pup-dialog"
      @closed="partForm = null"
    >
      <div v-if="partForm" class="pup-dialog-body">
        <div class="pup-fields">
          <el-form-item label="名称"><el-input v-model="partForm.name" size="small" maxlength="100" /></el-form-item>
          <el-form-item label="代号"><el-input v-model="partForm.code" size="small" maxlength="64" placeholder="留空自动生成" /></el-form-item>
          <el-form-item label="说明"><el-input v-model="partForm.description" size="small" type="textarea" :rows="2" maxlength="500" /></el-form-item>
          <el-form-item label="适用性别">
            <el-select v-model="partForm.gender" size="small" style="width:100%">
              <el-option v-for="g in PART_GENDERS" :key="g.value" :label="g.label" :value="g.value" />
            </el-select>
          </el-form-item>
          <el-row :gutter="10">
            <el-col :span="12"><el-form-item label="Z 层"><el-input-number v-model="partForm.zIndex" size="small" :min="-1000" :max="1000" controls-position="right" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="排序"><el-input-number v-model="partForm.sortOrder" size="small" :min="0" controls-position="right" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="锚点X"><el-input-number v-model="partForm.anchorX" size="small" controls-position="right" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="锚点Y"><el-input-number v-model="partForm.anchorY" size="small" controls-position="right" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="偏移X"><el-input-number v-model="partForm.offsetX" size="small" controls-position="right" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="偏移Y"><el-input-number v-model="partForm.offsetY" size="small" controls-position="right" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="缩放"><el-input-number v-model="partForm.scale" size="small" :min="0.01" :max="20" :step="0.05" controls-position="right" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="横拉倍率"><el-input-number v-model="partForm.scaleX" size="small" :min="0.05" :max="20" :step="0.05" controls-position="right" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="纵拉倍率"><el-input-number v-model="partForm.scaleY" size="small" :min="0.05" :max="20" :step="0.05" controls-position="right" /></el-form-item></el-col>
          </el-row>
          <el-form-item label="启用"><el-switch v-model="partForm.enabled" /></el-form-item>
          <el-form-item label="素材">
            <div class="pup-upload">
              <el-upload :show-file-list="false" :auto-upload="true" accept=".png,image/png" :http-request="handleUpload">
                <el-button size="small" :loading="uploading">上传 PNG</el-button>
              </el-upload>
              <span v-if="partForm.imageUrl" class="pup-url">{{ partForm.imageUrl }}</span>
              <span v-else class="pup-hint">PNG 图片，不超过 2MB</span>
            </div>
          </el-form-item>
        </div>
        <div class="pup-preview">
          <div v-if="partForm.imageUrl" class="pup-preview-img"><img :src="partForm.imageUrl" alt="部件预览" /></div>
          <p class="pup-hint">背景以画布中心铺放，配件以锚点定位；Z 层数值越小越靠底层。</p>
        </div>
      </div>
      <template #footer>
        <div class="pup-footer">
          <el-button v-if="partForm?.id" size="small" type="danger" plain :loading="removing" @click="removePart">删除部件</el-button>
          <div>
            <el-button size="small" @click="dialogVisible = false">取消</el-button>
            <el-button size="small" type="primary" :disabled="!partForm?.imageUrl" :loading="saving" @click="savePart">保存部件</el-button>
          </div>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listUniversalParts, createUniversalPart, updateUniversalPart, deleteUniversalPart, uploadPortraitImage
} from '../api/portrait'
import { PART_GENDERS, partGenderLabel, DEFAULT_Z_INDEX } from '../utils/portrait'

const loading = ref(false)
const saving = ref(false)
const removing = ref(false)
const uploading = ref(false)
const parts = ref([])
const library = ref('BACKGROUND')
const partForm = ref(null)
const dialogVisible = ref(false)

const backgrounds = computed(() => parts.value.filter((p) => p.library === 'BACKGROUND'))
const accessories = computed(() => parts.value.filter((p) => p.library === 'ACCESSORY'))
const currentParts = computed(() => parts.value.filter((p) => p.library === library.value)
  .slice().sort((a, b) => (a.zIndex ?? 0) - (b.zIndex ?? 0) || (a.sortOrder ?? 0) - (b.sortOrder ?? 0) || a.id - b.id))

function clone (value) { return value ? JSON.parse(JSON.stringify(value)) : null }

async function loadParts () {
  loading.value = true
  try { parts.value = await listUniversalParts() } catch (e) { ElMessage.error('加载通用部件失败：' + e.message) } finally { loading.value = false }
}

function switchLibrary (value) {
  library.value = value
  partForm.value = null
  dialogVisible.value = false
}

function newPart () {
  partForm.value = {
    library: library.value, name: '', code: '', description: '', imageUrl: '', gender: 'ANY',
    anchorX: 320, anchorY: 480, offsetX: 0, offsetY: 0,
    scale: 1, scaleX: 1, scaleY: 1,
    zIndex: DEFAULT_Z_INDEX[library.value] ?? 0, sortOrder: currentParts.value.length, enabled: true
  }
  dialogVisible.value = true
}

function editPart (part) {
  partForm.value = clone(part)
  library.value = part.library
  dialogVisible.value = true
}

async function handleUpload ({ file }) {
  if (!file.name.toLowerCase().endsWith('.png')) { ElMessage.error('仅支持 PNG 图片'); return }
  uploading.value = true
  try {
    const result = await uploadPortraitImage(file)
    partForm.value.imageUrl = result.url
    ElMessage.success('素材已上传')
  } catch (e) { ElMessage.error('上传失败：' + e.message) } finally { uploading.value = false }
}

async function savePart () {
  if (!partForm.value) return
  saving.value = true
  try {
    if (partForm.value.id) await updateUniversalPart(partForm.value.id, partForm.value)
    else await createUniversalPart(partForm.value)
    dialogVisible.value = false
    await loadParts()
    ElMessage.success('通用部件已保存')
  } catch (e) { ElMessage.error('保存失败：' + e.message) } finally { saving.value = false }
}

async function removePart () {
  if (!partForm.value?.id) return
  removing.value = true
  try {
    await ElMessageBox.confirm(`删除通用部件「${partForm.value.name}」？引用它的角色形象会自动解除。`, '删除确认', { type: 'warning' })
    await deleteUniversalPart(partForm.value.id)
    dialogVisible.value = false
    await loadParts()
    ElMessage.success('通用部件已删除')
  } catch (e) { if (e !== 'cancel' && e !== 'close') ElMessage.error(e.message) } finally { removing.value = false }
}

onMounted(loadParts)
</script>

<style scoped>
.pup-layout { display: flex; flex-direction: column; gap: 14px; min-height: 520px; }
.pup-head { display: flex; justify-content: space-between; align-items: flex-start; }
.pup-head h2 { font-size: 18px; margin: 0 0 6px; }
.pup-head p { font-size: 12px; color: var(--muted-foreground); margin: 0; }
.pup-meta { font-size: 12px; color: var(--muted-foreground); }
.pup-tabs, .race-tabs { display: flex; gap: 8px; }
.pup-tabs button { border: 1px solid var(--border); background: var(--card); color: var(--foreground); border-radius: 6px; padding: 6px 16px; font-size: 13px; cursor: pointer; }
.pup-tabs button.on { border-color: var(--status-info); background: var(--status-info-surface); }
.pup-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(120px, 1fr)); gap: 12px; }
.pup-card { display: flex; flex-direction: column; align-items: center; gap: 5px; padding: 10px; border: 1px solid var(--border); border-radius: 10px; background: var(--card); color: var(--foreground); cursor: pointer; font-size: 13px; }
.pup-card.on { border-color: var(--status-info); background: var(--status-info-surface); }
.pup-card img { width: 88px; height: 88px; object-fit: contain; }
.pup-card small { color: var(--muted-foreground); font-size: 11px; }
.pup-add { justify-content: center; min-height: 140px; }
.pup-add-sign { font-size: 26px; color: var(--muted-foreground); }
.pup-hint { font-size: 12px; color: var(--muted-foreground); line-height: 1.6; }
.pup-url { font-size: 11px; color: var(--muted-foreground); word-break: break-all; }
.pup-upload { display: flex; flex-direction: column; gap: 4px; }
.pup-dialog :deep(.el-dialog__body) { padding: 6px 20px; max-height: calc(100vh - 190px); overflow: auto; }
.pup-dialog-body { display: grid; grid-template-columns: 320px 1fr; gap: 18px; }
.pup-preview-img { border: 1px solid var(--border); border-radius: 8px; background: var(--muted); height: 360px; display: flex; align-items: center; justify-content: center; }
.pup-preview-img img { max-width: 100%; max-height: 100%; object-fit: contain; }
.pup-footer { display: flex; align-items: center; justify-content: space-between; }
</style>
