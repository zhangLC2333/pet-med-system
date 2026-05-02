import { createRouter, createWebHistory } from "vue-router";

import DashboardView from "../views/DashboardView.vue";
import PetsView from "../views/PetsView.vue";
import RecognitionView from "../views/RecognitionView.vue";
import MedicalView from "../views/MedicalView.vue";
import AdminLoginView from "../views/AdminLoginView.vue";
import StaffLoginView from "../views/StaffLoginView.vue";
import StaffRegisterView from "../views/StaffRegisterView.vue";
import StaffAdminView from "../views/StaffAdminView.vue";

const routes = [
  { path: "/", redirect: "/dashboard" },
  {
    path: "/login/admin",
    component: AdminLoginView,
    meta: { title: "管理员登录", layout: "blank" }
  },
  {
    path: "/login/staff",
    component: StaffLoginView,
    meta: { title: "员工登录", layout: "blank" }
  },
  {
    path: "/register/staff",
    component: StaffRegisterView,
    meta: { title: "员工注册", layout: "blank" }
  },
  {
    path: "/dashboard",
    component: DashboardView,
    meta: { title: "系统总览" }
  },
  {
    path: "/pets",
    component: PetsView,
    meta: { title: "宠物档案管理" }
  },
  {
    path: "/recognitions",
    component: RecognitionView,
    meta: { title: "智能识别中心" }
  },
  {
    path: "/medical",
    component: MedicalView,
    meta: { title: "诊疗信息管理" }
  },
  {
    path: "/admin/staff",
    component: StaffAdminView,
    meta: { title: "员工管理", requiresAdmin: true }
  }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

router.beforeEach((to) => {
  const publicPaths = ["/login/admin", "/login/staff", "/register/staff"];
  if (publicPaths.includes(to.path)) {
    return true;
  }
  const token = localStorage.getItem("auth_token");
  if (!token) {
    return { path: "/login/staff", query: { redirect: to.fullPath } };
  }
  if (to.meta?.requiresAdmin) {
    const role = localStorage.getItem("auth_role");
    if (role !== "ADMIN") {
      return { path: "/dashboard" };
    }
  }
  return true;
});

export default router;
