import http, { apiRequest } from "./http";

function postForm(url, formData) {
  return apiRequest({
    url,
    method: "POST",
    data: formData,
    headers: { "Content-Type": "multipart/form-data" }
  });
}

export const api = {
  adminLogin(data) {
    return apiRequest({ url: "/auth/admin/login", method: "POST", data });
  },
  staffLogin(data) {
    return apiRequest({ url: "/auth/staff/login", method: "POST", data });
  },
  staffRegister(data) {
    return apiRequest({ url: "/auth/staff/register", method: "POST", data });
  },
  logout() {
    return apiRequest({ url: "/auth/logout", method: "POST" });
  },

  getMyProfile() {
    return apiRequest({ url: "/profile/me", method: "GET" });
  },
  uploadMyAvatar(formData) {
    return postForm("/profile/avatar", formData);
  },
  async fetchMyAvatarBlob() {
    const response = await http.get("/profile/avatar", { responseType: "blob" });
    return response.data;
  },

  adminListStaff() {
    return apiRequest({ url: "/admin/staff", method: "GET" });
  },
  adminCreateStaff(data) {
    return apiRequest({ url: "/admin/staff", method: "POST", data });
  },
  adminDisableStaff(id) {
    return apiRequest({ url: `/admin/staff/${id}/disable`, method: "POST" });
  },
  adminEnableStaff(id) {
    return apiRequest({ url: `/admin/staff/${id}/enable`, method: "POST" });
  },
  adminDeleteStaff(id) {
    return apiRequest({ url: `/admin/staff/${id}/delete`, method: "POST" });
  },
  adminListStaffLogs(params = {}) {
    return apiRequest({ url: "/admin/staff/logs", method: "GET", params });
  },

  health() {
    return apiRequest({ url: "/health", method: "GET" });
  },

  listPets(params = {}) {
    return apiRequest({ url: "/pets", method: "GET", params });
  },
  createPet(data) {
    return apiRequest({ url: "/pets", method: "POST", data });
  },
  updatePet(id, data) {
    return apiRequest({ url: `/pets/${id}`, method: "PUT", data });
  },
  deletePet(id) {
    return apiRequest({ url: `/pets/${id}`, method: "DELETE" });
  },

  listRecognitions(params = {}) {
    return apiRequest({ url: "/recognitions", method: "GET", params });
  },
  listRecognitionModels() {
    return apiRequest({ url: "/recognitions/models", method: "GET" });
  },
  getRecognition(id) {
    return apiRequest({ url: `/recognitions/${id}`, method: "GET" });
  },
  detectImage(formData) {
    return postForm("/recognitions/image", formData);
  },
  detectVideo(formData) {
    return postForm("/recognitions/video", formData);
  },
  detectCamera(formData) {
    return postForm("/recognitions/camera", formData);
  },

  listMedicalRecords(params = {}) {
    return apiRequest({ url: "/medical-records", method: "GET", params });
  },
  createMedicalRecord(data) {
    return apiRequest({ url: "/medical-records", method: "POST", data });
  },

  listDiagnoses(params = {}) {
    return apiRequest({ url: "/diagnoses", method: "GET", params });
  },
  createDiagnosis(data) {
    return apiRequest({ url: "/diagnoses", method: "POST", data });
  }
};
