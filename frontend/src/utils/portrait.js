// 角色形象模块常量，与后端 common/CharacterGender、PortraitPartType、PortraitGender 同构

export const CHARACTER_GENDERS = [
  { value: 'MALE', label: '男性' },
  { value: 'FEMALE', label: '女性' },
  { value: 'UNDEFINED', label: '未定' }
]

export const PART_TYPES = [
  { value: 'HEAD', label: '头部' },
  { value: 'BODY', label: '身体服饰' }
]

export const UNIVERSAL_LIBRARIES = [
  { value: 'BACKGROUND', label: '背景' },
  { value: 'ACCESSORY', label: '通用配件' }
]

// 默认 Z 层：数值越小越靠底层
export const DEFAULT_Z_INDEX = { BACKGROUND: 0, BODY: 10, ACCESSORY: 20, HEAD: 30 }

export const PART_GENDERS = [
  { value: 'ANY', label: '通用' },
  { value: 'MALE', label: '男性' },
  { value: 'FEMALE', label: '女性' },
  { value: 'HERMAPHRODITE', label: '双性别' }
]

export const GENDER_LIMITS = [
  { value: 'BOTH', label: '男女两性' },
  { value: 'MALE_ONLY', label: '只有男性' },
  { value: 'FEMALE_ONLY', label: '只有女性' },
  { value: 'HERMAPHRODITE', label: '双性别' },
  { value: 'NONE', label: '无性别' }
]

export const characterGenderLabel = (code) => CHARACTER_GENDERS.find((g) => g.value === code)?.label || '未定'
export const partGenderLabel = (code) => PART_GENDERS.find((g) => g.value === code)?.label || '通用'
export const partTypeLabel = (code) => [...PART_TYPES, ...UNIVERSAL_LIBRARIES].find((t) => t.value === code)?.label || code
export const universalLibraryLabel = (code) => UNIVERSAL_LIBRARIES.find((t) => t.value === code)?.label || code
export const genderLimitLabel = (code) => GENDER_LIMITS.find((g) => g.value === code)?.label || '男女两性'

// 前端二次校验：与后端 PortraitGender.allowed 同构
export function partAllowed (partGender, genderLimit, characterGender) {
  const pg = partGender || 'ANY'
  const limit = genderLimit || 'BOTH'
  if (limit === 'BOTH') {
    if (characterGender === 'MALE') return ['ANY', 'MALE', 'HERMAPHRODITE'].includes(pg)
    if (characterGender === 'FEMALE') return ['ANY', 'FEMALE', 'HERMAPHRODITE'].includes(pg)
    return true
  }
  if (limit === 'MALE_ONLY') return ['ANY', 'MALE'].includes(pg)
  if (limit === 'FEMALE_ONLY') return ['ANY', 'FEMALE'].includes(pg)
  if (limit === 'NONE') return ['ANY', 'HERMAPHRODITE'].includes(pg)
  return true
}
