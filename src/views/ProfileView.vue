<template>
  <div class="profile-page">
    <div class="responsive-two">
      <div class="panel-card profile-card">
        <div class="profile-head">
          <img :src="avatarPreviewSrc" alt="avatar" />
          <div>
            <h2>{{ form.name || "未设置昵称" }}</h2>
            <p>{{ form.role || "未设置角色" }} · {{ form.team || "未设置团队" }}</p>
          </div>
        </div>

        <el-alert
          title="当前后端未提供头像文件上传接口，本地选图仅用于预览。若需要持久化头像，请填写可访问的头像 URL。"
          type="info"
          :closable="false"
          class="avatar-tip"
        />

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          status-icon
        >
          <el-form-item label="头像预览" prop="avatar">
            <div class="avatar-editor">
              <div class="avatar-preview-wrap">
                <img :src="avatarPreviewSrc" alt="avatar preview" class="avatar-preview" />
                <input
                  ref="fileInputRef"
                  type="file"
                  accept=".jpg,.jpeg,.png,.webp"
                  class="file-input"
                  @change="handleAvatarFileChange"
                />
              </div>
              <div class="avatar-actions">
                <el-button @click="selectAvatarFile">选择本地图片</el-button>
                <el-button v-if="avatarFile || avatarPreviewUrl" @click="removeLocalAvatarPreview">移除本地预览</el-button>
                <span class="text-secondary avatar-note">
                  支持 JPG、PNG、WebP，大小不超过 2MB
                </span>
              </div>
            </div>
          </el-form-item>

          <el-form-item label="头像 URL" prop="avatar">
            <el-input v-model="form.avatar" placeholder="请输入 http(s) 头像链接" clearable />
          </el-form-item>

          <el-form-item label="昵称" prop="name">
            <el-input v-model="form.name" maxlength="20" show-word-limit />
          </el-form-item>

          <el-form-item label="岗位角色" prop="role">
            <el-input v-model="form.role" maxlength="30" show-word-limit />
          </el-form-item>

          <el-form-item label="所属团队" prop="team">
            <el-input v-model="form.team" maxlength="40" show-word-limit />
          </el-form-item>

          <el-form-item label="个人简介" prop="bio">
            <el-input v-model="form.bio" type="textarea" :rows="4" maxlength="200" show-word-limit />
          </el-form-item>

          <div class="form-actions">
            <el-button
              type="primary"
              :loading="saveLoading"
              :disabled="!isDirty"
              @click="saveProfile"
            >
              保存资料
            </el-button>
            <el-button :disabled="!isDirty || saveLoading" @click="resetChanges">
              恢复已保存内容
            </el-button>
            <span v-if="isDirty" class="text-secondary dirty-tip">你有未保存的修改</span>
          </div>
        </el-form>
      </div>

      <div class="settings-wrap">
        <div class="panel-card settings-card">
          <div class="section-title">
            <div>
              <h3>偏好设置</h3>
              <p class="text-secondary">主题会先在当前页实时预览，保存后再同步为你的全局偏好。</p>
            </div>
          </div>

          <el-form
            ref="settingsFormRef"
            :model="form"
            :rules="rules"
            label-position="top"
            status-icon
          >
            <el-form-item class="setting-field" label="默认模型" prop="defaultModel">
              <el-select v-model="form.defaultModel" placeholder="请选择默认模型">
                <el-option
                  v-for="item in localModels"
                  :key="item"
                  :label="item"
                  :value="item"
                />
              </el-select>
            </el-form-item>

            <el-form-item class="setting-field" label="主题模式" prop="theme">
              <el-radio-group v-model="form.theme">
                <el-radio-button
                  v-for="item in themeOptions"
                  :key="item"
                  :label="item"
                  :value="item"
                >
                  {{ item === "light" ? "浅色" : "深色" }}
                </el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-form>
        </div>

        <div class="panel-card settings-card">
          <div class="section-title">
            <div>
              <h3>本地缓存</h3>
              <p class="text-secondary">清除后将退出当前账号，但不会删除后端资料数据。</p>
            </div>
          </div>
          <el-button type="danger" plain @click="clearCache">清理本地缓存</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import {
  computed,
  onBeforeUnmount,
  onMounted,
  reactive,
  ref,
  watch,
} from "vue"
import { onBeforeRouteLeave, useRouter } from "vue-router"
import { ElMessage, ElMessageBox } from "element-plus"
import { getModelsApi } from "@/api/chat"
import { useAuthStore } from "@/stores/auth"
import { useAppStore } from "@/stores/app"
import {
  PROFILE_BIO_MAX,
  PROFILE_NAME_MAX,
  PROFILE_NAME_MIN,
  PROFILE_THEME_OPTIONS,
  hasProfileChanges,
  isValidHttpUrl,
  isValidTheme,
  normalizeProfileForm,
  validateAvatarFile,
} from "@/utils/profile"

const router = useRouter()
const authStore = useAuthStore()
const appStore = useAppStore()

const formRef = ref(null)
const settingsFormRef = ref(null)
const fileInputRef = ref(null)
const localModels = ref([])
const saveLoading = ref(false)
const avatarFile = ref(null)
const avatarPreviewUrl = ref("")
const initialSnapshot = ref(
  normalizeProfileForm({
    ...authStore.user,
    theme: authStore.user?.theme || appStore.theme,
  }),
)
const form = reactive({ ...initialSnapshot.value })

const themeOptions = PROFILE_THEME_OPTIONS
const fallbackAvatar = "https://api.dicebear.com/7.x/lorelei/svg?seed=NovaDesk"

const rules = {
  name: [
    { required: true, message: "请输入昵称", trigger: "blur" },
    {
      min: PROFILE_NAME_MIN,
      max: PROFILE_NAME_MAX,
      message: `昵称长度需在 ${PROFILE_NAME_MIN}-${PROFILE_NAME_MAX} 个字符之间`,
      trigger: "blur",
    },
  ],
  avatar: [
    {
      validator: (_, value, callback) => {
        if (isValidHttpUrl(value)) {
          callback()
          return
        }

        callback(new Error("头像 URL 需为有效的 http(s) 地址"))
      },
      trigger: ["blur", "change"],
    },
  ],
  bio: [
    {
      max: PROFILE_BIO_MAX,
      message: `个人简介不能超过 ${PROFILE_BIO_MAX} 个字符`,
      trigger: "blur",
    },
  ],
  theme: [
    {
      validator: (_, value, callback) => {
        if (isValidTheme(value)) {
          callback()
          return
        }

        callback(new Error("主题仅支持 light 或 dark"))
      },
      trigger: "change",
    },
  ],
  defaultModel: [
    {
      validator: (_, value, callback) => {
        if (!value || !localModels.value.length || localModels.value.includes(value)) {
          callback()
          return
        }

        callback(new Error("默认模型必须从可选列表中选择"))
      },
      trigger: "change",
    },
  ],
}

const avatarPreviewSrc = computed(
  () => avatarPreviewUrl.value || form.avatar || fallbackAvatar,
)

const isDirty = computed(
  () =>
    hasProfileChanges(form, initialSnapshot.value) || Boolean(avatarFile.value),
)

function syncFormFromUser(user = authStore.user) {
  const nextForm = normalizeProfileForm({
    ...user,
    theme: user?.theme || appStore.theme,
  })

  Object.assign(form, nextForm)
  initialSnapshot.value = nextForm
}

function normalizeModel() {
  if (localModels.value.length && !localModels.value.includes(form.defaultModel)) {
    form.defaultModel = localModels.value[0]
  }
}

async function fetchModels() {
  localModels.value = await getModelsApi()
  normalizeModel()
}

function revokeAvatarPreview() {
  if (avatarPreviewUrl.value) {
    URL.revokeObjectURL(avatarPreviewUrl.value)
    avatarPreviewUrl.value = ""
  }
}

function resetLocalAvatarState() {
  avatarFile.value = null
  revokeAvatarPreview()
  if (fileInputRef.value) {
    fileInputRef.value.value = ""
  }
}

function removeLocalAvatarPreview() {
  resetLocalAvatarState()
}

function selectAvatarFile() {
  fileInputRef.value?.click()
}

function handleAvatarFileChange(event) {
  const file = event.target.files?.[0]
  if (!file) return

  const validation = validateAvatarFile(file)
  if (!validation.valid) {
    ElMessage.error(validation.message)
    if (fileInputRef.value) fileInputRef.value.value = ""
    return
  }

  avatarFile.value = file
  revokeAvatarPreview()
  avatarPreviewUrl.value = URL.createObjectURL(file)
  ElMessage.success("头像已更新为本地预览，保存时仍需提供头像 URL 才能持久化")
}

async function uploadAvatarFile() {
  return null
}

async function resolveAvatarForSubmit() {
  if (!avatarFile.value) {
    return form.avatar
  }

  const uploadedAvatarUrl = await uploadAvatarFile(avatarFile.value)
  if (uploadedAvatarUrl) {
    return uploadedAvatarUrl
  }

  if (!form.avatar) {
    throw new Error("当前后端未提供头像上传接口，请填写头像 URL 或移除本地预览后再保存")
  }

  return form.avatar
}

function restoreThemePreview() {
  appStore.syncThemeFromUser(initialSnapshot.value.theme)
}

function resetChanges() {
  syncFormFromUser(initialSnapshot.value)
  resetLocalAvatarState()
  restoreThemePreview()
  formRef.value?.clearValidate()
  settingsFormRef.value?.clearValidate()
}

async function confirmDiscardChanges() {
  if (!isDirty.value || saveLoading.value) return true

  try {
    await ElMessageBox.confirm(
      "当前有未保存的资料修改，离开后这些变更将丢失，是否继续？",
      "放弃未保存内容",
      {
        type: "warning",
        confirmButtonText: "放弃修改",
        cancelButtonText: "继续编辑",
      },
    )
    restoreThemePreview()
    resetLocalAvatarState()
    return true
  } catch (error) {
    return false
  }
}

async function saveProfile() {
  if (saveLoading.value) return

  try {
    saveLoading.value = true
    await Promise.all([
      formRef.value?.validate(),
      settingsFormRef.value?.validate(),
    ])

    const avatar = await resolveAvatarForSubmit()
    const payload = normalizeProfileForm({ ...form, avatar })
    const updatedUser = await authStore.updateProfile(payload)

    syncFormFromUser(updatedUser)
    resetLocalAvatarState()
    formRef.value?.clearValidate()
    settingsFormRef.value?.clearValidate()
    ElMessage.success("个人资料已保存")
  } catch (error) {
    if (error?.message) {
      ElMessage.error(error.message || "保存失败")
    }
  } finally {
    saveLoading.value = false
  }
}

async function clearCache() {
  try {
    await ElMessageBox.confirm(
      "确认清理本地缓存并退出登录吗？",
      "清理缓存",
      {
        type: "warning",
      },
    )
    localStorage.clear()
    sessionStorage.clear()
    authStore.logout()
    ElMessage.success("缓存已清理")
    router.push("/login")
  } catch (error) {
    return
  }
}

function handleBeforeUnload(event) {
  if (!isDirty.value || saveLoading.value) return

  event.preventDefault()
  event.returnValue = ""
}

watch(
  () => form.theme,
  (theme) => {
    if (isValidTheme(theme)) {
      appStore.setTheme(theme, { persist: false })
    }
  },
)

onBeforeRouteLeave(async () => {
  return confirmDiscardChanges()
})

onMounted(async () => {
  if (!authStore.user) {
    await authStore.fetchProfile().catch(() => {})
  }

  syncFormFromUser(authStore.user)

  await fetchModels().catch(() => {})
  window.addEventListener("beforeunload", handleBeforeUnload)
})

onBeforeUnmount(() => {
  window.removeEventListener("beforeunload", handleBeforeUnload)

  if (isDirty.value && !saveLoading.value) {
    restoreThemePreview()
  }

  revokeAvatarPreview()
})
</script>

<style scoped>
.profile-card,
.settings-card {
  padding: 24px;
}

.profile-head {
  display: flex;
  align-items: center;
  gap: 18px;
  margin-bottom: 20px;
}

.profile-head img {
  width: 84px;
  height: 84px;
  border-radius: 24px;
  object-fit: cover;
}

.profile-head h2,
.profile-head p {
  margin: 0;
}

.profile-head p {
  margin-top: 8px;
  color: var(--text-secondary);
}

.avatar-tip {
  margin-bottom: 20px;
}

.avatar-editor {
  display: flex;
  gap: 18px;
  align-items: center;
}

.avatar-preview-wrap {
  position: relative;
}

.avatar-preview {
  width: 96px;
  height: 96px;
  border-radius: 24px;
  object-fit: cover;
  border: 1px solid var(--border-color);
  background: var(--bg-input);
}

.file-input {
  display: none;
}

.avatar-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.avatar-note {
  font-size: 13px;
}

.form-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.dirty-tip {
  font-size: 13px;
}

.settings-wrap {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.setting-field {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px 0;
  border-bottom: 1px solid var(--border-color);
}

.setting-field:last-child {
  border-bottom: 0;
  padding-bottom: 0;
}
</style>
