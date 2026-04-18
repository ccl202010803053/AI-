<template>
  <div class="login-page">
    <div class="login-hero">
      <div class="hero-inner">
        <span class="hero-badge">Knowledge Workspace</span>
        <h1>AI 对话知识库平台</h1>
        <p>面向团队知识协作与智能问答场景的工作台，支持多轮问答、文档检索、来源追踪和会话沉淀，让知识真正被复用。</p>
        <div class="hero-points">
          <div class="point">
            <strong>对话即工作流</strong>
            <span>保留上下文，支持追问、重新生成、停止生成和会话导出。</span>
          </div>
          <div class="point">
            <strong>知识来源可追溯</strong>
            <span>回答联动文档片段、命中关键词与来源面板，提升可解释性。</span>
          </div>
          <div class="point">
            <strong>适合团队管理</strong>
            <span>内置数据概览、系统通知、主题切换与个人配置能力。</span>
          </div>
        </div>
      </div>
    </div>

    <div class="panel-card login-form">
      <div class="form-top">
        <div>
          <h2>欢迎登录</h2>
          <p>进入团队知识工作台，查看会话、知识库与最近动态。</p>
        </div>
        <div class="status-badge">Workspace</div>
      </div>

      <el-form :model="form" label-position="top" @submit.prevent>
        <el-form-item label="账号">
          <el-input v-model="form.account" placeholder="请输入账号" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" show-password placeholder="请输入密码" />
        </el-form-item>
        <div class="remember-row">
          <el-checkbox v-model="form.remember">记住账号</el-checkbox>
          <span>测试账号：demo@novadesk.ai / 123456</span>
        </div>
        <el-button type="primary" size="large" class="submit-btn" :loading="loading" @click="handleLogin">登录进入工作台</el-button>
      </el-form>

      <div class="assist-row">
        <div>
          <strong>本地模型</strong>
          <span>默认通过 Ollama 调用本地模型，所有问答由后端统一代理。</span>
        </div>
        <div>
          <strong>轻量检索</strong>
          <span>上传文档后自动切片，并按关键词召回片段与来源卡片。</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from "vue"
import { useRoute, useRouter } from "vue-router"
import { ElMessage } from "element-plus"
import { useAuthStore } from "@/stores/auth"

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const loading = ref(false)
const form = reactive({
  account: "demo@novadesk.ai",
  password: "123456",
  remember: true,
})

function resolveRedirectTarget(value) {
  return typeof value === "string" && value.startsWith("/") ? value : "/chat"
}

async function handleLogin() {
  loading.value = true

  try {
    await authStore.login(form)
    ElMessage.success("登录成功")
    await router.replace(resolveRedirectTarget(route.query.redirect))
  } catch (error) {
    ElMessage.error(error.message || "登录失败")
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page { min-height: 100vh; display: grid; grid-template-columns: 1.15fr 520px; padding: 24px; gap: 20px; }
.login-hero { border-radius: 36px; background: radial-gradient(circle at top left, rgba(79, 117, 255, 0.28), transparent 26%), radial-gradient(circle at 80% 18%, rgba(49, 182, 120, 0.2), transparent 18%), linear-gradient(145deg, #0d1728, #18253d 52%, #0f1b31); color: white; padding: 48px; display: flex; align-items: center; }
.hero-badge { display: inline-block; padding: 8px 12px; border-radius: 999px; background: rgba(255, 255, 255, 0.12); }
.login-hero h1 { margin: 18px 0; font-size: 56px; line-height: 1.12; letter-spacing: -0.03em; }
.login-hero p { margin: 0; color: rgba(255, 255, 255, 0.78); line-height: 1.8; }
.hero-points { display: grid; gap: 12px; margin-top: 28px; }
.point { display: flex; flex-direction: column; gap: 8px; padding: 18px 20px; border-radius: 20px; background: rgba(255, 255, 255, 0.08); }
.point span { color: rgba(255, 255, 255, 0.72); line-height: 1.7; }
.login-form { align-self: center; padding: 34px 34px 28px; }
.form-top { display: flex; justify-content: space-between; gap: 16px; margin-bottom: 12px; }
.login-form h2, .login-form p { margin: 0; }
.login-form p { margin-top: 8px; color: var(--text-secondary); }
.status-badge { padding: 8px 12px; border-radius: 999px; color: var(--primary); background: var(--primary-soft); height: fit-content; }
.remember-row { display: flex; justify-content: space-between; margin-bottom: 18px; color: var(--text-secondary); font-size: 13px; }
.submit-btn { width: 100%; }
.assist-row { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; margin-top: 18px; }
.assist-row > div { padding: 14px 16px; border-radius: 16px; background: var(--bg-input); }
.assist-row span { display: block; margin-top: 8px; color: var(--text-secondary); line-height: 1.6; font-size: 13px; }
</style>
