<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Message, Phone } from '@element-plus/icons-vue'
import { changePasswordApi } from '@/api/auth'
import { useUserStore } from '@/stores/user'
import type { ProfileForm } from '@/types/user'
import PageHeader from '@/components/PageHeader.vue'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const saving = ref(false)
const loading = ref(false)

const form = reactive<ProfileForm>({
  nickname: '',
  email: '',
  avatar: '',
})

const rules: FormRules<ProfileForm> = {
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  nickname: [{ max: 50, message: '昵称不能超过 50 个字符', trigger: 'blur' }],
}

const passwordVisible = ref(false)
const passwordRef = ref<FormInstance>()
const changing = ref(false)
const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const deleteVisible = ref(false)
const deleteRef = ref<FormInstance>()
const deleting = ref(false)
const deleteForm = reactive({
  password: '',
  confirmed: false,
})

const deleteRules: FormRules = {
  password: [{ required: true, message: '请输入登录密码', trigger: 'blur' }],
}

const passwordRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需为 6-20 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== passwordForm.newPassword) {
          callback(new Error('两次输入的新密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur',
    },
  ],
}

function fillForm() {
  const profile = userStore.profile
  if (!profile) {
    return
  }
  form.nickname = profile.nickname ?? ''
  form.email = profile.email ?? ''
  form.avatar = profile.avatar ?? ''
}

async function save() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  saving.value = true
  try {
    await userStore.updateProfile({ ...form })
    ElMessage.success('个人信息已更新')
  } finally {
    saving.value = false
  }
}

function openPasswordDialog() {
  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  passwordVisible.value = true
}

function closePasswordDialog() {
  passwordVisible.value = false
  passwordRef.value?.resetFields()
}

function openDeleteDialog() {
  deleteForm.password = ''
  deleteForm.confirmed = false
  deleteVisible.value = true
}

function closeDeleteDialog() {
  deleteVisible.value = false
  deleteRef.value?.resetFields()
  deleteForm.confirmed = false
}

async function submitDelete() {
  const valid = await deleteRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  if (!deleteForm.confirmed) {
    ElMessage.warning('请先确认已知晓注销风险')
    return
  }
  deleting.value = true
  try {
    await userStore.deleteAccount(deleteForm.password)
    ElMessage.success('账号已注销')
    deleteVisible.value = false
    router.replace('/login')
  } finally {
    deleting.value = false
  }
}

async function submitPassword() {
  const valid = await passwordRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  changing.value = true
  try {
    await changePasswordApi({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    })
    ElMessage.success('密码已修改，请重新登录')
    passwordVisible.value = false
    // 后端已提升令牌版本，当前令牌立即失效；这里只需清理本地登录态
    await userStore.logout(false)
    router.replace('/login')
  } finally {
    changing.value = false
  }
}

onMounted(async () => {
  loading.value = true
  try {
    if (!userStore.profile) {
      await userStore.fetchMe()
    }
    fillForm()
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page-shell">
    <PageHeader
      eyebrow="MY ACCOUNT"
      title="个人信息"
      subtitle="真实姓名和手机号来自注册信息，个人资料中仅可调整昵称与邮箱。"
    />

    <div class="profile-grid">
      <aside class="profile-card gl-card">
        <div class="avatar">{{ userStore.displayName.slice(0, 1) }}</div>
        <h3>{{ userStore.displayName }}</h3>
        <p>@{{ userStore.profile?.username }}</p>
        <el-tag type="success" effect="light" round size="small">
          {{ userStore.profile?.roleDesc || '校园用户' }}
        </el-tag>

        <dl>
          <div>
            <dt>学号</dt>
            <dd>{{ userStore.profile?.studentNo || '未设置' }}</dd>
          </div>
          <div>
            <dt>真实姓名</dt>
            <dd>{{ userStore.profile?.realName || '未设置' }}</dd>
          </div>
          <div>
            <dt>身份证号</dt>
            <dd>{{ userStore.profile?.idCard || '未设置' }}</dd>
          </div>
          <div>
            <dt>注册时间</dt>
            <dd>{{ userStore.profile?.createTime || '--' }}</dd>
          </div>
        </dl>
        <p class="privacy-tip">身份证号仅用于校园身份核验，不会在物品页面公开展示。</p>
      </aside>

      <section class="form-card gl-card" v-loading="loading">
        <div class="form-head">
          <div>
            <h3>基本资料</h3>
            <p>昵称会显示在导航栏和你的共享记录中，手机号与真实姓名不可修改。</p>
          </div>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <el-form-item label="登录账号">
            <el-input :model-value="userStore.profile?.username" disabled />
          </el-form-item>

          <el-form-item label="昵称" prop="nickname">
            <el-input v-model="form.nickname" maxlength="50" placeholder="例如：小远" />
          </el-form-item>

          <el-form-item label="手机号">
            <el-input
              :model-value="userStore.profile?.phone || '未设置'"
              disabled
              :prefix-icon="Phone"
            />
            <span class="field-tip">手机号注册后不可修改</span>
          </el-form-item>

          <el-form-item label="邮箱" prop="email">
            <el-input v-model="form.email" placeholder="选填，用于接收通知" :prefix-icon="Message" />
          </el-form-item>

          <div class="form-actions">
            <el-button @click="openPasswordDialog">修改密码</el-button>
            <el-button type="primary" :loading="saving" @click="save">保存修改</el-button>
          </div>
        </el-form>

        <div class="danger-zone">
          <div>
            <strong>注销账号</strong>
            <p>永久删除账号、发布的物品、借用记录、异常记录、收藏和通知，此操作不可恢复。</p>
          </div>
          <el-button type="danger" plain @click="openDeleteDialog">注销账号</el-button>
        </div>
      </section>
    </div>

    <el-dialog v-model="passwordVisible" title="修改密码" width="460px" @closed="closePasswordDialog">
      <el-form ref="passwordRef" :model="passwordForm" :rules="passwordRules" label-position="top">
        <el-form-item label="当前密码" prop="oldPassword">
          <el-input v-model="passwordForm.oldPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="6-20 位" />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="closePasswordDialog">取消</el-button>
        <el-button type="primary" :loading="changing" @click="submitPassword">确认修改</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="deleteVisible"
      title="注销账号"
      width="480px"
      :close-on-click-modal="false"
      @closed="closeDeleteDialog"
    >
      <el-alert type="error" :closable="false" show-icon title="注销后数据无法恢复">
        <template #default>
          账号、发布的物品、借用记录、异常记录、收藏和通知都会被永久删除；正在进行的借用也会终止。
        </template>
      </el-alert>
      <el-form ref="deleteRef" :model="deleteForm" :rules="deleteRules" label-position="top" class="delete-form">
        <el-form-item label="登录密码" prop="password">
          <el-input
            v-model="deleteForm.password"
            type="password"
            show-password
            placeholder="请输入登录密码确认身份"
            @keyup.enter="submitDelete"
          />
        </el-form-item>
        <el-checkbox v-model="deleteForm.confirmed">我已知晓注销后所有相关数据不可恢复</el-checkbox>
      </el-form>
      <template #footer>
        <el-button @click="closeDeleteDialog">取消</el-button>
        <el-button
          type="danger"
          :loading="deleting"
          :disabled="!deleteForm.confirmed"
          @click="submitDelete"
        >
          确认注销
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.profile-grid {
  display: grid;
  grid-template-columns: 320px 1fr;
  gap: 18px;
  align-items: start;
}

.profile-card {
  padding: 28px 24px;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.avatar {
  width: 78px;
  height: 78px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 30px;
  font-weight: 800;
  background: var(--gl-gradient);
  box-shadow: 0 14px 28px rgba(14, 159, 110, 0.24);
}

.profile-card h3 {
  margin-top: 14px;
  font-size: 20px;
  letter-spacing: -0.02em;
}

.profile-card > p {
  margin: 4px 0 10px;
  color: var(--gl-muted);
  font-size: 12px;
}

.profile-card dl {
  width: 100%;
  margin-top: 22px;
  padding-top: 16px;
  border-top: 1px solid var(--gl-border);
  display: flex;
  flex-direction: column;
  gap: 12px;
  text-align: left;
}

.profile-card dl div {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.profile-card dt {
  color: var(--gl-muted);
  font-size: 12px;
  white-space: nowrap;
}

.profile-card dd {
  color: var(--gl-text-2);
  font-size: 12px;
  text-align: right;
  word-break: break-all;
}

.privacy-tip {
  margin-top: 18px !important;
  padding: 10px;
  border-radius: 10px;
  background: #f6faf8;
  line-height: 1.6;
}

.form-card {
  padding: 26px 28px;
}

.form-head {
  margin-bottom: 20px;
}

.form-head h3 {
  font-size: 17px;
}

.form-head p {
  margin-top: 4px;
  color: var(--gl-muted);
  font-size: 12px;
  line-height: 1.6;
}

.field-tip {
  display: block;
  margin-top: 5px;
  color: var(--gl-muted);
  font-size: 11px;
}

.form-actions {
  margin-top: 22px;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.danger-zone {
  margin-top: 28px;
  padding-top: 20px;
  border-top: 1px dashed #f0c9c9;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.danger-zone strong {
  color: #c0392b;
  font-size: 13px;
}

.danger-zone p {
  margin-top: 4px;
  color: var(--gl-muted);
  font-size: 11px;
  line-height: 1.6;
}

.delete-form {
  margin-top: 18px;
}

@media (max-width: 560px) {
  .danger-zone {
    flex-direction: column;
    align-items: flex-start;
  }
}

@media (max-width: 900px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
}
</style>
