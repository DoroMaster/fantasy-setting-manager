<template>
  <div :class="embedded ? 'unit-skill-embedded' : 'app-shell unit-skill-shell'">
    <header v-if="!embedded" class="topbar">
      <div class="brand">
        <span class="brand-sigil">✦</span>
        <div>
          <h1>单位技能</h1>
          <p>FANTASY CODEX · 单位技能志</p>
        </div>
      </div>
      <div class="topbar-meta">全局技能库 · 操典 / 图纸 / 单位共用 · 改动自动保存</div>
    </header>

    <main class="unit-body unit-skill-body">
      <aside class="sidebar unit-sidebar">
        <div class="panel-head">
          <h2>单位技能</h2>
          <el-button type="primary" size="small" :icon="Plus" :loading="creator.creating.value" @click="creator.create()">新建技能</el-button>
        </div>
        <div class="list-search">
          <el-input v-model="search" placeholder="搜索技能名称或说明" clearable size="small" :prefix-icon="Search" />
        </div>
        <div class="faction-list">
          <div v-for="skill in filteredSkills" :key="skill.id" class="faction-item us-node"
               :class="{ active: form && Number(form.id) === Number(skill.id) }" @click="selectSkill(skill)">
            <span class="us-dot" :style="{ background: skill.color || '#8b5cf6' }"></span>
            <div class="us-body">
              <div class="item-title">{{ skill.name }}</div>
            </div>
            <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDelete(skill)" />
          </div>
          <el-empty v-if="!filteredSkills.length && !loading" :description="search ? '没有匹配的技能' : '暂无单位技能'" />
        </div>
      </aside>

      <section class="editor" v-loading="loading">
        <template v-if="form">
          <div class="editor-head">
            <div>
              <h2>编辑单位技能</h2>
              <p>ID #{{ form.id }} · 修改后自动保存</p>
            </div>
            <div class="head-actions">
              <el-button @click="reset">还原</el-button>
              <span class="autosave-state" :class="auto.status.value"><i></i>{{ autosaveText(auto.status.value) }}</span>
            </div>
          </div>

          <div class="section-card">
            <div class="section-title"><span class="section-icon">✦</span> 技能设定</div>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="技能名称">
                  <el-input v-model="form.name" maxlength="50" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="稳定代码">
                  <el-input v-model="form.code" maxlength="64" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="技能色值">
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
                  <el-input v-model="form.description" type="textarea" :rows="3" resize="none"
                            placeholder="解释该技能名称的含义与内容……" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
            </el-row>
            <p class="hint-text">技能可供训练操典的可用技能、单位图纸的固有技能、全局单位与阵营单位多选引用；删除技能会同步移除各处的引用。</p>
          </div>
        </template>
        <el-empty v-else description="从左侧选择技能，或点击「新建技能」" />
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Plus, Search } from '@element-plus/icons-vue'
import { listUnitSkills, createUnitSkill, updateUnitSkill, deleteUnitSkill } from '../api/unitSkill'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'

defineProps({ embedded: { type: Boolean, default: false } })

const loading = ref(false)
const search = ref('')
const skills = ref([])
const form = ref(null)

const autosaveText = (status) => AUTOSAVE_STATUS_TEXT[status] || ''
const filteredSkills = computed(() => {
  const q = search.value.trim().toLowerCase()
  if (!q) return skills.value
  return skills.value.filter((s) =>
    (s.name || '').toLowerCase().includes(q) || (s.description || '').toLowerCase().includes(q))
})

function toForm(skill) {
  return {
    id: skill.id,
    code: skill.code || '',
    name: skill.name,
    description: skill.description || '',
    color: skill.color || '#8b5cf6',
    sortOrder: skill.sortOrder ?? 0
  }
}

const auto = createAutoSaver({
  label: '单位技能',
  read: () => form.value,
  validate: (v) => {
    if (!v?.id) return '请先创建技能'
    if (!v.name || !v.name.trim()) return '技能名称不能为空'
    return true
  },
  build: (v) => ({ ...v }),
  save: (payload) => updateUnitSkill(payload.id, payload),
  onSaved: async (saved) => {
    await refresh()
    selectById(saved.id)
  },
  restore: (snapshot) => { if (form.value?.id) form.value = { ...snapshot } }
})

const creator = createAutoCreator({
  label: '单位技能',
  create: () => createUnitSkill({ name: '未命名技能', description: '', color: '#8b5cf6' }),
  onCreated: async (created) => {
    await refresh()
    selectById(created.id)
  }
})

function selectSkill(skill) {
  form.value = toForm(skill)
  auto.reset()
}

function selectById(id) {
  const found = skills.value.find((s) => Number(s.id) === Number(id))
  if (found) selectSkill(found)
}

function reset() {
  if (form.value?.id) selectById(form.value.id)
}

async function handleDelete(skill) {
  try {
    await ElMessageBox.confirm(`确定删除技能「${skill.name}」吗？操典 / 图纸 / 单位上的引用会一并移除。`, '删除单位技能', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await deleteUnitSkill(skill.id)
  ElMessage.success('技能已删除')
  if (form.value && Number(form.value.id) === Number(skill.id)) form.value = null
  await refresh()
}

async function refresh() {
  skills.value = await listUnitSkills()
}

onMounted(async () => {
  loading.value = true
  try {
    await refresh()
    if (skills.value.length) selectSkill(skills.value[0])
  } catch (e) {
    ElMessage.error('加载单位技能失败：' + e.message)
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.unit-skill-embedded { flex: 1; min-width: 0; min-height: 0; display: flex; }
.unit-skill-body {
  flex: 1; min-width: 0; min-height: 0; display: flex; gap: 20px;
  padding: 20px 28px 26px;
}
.unit-skill-body .unit-sidebar {
  width: 280px; border: 1px solid var(--border); border-radius: 12px;
  overflow: hidden; background: rgba(22, 26, 46, 0.7);
}
.unit-skill-body .faction-list { padding: 6px 8px; }
.unit-skill-body .faction-item { padding: 7px 10px; margin-bottom: 4px; border-radius: 8px; }
.unit-skill-body .item-title { font-size: 13px; margin-bottom: 0; line-height: 18px; }
.unit-skill-body .editor { flex: 1; min-width: 0; padding: 0 4px; }
.unit-skill-body .panel-head { padding: 14px 14px 10px; }
.unit-skill-body .list-search { padding: 10px 10px 6px; }
.hint-text { font-size: 11px; line-height: 1.5; color: var(--muted); margin: 8px 0 0; }
.us-node { display: flex; align-items: center; gap: 8px; }
.us-dot { flex-shrink: 0; width: 10px; height: 10px; border-radius: 50%; box-shadow: 0 0 6px currentColor; }
.us-body { flex: 1; min-width: 0; }
@media (max-width: 1100px) {
  .unit-skill-body { padding: 14px 16px 20px; gap: 12px; }
}
</style>
