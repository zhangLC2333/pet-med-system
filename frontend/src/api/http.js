import axios from "axios";

const baseURL = import.meta.env.VITE_API_BASE_URL || "/api";

const http = axios.create({
  baseURL,
  timeout: 60000
});

http.interceptors.request.use((config) => {
  const token = localStorage.getItem("auth_token");
  if (token) {
    config.headers = config.headers || {};
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

http.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    if (status === 401) {
      const role = localStorage.getItem("auth_role") || "";
      localStorage.removeItem("auth_token");
      localStorage.removeItem("auth_user_id");
      localStorage.removeItem("auth_username");
      localStorage.removeItem("auth_role");
      localStorage.removeItem("auth_avatar_path");

      const pathname = window.location.pathname || "/";
      const isAuthPage =
        pathname === "/login/staff" ||
        pathname === "/login/admin" ||
        pathname === "/register/staff";
      if (!isAuthPage) {
        const redirect = window.location.pathname + window.location.search + window.location.hash;
        const loginPath = role === "ADMIN" ? "/login/admin" : "/login/staff";
        window.location.assign(`${loginPath}?redirect=${encodeURIComponent(redirect)}`);
      }
    }
    const message =
      error.response?.data?.message ||
      error.message ||
      "网络请求失败，请检查后端服务。";
    return Promise.reject(new Error(message));
  }
);

export async function apiRequest(config) {
  const response = await http.request(config);
  const payload = response.data || {};
  if (payload.code !== 0) {
    throw new Error(payload.message || "接口请求失败");
  }
  return payload.data;
}

export default http;
