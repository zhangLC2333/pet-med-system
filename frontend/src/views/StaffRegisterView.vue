<template>
  <div style="min-height: 100vh; display: grid; place-items: center; padding: 16px">
    <el-card style="width: 420px; max-width: 100%" shadow="hover">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center">
          <span style="font-weight: 700">员工注册</span>
          <el-link type="primary" :underline="false" @click="toLogin">已有账号去登录</el-link>
        </div>
      </template>

      <el-form label-position="top" @submit.prevent>
        <el-form-item label="用户名（字母/数字/下划线）">
          <el-input v-model.trim="form.username" autocomplete="username" />
        </el-form-item>
        <el-form-item label="密码（至少 6 位）">
          <el-input v-model="form.password" type="password" autocomplete="new-password" show-password />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input v-model="form.confirmPassword" type="password" autocomplete="new-password" show-password />
        </el-form-item>
        <el-alert
          v-if="errorMessage"
          type="error"
          :closable="false"
          :title="errorMessage"
          style="margin-bottom: 12px"
        />
        <el-button type="primary" style="width: 100%" :loading="loading" @click="submit">
          注册
        </el-button>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from "vue";
import { useRouter } from "vue-router";

import { api } from "../api";

const router = useRouter();

const loading = ref(false);
const errorMessage = ref("");
const form = ref({ username: "", password: "", confirmPassword: "" });

function toLogin() {
  router.push("/login/staff");
}

async function submit() {
  errorMessage.value = "";
  if (!form.value.username || !form.value.password || !form.value.confirmPassword) {
    errorMessage.value = "请完整填写信息";
    return;
  }
  if (form.value.password.length < 6) {
    errorMessage.value = "密码至少 6 位";
    return;
  }
  if (form.value.password !== form.value.confirmPassword) {
    errorMessage.value = "两次输入的密码不一致";
    return;
  }

  loading.value = true;
  try {
    const result = await api.staffRegister({
      username: form.value.username,
      password: form.value.password
    });
    localStorage.setItem("auth_token", result.token);
    localStorage.setItem("auth_user_id", String(result.user?.id || ""));
    localStorage.setItem("auth_username", result.user?.username || "");
    localStorage.setItem("auth_role", result.user?.role || "");
    localStorage.setItem("auth_avatar_path", result.user?.avatar_path || "");
    await router.replace("/dashboard");
  } catch (err) {
    errorMessage.value = err?.message || "注册失败";
  } finally {
    loading.value = false;
  }
}
</script>
