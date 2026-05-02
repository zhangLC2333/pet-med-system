<template>
  <RouterView v-if="isBlankLayout" />

  <el-container v-else style="min-height: 100vh">
    <el-aside width="220px" style="border-right: 1px solid var(--el-border-color)">
      <div style="padding: 14px 14px 10px">
        <div style="font-size: 18px; font-weight: 700; line-height: 22px">宠物识别与诊疗平台</div>
        <div style="margin-top: 6px; font-size: 12px; color: var(--el-text-color-secondary)">
          
        </div>
      </div>
      <el-menu :default-active="route.path" router>
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          {{ item.label }}
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header
        style="
          display: flex;
          align-items: center;
          justify-content: space-between;
          border-bottom: 1px solid var(--el-border-color);
        "
      >
        <div>
          <div style="font-size: 18px; font-weight: 700">{{ currentTitle }}</div>
          <div style="margin-top: 4px; font-size: 12px; color: var(--el-text-color-secondary)">
            YOLO + Spring Boot + Vue + MySQL
          </div>
        </div>

        <div style="display: flex; align-items: center; gap: 12px">
          <div style="font-size: 12px; color: var(--el-text-color-secondary)">{{ nowText }}</div>
          <el-dropdown v-if="userText" trigger="click">
            <div style="display: flex; align-items: center; gap: 10px; cursor: pointer">
              <el-avatar v-if="isStaff" :size="28" :src="avatarSrc || defaultAvatarSrc" />
              <span style="font-size: 13px">{{ userText }}</span>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item v-if="isStaff" @click="openAvatarDialog">更换头像</el-dropdown-item>
                <el-dropdown-item @click="handleLogout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main style="padding: 16px">
        <RouterView />
      </el-main>
    </el-container>
  </el-container>

  <el-dialog v-model="avatarDialogVisible" title="更换头像" width="420px">
    <el-upload
      :auto-upload="false"
      :show-file-list="false"
      accept="image/png,image/jpeg,image/webp"
      :on-change="onAvatarFileChange"
    >
      <el-button>选择图片</el-button>
    </el-upload>
    <div style="margin-top: 12px; display: flex; align-items: center; gap: 12px">
      <el-avatar :size="48" :src="avatarPreviewSrc || avatarSrc || defaultAvatarSrc" />
      <div style="font-size: 12px; color: var(--el-text-color-secondary)">
        支持 PNG/JPEG/WEBP，建议正方形图片，大小不超过 2MB
      </div>
    </div>
    <template #footer>
      <el-button @click="avatarDialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="avatarUploading" @click="submitAvatar">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { api } from "./api";

const route = useRoute();
const router = useRouter();

const auth = ref({
  token: "",
  userId: "",
  username: "",
  role: "",
  avatarPath: ""
});

function refreshAuth() {
  auth.value = {
    token: localStorage.getItem("auth_token") || "",
    userId: localStorage.getItem("auth_user_id") || "",
    username: localStorage.getItem("auth_username") || "",
    role: localStorage.getItem("auth_role") || "",
    avatarPath: localStorage.getItem("auth_avatar_path") || ""
  };
}

watch(
  () => route.fullPath,
  () => refreshAuth(),
  { immediate: true }
);

const menus = computed(() => {
  const role = auth.value.role || "";
  const base = [
    { path: "/dashboard", label: "系统总览", title: "系统总览" },
    { path: "/pets", label: "宠物档案", title: "宠物档案管理" },
    { path: "/recognitions", label: "识别中心", title: "智能识别中心" },
    { path: "/medical", label: "诊疗记录", title: "诊疗信息管理" }
  ];
  if (role === "ADMIN") {
    base.push({ path: "/admin/staff", label: "员工管理", title: "员工管理" });
  }
  return base;
});

const isBlankLayout = computed(() => route.meta?.layout === "blank");

const currentTitle = computed(() => {
  const hit = menus.value.find((item) => item.path === route.path);
  return route.meta?.title || hit?.title || "控制台";
});

const nowText = computed(() => {
  return new Date().toLocaleString("zh-CN", { hour12: false });
});

const userText = computed(() => {
  const username = auth.value.username;
  const role = auth.value.role;
  if (!username || !role) {
    return "";
  }
  return `${role}:${username}`;
});

const isStaff = computed(() => auth.value.role === "STAFF");

const defaultAvatarSrc =
  "data:image/svg+xml;utf8," +
  encodeURIComponent(
    `<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64" viewBox="0 0 64 64">
      <defs>
        <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stop-color="#2563EB"/>
          <stop offset="1" stop-color="#14B8A6"/>
        </linearGradient>
      </defs>
      <rect x="2" y="2" width="60" height="60" rx="14" fill="#EAF2FF" stroke="#C7DDFF"/>
      <circle cx="32" cy="24" r="10" fill="url(#g)"/>
      <path d="M16 54c2-10 12-16 16-16s14 6 16 16" fill="#DCEBFF"/>
      <path d="M39 31h9a6 6 0 0 1 6 6v6h-9a6 6 0 0 1-6-6v-6z" fill="#F59E0B" opacity="0.18"/>
      <path d="M41 35h5" stroke="#F59E0B" stroke-width="2" stroke-linecap="round"/>
      <path d="M43.5 32.5v5" stroke="#F59E0B" stroke-width="2" stroke-linecap="round"/>
    </svg>`
  );

const avatarSrc = ref("");
const avatarDialogVisible = ref(false);
const avatarUploading = ref(false);
const avatarFile = ref(null);
const avatarPreviewSrc = ref("");

watch(
  () => auth.value.token,
  async (token) => {
    if (!token) {
      if (avatarSrc.value) {
        URL.revokeObjectURL(avatarSrc.value);
      }
      avatarSrc.value = "";
      return;
    }
    if (!isStaff.value) {
      if (avatarSrc.value) {
        URL.revokeObjectURL(avatarSrc.value);
      }
      avatarSrc.value = "";
      return;
    }
    try {
      const blob = await api.fetchMyAvatarBlob();
      if (avatarSrc.value) {
        URL.revokeObjectURL(avatarSrc.value);
      }
      avatarSrc.value = URL.createObjectURL(blob);
    } catch {
      if (avatarSrc.value) {
        URL.revokeObjectURL(avatarSrc.value);
      }
      avatarSrc.value = "";
    }
  },
  { immediate: true }
);

function openAvatarDialog() {
  avatarFile.value = null;
  if (avatarPreviewSrc.value) {
    URL.revokeObjectURL(avatarPreviewSrc.value);
  }
  avatarPreviewSrc.value = "";
  avatarDialogVisible.value = true;
}

function onAvatarFileChange(uploadFile) {
  const file = uploadFile?.raw || null;
  if (!file) {
    return;
  }
  if (!String(file.type || "").toLowerCase().startsWith("image/")) {
    ElMessage.error("请选择图片文件");
    return;
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.error("图片不能超过 2MB");
    return;
  }
  avatarFile.value = file;
  if (avatarPreviewSrc.value) {
    URL.revokeObjectURL(avatarPreviewSrc.value);
  }
  avatarPreviewSrc.value = URL.createObjectURL(file);
}

async function submitAvatar() {
  if (!avatarFile.value) {
    ElMessage.warning("请先选择图片");
    return;
  }
  avatarUploading.value = true;
  try {
    const formData = new FormData();
    formData.append("file", avatarFile.value);
    const profile = await api.uploadMyAvatar(formData);
    localStorage.setItem("auth_avatar_path", profile.avatar_path || "");
    refreshAuth();
    const blob = await api.fetchMyAvatarBlob();
    if (avatarSrc.value) {
      URL.revokeObjectURL(avatarSrc.value);
    }
    avatarSrc.value = URL.createObjectURL(blob);
    ElMessage.success("头像已更新");
    avatarDialogVisible.value = false;
  } catch (err) {
    ElMessage.error(err?.message || "更新失败");
  } finally {
    avatarUploading.value = false;
  }
}

async function handleLogout() {
  try {
    await api.logout();
  } finally {
    localStorage.removeItem("auth_token");
    localStorage.removeItem("auth_user_id");
    localStorage.removeItem("auth_username");
    localStorage.removeItem("auth_role");
    localStorage.removeItem("auth_avatar_path");
    refreshAuth();
    await router.replace("/login/staff");
  }
}
</script>
