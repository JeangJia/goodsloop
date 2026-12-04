<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({ username: '', password: '' })

const rules: FormRules = {
  username: [{ required: true, message: '请输入管理员账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    await userStore.login({ ...form })
    ElMessage.success(`欢迎回来，${userStore.displayName}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    router.push(redirect || '/dashboard')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="admin-login">
    <section class="brand-panel">
      <div class="grid-bg"></div>
      <div class="brand-top">
        <span class="logo">
          <el-icon :size="22"><Management /></el-icon>
        </span>
        <div>
          <strong>GoodsLoop</strong>
          <small>ADMIN CONSOLE</small>
        </div>
      </div>

      <div class="brand-copy">
        <span class="badge">CIRCULAR CAMPUS · OPERATIONS</span>
        <h1>让每一次<br />闲置流转都有序可循。</h1>
        <p>
          审核物品、处理借还与异常、洞察流转数据。
          管理端与用户端完全隔离，只对管理员开放。
        </p>
        <div class="features">
          <span><el-icon><Checked /></el-icon>物品审核</span>
          <span><el-icon><Tickets /></el-icon>借还闭环</span>
          <span><el-icon><DataLine /></el-icon>数据洞察</span>
        </div>
      </div>

      <div class="brand-foot">
        <span><i></i>系统运行正常</span>
        <span>GoodsLoop Admin v1.0</span>
      </div>
    </section>

    <section class="form-panel">
      <div class="form-card">
        <div class="form-head">
          <span class="eyebrow">ADMINISTRATOR</span>
          <h2>登录管理控制台</h2>
          <p>仅管理员账号可登录，学生请前往用户端。</p>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large">
          <el-form-item label="管理员账号" prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入管理员账号"
              :prefix-icon="User"
              clearable
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              show-password
              placeholder="请输入密码"
              :prefix-icon="Lock"
              @keyup.enter="submit"
            />
          </el-form-item>
          <el-button type="primary" class="submit" :loading="submitting" @click="submit">
            进入管理控制台
          </el-button>
        </el-form>

        <div class="split">
          <span>学生用户？</span>
          <a href="http://localhost:5173" target="_blank" rel="noopener">前往用户端 5173 →</a>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.admin-login {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  background: var(--gl-bg);
}

.brand-panel {
  position: relative;
  overflow: hidden;
  padding: 46px 56px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  color: #fff;
  background:
    radial-gradient(600px 420px at 85% 10%, rgba(18, 185, 129, 0.35), transparent 60%),
    radial-gradient(500px 380px at 0% 100%, rgba(11, 122, 85, 0.7), transparent 65%),
    linear-gradient(150deg, #04241a 0%, #072f23 45%, #0a4433 100%);
}

.grid-bg {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.04) 1px, transparent 1px);
  background-size: 56px 56px;
  mask-image: radial-gradient(circle at 40% 40%, #000 0%, transparent 78%);
}

.brand-panel::after {
  content: '';
  position: absolute;
  width: 420px;
  height: 420px;
  right: -160px;
  bottom: -170px;
  border-radius: 50%;
  border: 1px solid rgba(126, 240, 196, 0.18);
  box-shadow: 0 0 0 60px rgba(126, 240, 196, 0.03), 0 0 0 120px rgba(126, 240, 196, 0.02);
}

.brand-top {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 12px;
}

.logo {
  width: 46px;
  height: 46px;
  display: grid;
  place-items: center;
  border-radius: 15px;
  color: #06281e;
  background: linear-gradient(135deg, #7ef0c4, #12b981);
  box-shadow: 0 12px 26px rgba(0, 0, 0, 0.3);
}

.brand-top strong {
  display: block;
  font-size: 19px;
  letter-spacing: -0.02em;
}

.brand-top small {
  font-size: 10px;
  letter-spacing: 0.2em;
  color: rgba(255, 255, 255, 0.45);
}

.brand-copy {
  position: relative;
  z-index: 2;
  max-width: 520px;
}

.badge {
  display: inline-block;
  padding: 5px 12px;
  border-radius: 999px;
  font-size: 10px;
  letter-spacing: 0.18em;
  background: rgba(126, 240, 196, 0.1);
  border: 1px solid rgba(126, 240, 196, 0.24);
  color: #7ef0c4;
}

.brand-copy h1 {
  margin: 20px 0 18px;
  font-size: clamp(32px, 3.6vw, 50px);
  line-height: 1.2;
  letter-spacing: -0.045em;
  font-weight: 800;
}

.brand-copy p {
  max-width: 420px;
  font-size: 14px;
  line-height: 1.9;
  color: rgba(255, 255, 255, 0.68);
}

.features {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 28px;
}

.features span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 13px;
  border-radius: 999px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.82);
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.14);
}

.brand-foot {
  position: relative;
  z-index: 2;
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.35);
}

.brand-foot i {
  display: inline-block;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #35e0a6;
  margin-right: 6px;
  box-shadow: 0 0 10px #35e0a6;
}

.form-panel {
  display: grid;
  place-items: center;
  padding: 40px 32px;
}

.form-card {
  width: 100%;
  max-width: 440px;
  padding: 38px 38px 30px;
  background: rgba(255, 255, 255, 0.94);
  border: 1px solid rgba(255, 255, 255, 0.7);
  border-radius: 26px;
  box-shadow: 0 30px 70px rgba(16, 35, 28, 0.14);
  backdrop-filter: blur(18px);
}

.eyebrow {
  font-size: 10px;
  letter-spacing: 0.2em;
  color: var(--gl-primary);
  font-weight: 700;
}

.form-head h2 {
  margin: 8px 0 6px;
  font-size: 25px;
  letter-spacing: -0.03em;
}

.form-head p {
  color: var(--gl-text-2);
  font-size: 13px;
  margin-bottom: 22px;
}

.submit {
  width: 100%;
  height: 44px;
  margin-top: 6px;
  border-radius: 12px;
  font-size: 15px;
}

.split {
  margin-top: 22px;
  padding-top: 16px;
  border-top: 1px solid var(--gl-border);
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--gl-muted);
}

.split a {
  color: var(--gl-primary-dark);
  font-weight: 600;
}

@media (max-width: 960px) {
  .admin-login {
    grid-template-columns: 1fr;
  }

  .brand-panel {
    display: none;
  }

  .form-panel {
    min-height: 100vh;
    padding: 24px 16px;
    background:
      radial-gradient(600px 400px at 10% 0%, #e6f6f0, transparent 60%),
      radial-gradient(500px 360px at 100% 100%, #fff4e0, transparent 55%),
      var(--gl-bg);
  }

  .form-card {
    padding: 30px 24px 24px;
  }
}
</style>
