<template>
  <div class="login-page" :style="pageStyle">
    <div class="login-overlay">
      <div class="login-wrapper">
        <el-card class="login-card admin-theme" shadow="never">
          <template #header>
            <div class="card-header">
              <div class="header-left">
                <div class="title">管理员登录</div>
                <div class="subtitle">Administrator Access</div>
              </div>
              <div class="header-links">
                <el-link class="admin-link" :underline="false" @click="toStaffLogin">
                  员工登录
                </el-link>
              </div>
            </div>
          </template>

          <el-form label-position="top" @submit.prevent>
            <el-form-item label="用户名">
              <el-input
                v-model.trim="form.username"
                autocomplete="username"
                placeholder="请输入用户名"
                size="large"
                @keyup.enter="submit"
              />
            </el-form-item>

            <el-form-item label="密码">
              <el-input
                v-model="form.password"
                type="password"
                autocomplete="current-password"
                show-password
                placeholder="请输入密码"
                size="large"
                @keyup.enter="submit"
              />
            </el-form-item>

            <el-alert
              v-if="errorMessage"
              type="error"
              :closable="false"
              :title="errorMessage"
              class="error-alert"
            />

            <el-button
              type="primary"
              class="login-btn admin-btn"
              :loading="loading"
              @click="submit"
            >
              登录
            </el-button>
          </el-form>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { api } from "../api";
import loginBg from "../assets/log1.jpg";

const router = useRouter();
const route = useRoute();

const loading = ref(false);
const errorMessage = ref("");
const form = ref({
  username: "",
  password: ""
});

const pageStyle = computed(() => ({
  backgroundImage: `url(${loginBg})`
}));

function toStaffLogin() {
  router.push("/login/staff");
}

async function submit() {
  errorMessage.value = "";

  if (!form.value.username || !form.value.password) {
    errorMessage.value = "请输入用户名和密码";
    return;
  }

  loading.value = true;
  try {
    const result = await api.adminLogin({
      username: form.value.username,
      password: form.value.password
    });

    localStorage.setItem("auth_token", result.token || "");
    localStorage.setItem("auth_user_id", String(result.user?.id || ""));
    localStorage.setItem("auth_username", result.user?.username || "");
    localStorage.setItem("auth_role", result.user?.role || "");
    localStorage.setItem("auth_avatar_path", result.user?.avatar_path || "");

    const redirect = route.query?.redirect;
    await router.replace(typeof redirect === "string" ? redirect : "/dashboard");
  } catch (err) {
    errorMessage.value = err?.message || "登录失败";
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;
  position: relative;
  overflow: hidden;
}

.login-overlay {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background:
    linear-gradient(135deg, rgba(5, 10, 25, 0.82), rgba(33, 43, 95, 0.48)),
    radial-gradient(circle at top right, rgba(129, 140, 248, 0.18), transparent 30%),
    radial-gradient(circle at bottom left, rgba(59, 130, 246, 0.14), transparent 28%),
    rgba(0, 0, 0, 0.2);
}

.login-wrapper {
  width: 100%;
  display: flex;
  justify-content: center;
}

.login-card {
  width: 440px;
  max-width: 100%;
  border-radius: 22px;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.2);
  background: rgba(255, 255, 255, 0.84);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  box-shadow:
    0 24px 80px rgba(0, 0, 0, 0.28),
    0 12px 36px rgba(79, 70, 229, 0.18);
}

.admin-theme {
  --admin-primary: #4f46e5;
  --admin-primary-hover: #4338ca;
  --admin-primary-light: rgba(79, 70, 229, 0.14);
  --admin-link: #4338ca;
  --admin-title: #0f172a;
  --admin-subtitle: #64748b;
}

.card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.header-left {
  min-width: 0;
}

.title {
  font-size: 26px;
  font-weight: 700;
  color: var(--admin-title);
  line-height: 1.2;
  letter-spacing: 0.5px;
}

.subtitle {
  margin-top: 6px;
  font-size: 13px;
  color: var(--admin-subtitle);
  letter-spacing: 0.3px;
}

.header-links {
  display: flex;
  gap: 12px;
  flex-shrink: 0;
  padding-top: 4px;
}

.admin-link {
  color: var(--admin-link) !important;
  font-weight: 600;
}

.error-alert {
  margin-bottom: 14px;
  border-radius: 10px;
}

.login-btn {
  width: 100%;
  height: 46px;
  margin-top: 6px;
  border: none;
  border-radius: 12px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 1px;
}

.admin-btn {
  background: linear-gradient(135deg, #4f46e5 0%, #4338ca 55%, #3730a3 100%);
  box-shadow:
    0 10px 24px rgba(79, 70, 229, 0.32),
    0 4px 12px rgba(67, 56, 202, 0.18);
}

.admin-btn:hover,
.admin-btn:focus {
  background: linear-gradient(135deg, #4338ca 0%, #3730a3 100%);
}

:deep(.el-card__header) {
  padding: 22px 24px 14px;
  border-bottom: 1px solid rgba(15, 23, 42, 0.06);
  background: linear-gradient(
    180deg,
    rgba(255, 255, 255, 0.46) 0%,
    rgba(238, 242, 255, 0.28) 100%
  );
}

:deep(.el-card__body) {
  padding: 22px 24px 26px;
}

:deep(.el-form-item__label) {
  font-weight: 600;
  color: #334155;
  padding-bottom: 6px;
}

:deep(.el-input__wrapper) {
  min-height: 44px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 0 0 1px rgba(15, 23, 42, 0.08) inset;
  transition: all 0.2s ease;
}

:deep(.el-input__wrapper:hover) {
  box-shadow:
    0 0 0 1px rgba(79, 70, 229, 0.34) inset,
    0 4px 12px rgba(79, 70, 229, 0.08);
}

:deep(.el-input__wrapper.is-focus) {
  box-shadow:
    0 0 0 1px var(--admin-primary) inset,
    0 0 0 4px var(--admin-primary-light);
}

:deep(.el-input__inner) {
  font-size: 14px;
}

@media (max-width: 520px) {
  .login-overlay {
    padding: 16px;
  }

  .login-card {
    border-radius: 18px;
  }

  .card-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .header-links {
    padding-top: 0;
    flex-wrap: wrap;
  }

  .title {
    font-size: 22px;
  }
}
</style>