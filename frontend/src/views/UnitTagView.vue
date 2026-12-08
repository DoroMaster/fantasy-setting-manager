<template>
  <div :class="embedded ? 'unit-tag-embedded' : 'app-shell unit-tag-shell'">
    <header v-if="!embedded" class="topbar">
      <div class="brand">
        <span class="brand-sigil">◆</span>
        <div>
          <h1>单位标签</h1>
          <p>FANTASY CODEX · 单位标签志</p>
        </div>
      </div>
      <div class="topbar-meta">全局标签库 · 操典 / 图纸 / 单位共用 · 改动自动保存</div>
    </header>

    <main class="unit-body unit-tag-body">
      <aside class="sidebar unit-sidebar">
        <div class="panel-head">
          <h2>单位标签</h2>
          <el-button type="primary" size="small" :icon="Plus" :loading="creator.creating.value" @click="creator.create()">新建标签</el-button>
        </div>
        <div class="list-search">
          <el-input v-model="search" placeholder="搜索标签名称或说明" clearable size="small" :prefix-icon="Search" />
        </div>
        <div class="faction-list">
          <div
            v-for="tag in filteredTags"
            :key="tag.id"
            class="faction-item ut-node"
            :class="{ active: form && Number(form.id) === Number(tag.id) }"
            @click="selectTag(tag)"
          >
            <span class="ut-dot" :style="{ background: tag.color || '#d8b45a' }"></span>
            <div class="ut-body">
              <div class="item-title">{{ tag.name }}</div>
            </div>
            <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDelete(tag)" />
          </div>
          <el-empty v-if="!filteredTags.length && !loading" :description="search ? '没有匹配的标签' : '暂无单位标签'" />
        </div>
      </aside>

      <section class="editor" v-loading="loading">
        <template v-if="form">
          <div class="editor-head">
            <div>
              <h2>编辑单位标签</h2>
              <p>ID #{{ form.id }} · 修改后自动保存</p>
            </div>
            <div class="head-actions">
              <el-button @click="reset">还原</el-button>
              <span class="autosave-state" :class="auto.status.value"><i></i>{{ autosaveText(auto.status.value) }}</span>
            </div>
          </div>

          <div class="section-card">
            <div class="section-title"><span class="section-icon">◆</span> 标签设定</div>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="标签名称">
                  <el-input v-model="form.name" maxlength="50" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="稳定代码">
                  <el-input v-model="form.code" maxlength="64" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="标签色值">
                  <el-color-picker v-model="form.color" @change="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="展示顺序">
                  <el-input-number v-model="form.sortOrder" :min="0" :max="9999" size="small" @change="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="说明（解释这项名称的含义与内容）">
                  <el-input
                    v-model="form.description"
                    type="textarea"
                    :rows="3"
                    resize="none"
                    placeholder="解释该标签名称的含义与内容……"
                    @blur="auto.commit()"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <p class="hint-text">标签可供训练操典、单位图纸与单位多选引用；操典单位与制造单位会自动继承来源标签，继承项不可手动移除。</p>
          </div>
        </template>
        <el-empty v-else description="从左侧选择标签，或点击「新建标签」" />
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Plus, Search } from '@element-plus/icons-vue'
import {
  listUnitTags, createUnitTag, updateUnitTag, deleteUnitTag
} from '../api/unitTag'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'

defineProps({
  embedded: { type: Boolean, default: false }
})

const loading = ref(false)
const search = ref('')
const tags = ref([])
const form = ref(null)

const autosaveText = (status) => AUTOSAVE_STATUS_TEXT[status] || ''
const filteredTags = computed(() => {
  const q = search.value.trim().toLowerCase()
  if (!q) return tags.value
  return tags.value.filter((t) =>
    (t.name || '').toLowerCase().includes(q) || (t.description || '').toLowerCase().includes(q))
})

function toForm(tag) {
  return {
    id: tag.id,
    code: tag.code || '',
    name: tag.name,
    description: tag.description || '',
    color: tag.color || '#d8b45a',
    sortOrder: tag.sortOrder ?? 0
  }
}

const auto = createAutoSaver({
  label: '单位标签',
  read: () => form.value,
  validate: (v) => {
    if (!v?.id) return '请先创建标签'
    if (!v.name || !v.name.trim()) return '标签名称不能为空'
    return true
  },
  build: (v) => ({ ...v }),
  save: (payload) => updateUnitTag(payload.id, payload),
  onSaved: async (saved) => {
    await refresh()
    selectById(saved.id)
  },
  restore: (snapshot) => { if (form.value?.id) form.value = { ...snapshot } }
})

const creator = createAutoCreator({
  label: '单位标签',
  create: () => createUnitTag({ name: '未命名标签', description: '', color: '#d8b45a' }),
  onCreated: async (created) => {
    await refresh()
    selectById(created.id)
  }
})

function selectTag(tag) {
  form.value = toForm(tag)
  auto.reset()
}

function selectById(id) {
  const found = tags.value.find((t) => Number(t.id) === Number(id))
  if (found) selectTag(found)
}

function reset() {
  if (form.value?.id) selectById(form.value.id)
}

async function handleDelete(tag) {
  try {
    await ElMessageBox.confirm(`确定删除标签「${tag.name}」吗？相关操典 / 图纸 / 单位上的引用会一并移除。`, '删除单位标签', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await deleteUnitTag(tag.id)
  ElMessage.success('标签已删除')
  if (form.value && Number(form.value.id) === Number(tag.id)) form.value = null
  await refresh()
}

async function refresh() {
  tags.value = await listUnitTags()
}

onMounted(async () => {
  loading.value = true
  try {
    await refresh()
    if (tags.value.length) selectTag(tags.value[0])
  } catch (e) {
    ElMessage.error('加载单位标签失败：' + e.message)
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.unit-tag-embedded {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
}

.unit-tag-body {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  gap: 20px;
  padding: 20px 28px 26px;
}

.unit-tag-body .unit-sidebar {
  width: 280px;
  border: 1px solid var(--border);
  border-radius: 12px;
  overflow: hidden;
  background: rgba(22, 26, 46, 0.7);
}

.unit-tag-body .faction-list { padding: 6px 8px; }
.unit-tag-body .faction-item { padding: 7px 10px; margin-bottom: 4px; border-radius: 8px; }
.unit-tag-body .item-title { font-size: 13px; margin-bottom: 0; line-height: 18px; }
.unit-tag-body .editor { flex: 1; min-width: 0; padding: 0 4px; }
.unit-tag-body .panel-head { padding: 14px 14px 10px; }
.unit-tag-body .list-search { padding: 10px 10px 6px; }

.hint-text {
  font-size: 11px;
  line-height: 1.5;
  color: var(--muted);
  margin: 8px 0 0;
}

.ut-node {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ut-dot {
  flex-shrink: 0;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  box-shadow: 0 0 6px currentColor;
}

.ut-body {
  flex: 1;
  min-width: 0;
}

@media (max-width: 1100px) {
  .unit-tag-body { padding: 14px 16px 20px; gap: 12px; }
}
</style>
