<template>
  <el-row :gutter="16">
    <el-col :span="24">
      <el-card shadow="never">
        <template #header>
          <div style="display: flex; justify-content: space-between; align-items: center">
            <div>
              <div style="font-weight: 700">运行总览</div>
              <div style="margin-top: 6px; font-size: 12px; color: var(--el-text-color-secondary)">
                识别结果与诊疗数据同步监控
              </div>
            </div>
            <el-button type="primary" :loading="loading" @click="loadDashboard">刷新统计</el-button>
          </div>
        </template>

        <el-row :gutter="12">
          <el-col :xs="12" :sm="8" :md="6" :lg="4">
            <el-statistic title="宠物档案总数" :value="stats.petCount" />
          </el-col>
          <el-col :xs="12" :sm="8" :md="6" :lg="4">
            <el-statistic title="识别记录总数" :value="stats.recognitionCount" />
          </el-col>
          <el-col :xs="12" :sm="8" :md="6" :lg="4">
            <el-statistic title="病历总数" :value="stats.medicalCount" />
          </el-col>
          <el-col :xs="12" :sm="8" :md="6" :lg="4">
            <el-statistic title="诊断总数" :value="stats.diagnosisCount" />
          </el-col>
          <el-col :xs="12" :sm="8" :md="6" :lg="4">
            <el-statistic title="自动同步病历数" :value="stats.linkedCount" />
          </el-col>
        </el-row>

        <el-alert
          v-if="errorMessage"
          type="error"
          :closable="false"
          :title="errorMessage"
          style="margin-top: 12px"
        />
      </el-card>
    </el-col>

    <el-col :xs="24" :lg="12">
      <el-card shadow="never" style="margin-top: 16px">
        <template #header>
          <span style="font-weight: 700">识别来源分布</span>
        </template>
        <el-row :gutter="12">
          <el-col :span="8">
            <el-statistic title="图片识别" :value="sourceStats.image" />
          </el-col>
          <el-col :span="8">
            <el-statistic title="视频识别" :value="sourceStats.video" />
          </el-col>
          <el-col :span="8">
            <el-statistic title="摄像头识别" :value="sourceStats.camera" />
          </el-col>
        </el-row>
      </el-card>
    </el-col>

    <el-col :xs="24" :lg="12">
      <el-card shadow="never" style="margin-top: 16px">
        <template #header>
          <span style="font-weight: 700">最新识别记录</span>
        </template>
        <template v-if="latestRecognition">
          <el-descriptions :column="1" border>
            <el-descriptions-item label="类型">
              <el-tag :type="sourceTagType(latestRecognition)">{{ latestRecognition.source_type }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="预测品种">{{ latestRecognition.predicted_breed }}</el-descriptions-item>
            <el-descriptions-item label="置信度">
              {{ formatConfidence(latestRecognition.confidence) }}
            </el-descriptions-item>
            <el-descriptions-item label="关联病历">
              {{ latestRecognition.medical_record_id || "-" }}
            </el-descriptions-item>
            <el-descriptions-item label="时间">
              {{ formatDateTime(latestRecognition.created_at) }}
            </el-descriptions-item>
          </el-descriptions>
        </template>
        <el-empty v-else description="暂无识别记录" />
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup>
import { onMounted, ref } from "vue";

import { api } from "../api";
import { formatDateTime } from "../utils/format";

const loading = ref(false);
const errorMessage = ref("");
const stats = ref({
  petCount: 0,
  recognitionCount: 0,
  medicalCount: 0,
  diagnosisCount: 0,
  linkedCount: 0
});
const sourceStats = ref({
  image: 0,
  video: 0,
  camera: 0
});
const latestRecognition = ref(null);

function sourceTagType(item) {
  const source = item?.source_type || item?.extra_json?.source_type || "image";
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

async function loadDashboard() {
  loading.value = true;
  errorMessage.value = "";
  try {
    const [pets, recognitions, medicals, diagnoses] = await Promise.all([
      api.listPets(),
      api.listRecognitions(),
      api.listMedicalRecords(),
      api.listDiagnoses()
    ]);

    const sourceCount = { image: 0, video: 0, camera: 0 };
    recognitions.forEach((item) => {
      const source = item.source_type || item.extra_json?.source_type || "image";
      if (sourceCount[source] !== undefined) {
        sourceCount[source] += 1;
      }
    });

    stats.value = {
      petCount: pets.length,
      recognitionCount: recognitions.length,
      medicalCount: medicals.length,
      diagnosisCount: diagnoses.length,
      linkedCount: recognitions.filter((item) => !!item.medical_record_id).length
    };
    sourceStats.value = sourceCount;
    latestRecognition.value = recognitions[0] || null;
  } catch (error) {
    errorMessage.value = error.message;
  } finally {
    loading.value = false;
  }
}

onMounted(loadDashboard);
</script>
