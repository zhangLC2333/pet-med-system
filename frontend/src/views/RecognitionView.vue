<template>
  <el-row :gutter="16">
    <el-col :xs="24" :lg="12">
      <el-card shadow="never">
        <template #header>
          <div>
            <div style="font-weight: 700">智能识别中心</div>
            <div style="margin-top: 6px; font-size: 12px; color: var(--el-text-color-secondary)">
              支持图片、视频、摄像头三种识别模式
            </div>
          </div>
        </template>

        <el-tabs v-model="activeMode">
          <el-tab-pane label="图片识别" name="image" />
          <el-tab-pane label="视频识别" name="video" />
          <el-tab-pane label="摄像头识别" name="camera" />
        </el-tabs>

        <el-form label-position="top" style="margin-top: 10px">
          <el-form-item label="手动选择模型文件（优先）">
            <el-upload
              :auto-upload="false"
              :show-file-list="false"
              accept=".pt,.onnx,.engine,.torchscript"
              :on-change="handleModelUploadChange"
            >
              <el-button>选择模型文件</el-button>
            </el-upload>
            <el-button style="margin-left: 10px" @click="clearModelFile" :disabled="!manualModelFile">
              清除
            </el-button>
            <el-tag v-if="manualModelFile" style="margin-left: 10px" type="info">
              {{ manualModelFile.name }}
            </el-tag>
          </el-form-item>

          <el-form-item label="关联宠物ID（可选）">
            <el-input-number v-model="commonForm.pet_id" :min="1" :controls="false" style="width: 100%" />
          </el-form-item>

          <el-form-item>
            <el-checkbox v-model="commonForm.auto_update_pet_breed">自动更新宠物品种</el-checkbox>
            <el-checkbox v-model="commonForm.force_update_pet_breed" style="margin-left: 12px">
              强制覆盖原品种
            </el-checkbox>
            <el-checkbox v-model="commonForm.auto_create_medical_record" style="margin-left: 12px">
              自动同步到病历
            </el-checkbox>
          </el-form-item>
        </el-form>

      <div style="margin-top: 10px" v-if="activeMode === 'image'">
        <div style="font-size: 13px; color: var(--el-text-color-secondary); margin-bottom: 10px">
          上传图片
        </div>
        <el-upload
          drag
          :auto-upload="false"
          :show-file-list="false"
          accept="image/*"
          :on-change="handleImageUploadChange"
        >
          <div class="el-upload__text">拖拽图片到这里，或 <em>点击上传</em></div>
        </el-upload>
        <div class="media-preview" v-if="imageForm.previewUrl">
          <img :src="imageForm.previewUrl" alt="image-preview" />
        </div>
        <el-button type="primary" style="margin-top: 10px" :loading="working" @click="submitImageDetection">
          开始图片识别
        </el-button>
      </div>

      <div class="grid" style="margin-top: 10px" v-if="activeMode === 'video'">
        <div class="form-grid">
          <label>
            上传视频
            <input type="file" accept="video/*" @change="handleVideoFileChange" />
          </label>
          <label>
            或服务器视频路径
            <input v-model="videoForm.video_path" placeholder="例如：G:/data/test.mp4" />
          </label>
          <label>
            抽帧频率（FPS）
            <input v-model="videoForm.sample_fps" type="number" step="0.1" min="0.1" />
          </label>
          <label>
            最大抽帧数
            <input v-model="videoForm.max_frames" type="number" min="1" />
          </label>
        </div>
        <div class="media-preview" v-if="videoForm.previewUrl">
          <video :src="videoForm.previewUrl" controls />
        </div>
        <div class="actions">
          <button @click="submitVideoDetection" :disabled="working">
            {{ working ? "识别中..." : "开始视频识别" }}
          </button>
        </div>
      </div>

      <div class="grid" style="margin-top: 10px" v-if="activeMode === 'camera'">
        <div class="actions">
          <label class="inline-check">
            <input type="radio" value="browser" v-model="cameraForm.mode" @change="onCameraModeChange" />
            浏览器摄像头抓拍
          </label>
          <label class="inline-check">
            <input type="radio" value="backend" v-model="cameraForm.mode" @change="onCameraModeChange" />
            后端本机摄像头采样
          </label>
        </div>

        <template v-if="cameraForm.mode === 'browser'">
          <video ref="cameraVideoRef" class="video-preview" autoplay muted playsinline />
          <canvas ref="captureCanvasRef" style="display: none" />
          <div class="actions">
            <button class="secondary" @click="startCamera">开启摄像头</button>
            <button class="light" @click="captureFrame">抓拍</button>
            <button class="light" @click="stopCamera">关闭摄像头</button>
          </div>
          <div class="media-preview" v-if="cameraForm.capturedUrl">
            <img :src="cameraForm.capturedUrl" alt="camera-capture" />
          </div>
        </template>

        <template v-else>
          <div class="form-grid">
            <label>
              摄像头索引
              <input v-model="cameraForm.camera_index" type="number" min="0" />
            </label>
            <label>
              采样时长（秒）
              <input v-model="cameraForm.duration_sec" type="number" min="1" />
            </label>
            <label>
              抽帧频率（FPS）
              <input v-model="cameraForm.sample_fps" type="number" min="0.1" step="0.1" />
            </label>
            <label>
              最大抽帧数
              <input v-model="cameraForm.max_frames" type="number" min="1" />
            </label>
          </div>
        </template>

        <div class="actions">
          <button @click="submitCameraDetection" :disabled="working">
            {{ working ? "识别中..." : "开始摄像头识别" }}
          </button>
        </div>
      </div>

      <el-form label-position="top" style="margin-top: 10px">
        <el-form-item label="症状备注（自动建病历时写入）">
          <el-input v-model="commonForm.symptoms" type="textarea" :rows="3" />
        </el-form-item>
        <el-alert v-if="formError" type="error" :closable="false" :title="formError" />
      </el-form>

        <el-card v-if="resultRecognition" shadow="never" style="margin-top: 10px">
          <template #header>
            <span style="font-weight: 700">识别结果</span>
          </template>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="识别方式">
              {{ resultRecognition.source_type }}
            </el-descriptions-item>
            <el-descriptions-item label="模型键">
              {{ resultRecognition.model_key || resultRecognition.extra_json?.model_key || "-" }}
            </el-descriptions-item>
            <el-descriptions-item label="模型名">
              {{ resultRecognition.model_name }}
            </el-descriptions-item>
            <el-descriptions-item label="预测品种">
              {{ resultRecognition.predicted_breed }}
            </el-descriptions-item>
            <el-descriptions-item label="置信度">
              {{ formatConfidence(resultRecognition.confidence) }}
            </el-descriptions-item>
            <el-descriptions-item label="同步病历ID">
              {{ resultMedical?.id || "-" }}
            </el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-card>
    </el-col>

    <el-col :xs="24" :lg="12">
      <el-card shadow="never">
        <template #header>
          <div style="display: flex; justify-content: space-between; align-items: center">
            <span style="font-weight: 700">识别记录列表</span>
            <el-button type="primary" :loading="loadingList" @click="loadRecognitions">刷新</el-button>
          </div>
        </template>

        <el-form :inline="true" label-position="top">
          <el-form-item label="按宠物ID筛选">
            <el-input-number v-model="filterPetId" :min="1" :controls="false" />
          </el-form-item>
        </el-form>

        <el-alert v-if="listError" type="error" :closable="false" :title="listError" style="margin-bottom: 10px" />

        <el-table :data="rows" style="width: 100%" size="small">
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column label="类型" width="90">
            <template #default="{ row }">
              <el-tag :type="sourceTagType(row)">{{ sourceType(row) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="模型" min-width="130">
            <template #default="{ row }">{{ row.model_key || row.extra_json?.model_key || "-" }}</template>
          </el-table-column>
          <el-table-column label="宠物ID" width="90">
            <template #default="{ row }">{{ row.pet_id || "-" }}</template>
          </el-table-column>
          <el-table-column prop="predicted_breed" label="品种" min-width="120" />
          <el-table-column label="置信度" width="90">
            <template #default="{ row }">{{ formatConfidence(row.confidence) }}</template>
          </el-table-column>
          <el-table-column label="关联病历" width="90">
            <template #default="{ row }">{{ row.medical_record_id || "-" }}</template>
          </el-table-column>
          <el-table-column label="时间" min-width="140">
            <template #default="{ row }">{{ formatDateTime(row.created_at) }}</template>
          </el-table-column>
        </el-table>
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup>
import { onBeforeUnmount, onMounted, reactive, ref } from "vue";

import { api } from "../api";
import { formatDateTime } from "../utils/format";

const activeMode = ref("image");
const manualModelFile = ref(null);

const working = ref(false);
const loadingList = ref(false);
const formError = ref("");
const listError = ref("");
const filterPetId = ref(null);
const rows = ref([]);
const resultRecognition = ref(null);
const resultMedical = ref(null);

const cameraVideoRef = ref(null);
const captureCanvasRef = ref(null);
const streamRef = ref(null);

const commonForm = reactive({
  pet_id: null,
  auto_update_pet_breed: true,
  force_update_pet_breed: false,
  auto_create_medical_record: true,
  symptoms: ""
});

const imageForm = reactive({
  file: null,
  previewUrl: ""
});

const videoForm = reactive({
  file: null,
  video_path: "",
  sample_fps: 2,
  max_frames: 48,
  previewUrl: ""
});

const cameraForm = reactive({
  mode: "browser",
  camera_index: 0,
  duration_sec: 4,
  sample_fps: 2,
  max_frames: 20,
  capturedBlob: null,
  capturedUrl: ""
});

function sourceType(item) {
  return item.source_type || item.extra_json?.source_type || "image";
}

function sourceTagType(item) {
  const source = sourceType(item);
  if (source === "image") {
    return "primary";
  }
  if (source === "camera") {
    return "warning";
  }
  if (source === "video") {
    return "success";
  }
  return "info";
}

function formatConfidence(value) {
  if (value === null || value === undefined) {
    return "-";
  }
  return `${(Number(value) * 100).toFixed(2)}%`;
}

function releaseUrl(url) {
  if (url) {
    URL.revokeObjectURL(url);
  }
}

function applyCommonParams(formData) {
  if (commonForm.pet_id) {
    formData.append("pet_id", String(commonForm.pet_id));
  }
  if (manualModelFile.value) {
    formData.append("model_file", manualModelFile.value);
  }
  formData.append("auto_update_pet_breed", String(commonForm.auto_update_pet_breed));
  formData.append("force_update_pet_breed", String(commonForm.force_update_pet_breed));
  formData.append("auto_create_medical_record", String(commonForm.auto_create_medical_record));
  if (commonForm.symptoms.trim()) {
    formData.append("symptoms", commonForm.symptoms.trim());
  }
}

function handleModelUploadChange(uploadFile) {
  manualModelFile.value = uploadFile?.raw || null;
}

function clearModelFile() {
  manualModelFile.value = null;
}

function setImageFile(file) {
  imageForm.file = file;
  releaseUrl(imageForm.previewUrl);
  imageForm.previewUrl = file ? URL.createObjectURL(file) : "";
}

function handleImageUploadChange(uploadFile) {
  const file = uploadFile?.raw || null;
  if (!file) {
    return;
  }
  if (!String(file.type || "").toLowerCase().startsWith("image/")) {
    formError.value = "请选择图片文件";
    return;
  }
  setImageFile(file);
}

function handleVideoFileChange(event) {
  const file = event.target.files?.[0] || null;
  videoForm.file = file;
  releaseUrl(videoForm.previewUrl);
  videoForm.previewUrl = file ? URL.createObjectURL(file) : "";
}

function onCameraModeChange() {
  formError.value = "";
  if (cameraForm.mode === "backend") {
    stopCamera();
  }
}

async function loadRecognitions() {
  loadingList.value = true;
  listError.value = "";
  try {
    const params = {};
    if (filterPetId.value) {
      params.pet_id = Number(filterPetId.value);
    }
    rows.value = await api.listRecognitions(params);
  } catch (error) {
    listError.value = error.message;
  } finally {
    loadingList.value = false;
  }
}

function applyResult(payload) {
  resultRecognition.value = payload.recognition || payload;
  resultMedical.value = payload.medical_record || null;
}

async function submitImageDetection() {
  const formData = new FormData();
  if (imageForm.file) {
    formData.append("file", imageForm.file);
  } else {
    formError.value = "请上传图片";
    return;
  }
  applyCommonParams(formData);
  await runDetect(async () => {
    const data = await api.detectImage(formData);
    applyResult(data);
  });
}

async function submitVideoDetection() {
  const formData = new FormData();
  if (videoForm.file) {
    formData.append("file", videoForm.file);
  } else if (videoForm.video_path.trim()) {
    formData.append("video_path", videoForm.video_path.trim());
  } else {
    formError.value = "请上传视频，或填写服务器视频路径";
    return;
  }
  formData.append("sample_fps", String(videoForm.sample_fps || 2));
  formData.append("max_frames", String(videoForm.max_frames || 48));
  applyCommonParams(formData);
  await runDetect(async () => {
    const data = await api.detectVideo(formData);
    applyResult(data);
  });
}

async function submitCameraDetection() {
  const formData = new FormData();
  if (cameraForm.mode === "browser") {
    if (!cameraForm.capturedBlob) {
      formError.value = "请先抓拍一张图片";
      return;
    }
    const file = new File([cameraForm.capturedBlob], `camera_${Date.now()}.jpg`, {
      type: "image/jpeg"
    });
    formData.append("file", file);
  } else {
    formData.append("camera_index", String(cameraForm.camera_index || 0));
    formData.append("duration_sec", String(cameraForm.duration_sec || 4));
    formData.append("sample_fps", String(cameraForm.sample_fps || 2));
    formData.append("max_frames", String(cameraForm.max_frames || 20));
  }
  applyCommonParams(formData);
  await runDetect(async () => {
    const data = await api.detectCamera(formData);
    applyResult(data);
  });
}

async function runDetect(task) {
  working.value = true;
  formError.value = "";
  try {
    await task();
    await loadRecognitions();
  } catch (error) {
    formError.value = error.message;
  } finally {
    working.value = false;
  }
}

async function startCamera() {
  formError.value = "";
  if (!navigator.mediaDevices?.getUserMedia) {
    formError.value = "当前浏览器不支持摄像头访问";
    return;
  }
  stopCamera();
  try {
    const stream = await navigator.mediaDevices.getUserMedia({ video: true, audio: false });
    streamRef.value = stream;
    if (cameraVideoRef.value) {
      cameraVideoRef.value.srcObject = stream;
      await cameraVideoRef.value.play();
    }
  } catch (error) {
    formError.value = `摄像头开启失败：${error.message}`;
  }
}

function stopCamera() {
  if (streamRef.value) {
    streamRef.value.getTracks().forEach((track) => track.stop());
    streamRef.value = null;
  }
  if (cameraVideoRef.value) {
    cameraVideoRef.value.srcObject = null;
  }
}

function canvasToBlob(canvas) {
  return new Promise((resolve) => {
    canvas.toBlob((blob) => resolve(blob), "image/jpeg", 0.92);
  });
}

async function captureFrame() {
  formError.value = "";
  if (!cameraVideoRef.value || !captureCanvasRef.value) {
    formError.value = "摄像头未就绪";
    return;
  }
  const video = cameraVideoRef.value;
  if (!video.videoWidth || !video.videoHeight) {
    formError.value = "请先开启摄像头";
    return;
  }
  const canvas = captureCanvasRef.value;
  canvas.width = video.videoWidth;
  canvas.height = video.videoHeight;
  const context = canvas.getContext("2d");
  context.drawImage(video, 0, 0, canvas.width, canvas.height);
  const blob = await canvasToBlob(canvas);
  if (!blob) {
    formError.value = "抓拍失败";
    return;
  }
  releaseUrl(cameraForm.capturedUrl);
  cameraForm.capturedBlob = blob;
  cameraForm.capturedUrl = URL.createObjectURL(blob);
}

onMounted(async () => {
  await loadRecognitions();
});

onBeforeUnmount(() => {
  stopCamera();
  releaseUrl(imageForm.previewUrl);
  releaseUrl(videoForm.previewUrl);
  releaseUrl(cameraForm.capturedUrl);
});
</script>

<style scoped>
.inline-check {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #374151;
  cursor: pointer;
}

.inline-check input {
  width: auto;
}
</style>
