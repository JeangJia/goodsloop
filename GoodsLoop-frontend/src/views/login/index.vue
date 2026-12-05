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

const mode = ref<'login' | 'register'>('login')
const loginRef = ref<FormInstance>()
const registerRef = ref<FormInstance>()
const submitting = ref(false)

const loginForm = reactive({
  username: '',
  password: '',
})

const registerForm = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  realName: '',
  studentNo: '',
  phone: '',
  idCard: '',
  email: '',
})

const loginRules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

const registerRules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    {
      pattern: /^[a-zA-Z][a-zA-Z0-9_]{3,19}$/,
      message: '以字母开头，4-20 位字母、数字或下划线',
      trigger: 'blur',
    },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为 6-20 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== registerForm.password) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur',
    },
  ],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  studentNo: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    {
      pattern: /^[0-9A-Za-z]{4,20}$/,
      message: '学号需为 4-20 位字母或数字',
      trigger: 'blur',
    },
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' },
  ],
  idCard: [
    { required: true, message: '请输入身份证号', trigger: 'blur' },
    { pattern: /^\d{17}[\dXx]$/, message: '身份证号格式不正确', trigger: 'blur' },
  ],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
}

function goAfterLogin() {
  const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
  if (redirect) {
    router.push(redirect)
    return
  }
  router.push('/items')
}

async function submitLogin() {
  const valid = await loginRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    await userStore.login({ ...loginForm })
    ElMessage.success(`欢迎回来，${userStore.displayName}`)
    goAfterLogin()
  } finally {
    submitting.value = false
  }
}

async function submitRegister() {
  const valid = await registerRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    await userStore.register({
      username: registerForm.username,
      password: registerForm.password,
      confirmPassword: registerForm.confirmPassword,
      realName: registerForm.realName,
      studentNo: registerForm.studentNo,
      phone: registerForm.phone,
      idCard: registerForm.idCard,
      email: registerForm.email || undefined,
    })
    ElMessage.success('注册成功，请使用新账号登录')
    loginForm.username = registerForm.username
    loginForm.password = ''
    mode.value = 'login'
    registerRef.value?.resetFields()
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="auth">
    <section class="brand-panel">
      <div class="brand-top">
        <div class="logo">
          <el-icon :size="22"><Compass /></el-icon>
        </div>
        <div>
          <strong>GoodsLoop</strong>
          <small>校园闲置循环站</small>
        </div>
      </div>

      <div class="brand-copy">
        <span class="badge">CIRCULAR CAMPUS</span>
        <h1>物尽其用，<br />让闲置继续生长。</h1>
        <p>
          相机、教材、球拍、乐器…… 让宿舍里沉睡的物件，在校园里流动起来。
          发布、预约、借出、归还，全流程留痕，借用更安心。
        </p>
        <div class="feature-row">
          <span><el-icon><Calendar /></el-icon>时段预约防冲突</span>
          <span><el-icon><RefreshRight /></el-icon>借还闭环可追溯</span>
          <span><el-icon><CircleCheck /></el-icon>管理员审核上架</span>
        </div>
      </div>

      <div class="floating-card card-a">
        <el-icon :size="18"><Camera /></el-icon>
        <div>
          <strong>索尼 A7M3</strong>
          <small>数码设备 · 可借</small>
        </div>
      </div>
      <div class="floating-card card-b">
        <el-icon :size="18"><Reading /></el-icon>
        <div>
          <strong>高等数学</strong>
          <small>图书教材 · 已归还</small>
        </div>
      </div>

      <div class="brand-foot">让每一件闲置，都找到下一位主人</div>
    </section>

    <section class="form-panel">
      <div class="form-card">
        <div class="segmented">
          <button :class="{ active: mode === 'login' }" type="button" @click="mode = 'login'">
            登录
          </button>
          <button :class="{ active: mode === 'register' }" type="button" @click="mode = 'register'">
            注册
          </button>
          <span class="thumb" :class="mode"></span>
        </div>

        <transition name="fade" mode="out-in">
          <div v-if="mode === 'login'" key="login">
            <div class="form-head">
              <h2>欢迎回来</h2>
              <p>登录后即可发布闲置或预约借用</p>
            </div>

            <el-form ref="loginRef" :model="loginForm" :rules="loginRules" label-position="top" size="large">
              <el-form-item label="账号" prop="username">
                <el-input v-model="loginForm.username" placeholder="用户名" :prefix-icon="User" clearable />
              </el-form-item>
              <el-form-item label="密码" prop="password">
                <el-input
                  v-model="loginForm.password"
                  type="password"
                  show-password
                  placeholder="密码"
                  :prefix-icon="Lock"
                  @keyup.enter="submitLogin"
                />
              </el-form-item>
              <el-button type="primary" class="submit" :loading="submitting" @click="submitLogin">
                登录
              </el-button>
            </el-form>

          </div>

          <div v-else key="register">
            <div class="form-head">
              <h2>加入循环</h2>
              <p>注册学生账号，完成后使用新账号登录</p>
            </div>

            <el-form
              ref="registerRef"
              :model="registerForm"
              :rules="registerRules"
              label-position="top"
              size="large"
            >
              <div class="two-cols">
                <el-form-item label="用户名" prop="username">
                  <el-input v-model="registerForm.username" autocomplete="username" placeholder="登录账号" />
                </el-form-item>
                <el-form-item label="真实姓名" prop="realName">
                  <el-input v-model="registerForm.realName" autocomplete="name" placeholder="姓名" />
                </el-form-item>
              </div>
              <div class="two-cols">
                <el-form-item label="学号" prop="studentNo">
                  <el-input
                    v-model="registerForm.studentNo"
                    maxlength="20"
                    autocomplete="off"
                    placeholder="例如 2021001"
                  />
                </el-form-item>
                <el-form-item label="手机号" prop="phone">
                  <el-input v-model="registerForm.phone" maxlength="11" autocomplete="tel" placeholder="用于联系" />
                </el-form-item>
              </div>
              <el-form-item label="身份证号" prop="idCard">
                <el-input v-model="registerForm.idCard" maxlength="18" autocomplete="off" placeholder="18 位身份证号" />
              </el-form-item>
              <div class="two-cols">
                <el-form-item label="密码" prop="password">
                  <el-input
                    v-model="registerForm.password"
                    type="password"
                    show-password
                    autocomplete="new-password"
                    placeholder="6-20 位"
                  />
                </el-form-item>
                <el-form-item label="确认密码" prop="confirmPassword">
                  <el-input
                    v-model="registerForm.confirmPassword"
                    type="password"
                    show-password
                    autocomplete="new-password"
                    placeholder="再次输入"
                  />
                </el-form-item>
              </div>
              <el-form-item label="邮箱（选填）" prop="email">
                <el-input v-model="registerForm.email" autocomplete="email" placeholder="选填，用于接收借还通知" />
              </el-form-item>
              <el-button type="primary" class="submit" :loading="submitting" @click="submitRegister">
                注册账号
              </el-button>
            </el-form>
          </div>
        </transition>

        <p class="tip">管理员请通过管理端入口登录</p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.auth {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  background: var(--gl-bg);
}

.brand-panel {
  position: relative;
  overflow: hidden;
  padding: 46px 56px;
  color: #fff;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  background:
    radial-gradient(600px 400px at 85% 15%, rgba(255, 255, 255, 0.18), transparent 60%),
    radial-gradient(500px 420px at 0% 100%, rgba(11, 122, 85, 0.75), transparent 65%),
    linear-gradient(140deg, #0b7a55 0%, #0e9f6e 45%, #16b981 100%);
}

.brand-panel::before,
.brand-panel::after {
  content: '';
  position: absolute;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.16);
}

.brand-panel::before {
  width: 520px;
  height: 520px;
  right: -180px;
  bottom: -160px;
}

.brand-panel::after {
  width: 340px;
  height: 340px;
  right: -80px;
  bottom: -60px;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.12), transparent 70%);
}

.brand-top {
  display: flex;
  align-items: center;
  gap: 12px;
  position: relative;
  z-index: 2;
}

.logo {
  width: 46px;
  height: 46px;
  display: grid;
  place-items: center;
  border-radius: 15px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.28);
  backdrop-filter: blur(8px);
}

.brand-top strong {
  display: block;
  font-size: 19px;
  letter-spacing: -0.02em;
}

.brand-top small {
  font-size: 11px;
  letter-spacing: 0.14em;
  opacity: 0.75;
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
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.24);
}

.brand-copy h1 {
  margin: 20px 0 18px;
  font-size: clamp(34px, 4vw, 54px);
  line-height: 1.16;
  letter-spacing: -0.045em;
  font-weight: 800;
}

.brand-copy p {
  max-width: 430px;
  font-size: 14px;
  line-height: 1.9;
  color: rgba(255, 255, 255, 0.82);
}

.feature-row {
  margin-top: 28px;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.feature-row span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 13px;
  border-radius: 999px;
  font-size: 12px;
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.floating-card {
  position: absolute;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.92);
  color: var(--gl-text);
  box-shadow: 0 18px 36px rgba(4, 50, 34, 0.28);
  font-size: 12px;
  animation: float 6s ease-in-out infinite;
}

.floating-card strong {
  display: block;
  font-size: 13px;
}

.floating-card small {
  color: var(--gl-muted);
  font-size: 11px;
}

.card-a {
  right: 56px;
  top: 30%;
}

.card-b {
  right: 120px;
  bottom: 18%;
  animation-delay: -3s;
}

@keyframes float {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-10px);
  }
}

.brand-foot {
  position: relative;
  z-index: 2;
  font-size: 12px;
  letter-spacing: 0.12em;
  color: rgba(255, 255, 255, 0.6);
}

.form-panel {
  display: grid;
  place-items: center;
  padding: 40px 32px;
}

.form-card {
  width: 100%;
  max-width: 460px;
  padding: 34px 36px 28px;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(255, 255, 255, 0.7);
  border-radius: 28px;
  box-shadow: 0 30px 70px rgba(16, 35, 28, 0.12);
  backdrop-filter: blur(18px);
}

.segmented {
  position: relative;
  display: grid;
  grid-template-columns: 1fr 1fr;
  padding: 4px;
  border-radius: 999px;
  background: #eef4f1;
  margin-bottom: 26px;
}

.segmented button {
  position: relative;
  z-index: 2;
  border: none;
  background: transparent;
  padding: 9px 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--gl-text-2);
  cursor: pointer;
  transition: color 0.25s ease;
}

.segmented button.active {
  color: var(--gl-primary-dark);
}

.thumb {
  position: absolute;
  z-index: 1;
  top: 4px;
  left: 4px;
  width: calc(50% - 4px);
  height: calc(100% - 8px);
  border-radius: 999px;
  background: #fff;
  box-shadow: 0 6px 16px rgba(16, 35, 28, 0.08);
  transition: transform 0.3s cubic-bezier(0.22, 1, 0.36, 1);
}

.thumb.register {
  transform: translateX(100%);
}

.form-head {
  margin-bottom: 20px;
}

.form-head h2 {
  font-size: 25px;
  letter-spacing: -0.03em;
}

.form-head p {
  color: var(--gl-text-2);
  font-size: 13px;
  margin-top: 4px;
}

.submit {
  width: 100%;
  margin-top: 8px;
  height: 44px;
  border-radius: 12px;
  font-size: 15px;
}

.two-cols {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.tip {
  margin-top: 22px;
  text-align: center;
  color: var(--gl-muted);
  font-size: 11px;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
  transform: translateY(8px);
}

@media (max-width: 960px) {
  .auth {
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
    padding: 28px 22px 24px;
  }
}
</style>
