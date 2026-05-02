<template>
  <el-row :gutter="16">
    <el-col :xs="24" :lg="12">
      <el-card shadow="never">
        <template #header>
          <span style="font-weight: 700">新建病历</span>
        </template>

        <el-form label-position="top">
          <el-row :gutter="12">
            <el-col :span="8">
              <el-form-item label="宠物ID *">
                <el-input-number v-model="medicalForm.pet_id" :min="1" :controls="false" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="关联识别ID（可选）">
                <el-input-number
                  v-model="medicalForm.recognition_id"
                  :min="1"
                  :controls="false"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="就诊时间（可选）">
                <el-date-picker
                  v-model="medicalForm.visit_time"
                  type="datetime"
                  value-format="YYYY-MM-DDTHH:mm"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="症状">
            <el-input v-model="medicalForm.symptoms" type="textarea" :rows="3" />
          </el-form-item>
          <el-form-item label="诊断摘要">
            <el-input v-model="medicalForm.diagnosis_summary" type="textarea" :rows="3" />
          </el-form-item>
          <el-form-item label="治疗记录">
            <el-input v-model="medicalForm.treatment_notes" type="textarea" :rows="3" />
          </el-form-item>

          <el-button type="primary" :loading="submittingMedical" @click="createMedicalRecord">
            提交病历
          </el-button>
        </el-form>
      </el-card>
    </el-col>

    <el-col :xs="24" :lg="12">
      <el-card shadow="never">
        <template #header>
          <span style="font-weight: 700">新建诊断记录</span>
        </template>

        <el-form label-position="top">
          <el-row :gutter="12">
            <el-col :span="8">
              <el-form-item label="病历ID *">
                <el-input-number
                  v-model="diagnosisForm.medical_record_id"
                  :min="1"
                  :controls="false"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="16">
              <el-form-item label="医生姓名 *">
                <el-input v-model="diagnosisForm.doctor_name" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="诊断结论 *">
            <el-input v-model="diagnosisForm.diagnosis_result" type="textarea" :rows="4" />
          </el-form-item>
          <el-form-item label="医嘱">
            <el-input v-model="diagnosisForm.advice" type="textarea" :rows="3" />
          </el-form-item>

          <el-button type="success" :loading="submittingDiagnosis" @click="createDiagnosis">
            提交诊断
          </el-button>
        </el-form>
      </el-card>
    </el-col>

    <el-col :xs="24" :lg="12" style="margin-top: 16px">
      <el-card shadow="never">
        <template #header>
          <div style="display: flex; justify-content: space-between; align-items: center">
            <span style="font-weight: 700">病历列表</span>
            <el-button type="primary" plain :loading="loadingMedical" @click="loadMedicalRecords">刷新</el-button>
          </div>
        </template>

        <el-form :inline="true" label-position="top">
          <el-form-item label="按宠物ID筛选">
            <el-input-number v-model="medicalPetIdFilter" :min="1" :controls="false" />
          </el-form-item>
        </el-form>

        <el-table :data="medicalRows" style="width: 100%" size="small">
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="pet_id" label="宠物ID" width="90" />
          <el-table-column label="识别ID" width="90">
            <template #default="{ row }">{{ row.recognition_id || "-" }}</template>
          </el-table-column>
          <el-table-column label="症状" min-width="160">
            <template #default="{ row }">{{ row.symptoms || "-" }}</template>
          </el-table-column>
          <el-table-column label="就诊时间" min-width="160">
            <template #default="{ row }">{{ formatDateTime(row.visit_time) }}</template>
          </el-table-column>
        </el-table>

        <el-empty v-if="medicalRows.length === 0" description="暂无病历" style="padding: 18px 0" />
      </el-card>
    </el-col>

    <el-col :xs="24" :lg="12" style="margin-top: 16px">
      <el-card shadow="never">
        <template #header>
          <div style="display: flex; justify-content: space-between; align-items: center">
            <span style="font-weight: 700">诊断记录列表</span>
            <el-button type="primary" plain :loading="loadingDiagnosis" @click="loadDiagnoses">刷新</el-button>
          </div>
        </template>

        <el-form :inline="true" label-position="top">
          <el-form-item label="按病历ID筛选">
            <el-input-number v-model="diagnosisMedicalFilter" :min="1" :controls="false" />
          </el-form-item>
        </el-form>

        <el-table :data="diagnosisRows" style="width: 100%" size="small">
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="medical_record_id" label="病历ID" width="90" />
          <el-table-column prop="doctor_name" label="医生" width="120" />
          <el-table-column prop="diagnosis_result" label="诊断结论" min-width="180" />
          <el-table-column label="医嘱" min-width="140">
            <template #default="{ row }">{{ row.advice || "-" }}</template>
          </el-table-column>
        </el-table>

        <el-empty v-if="diagnosisRows.length === 0" description="暂无诊断" style="padding: 18px 0" />
      </el-card>
    </el-col>

    <el-col :span="24" style="margin-top: 16px" v-if="errorMessage">
      <el-alert type="error" :closable="false" :title="errorMessage" />
    </el-col>
  </el-row>
</template>

<script setup>
import { onMounted, reactive, ref } from "vue";

import { api } from "../api";
import { formatDateTime } from "../utils/format";

const errorMessage = ref("");

const loadingMedical = ref(false);
const loadingDiagnosis = ref(false);
const submittingMedical = ref(false);
const submittingDiagnosis = ref(false);

const medicalPetIdFilter = ref(null);
const diagnosisMedicalFilter = ref(null);

const medicalRows = ref([]);
const diagnosisRows = ref([]);

const medicalForm = reactive({
  pet_id: null,
  recognition_id: null,
  visit_time: null,
  symptoms: "",
  diagnosis_summary: "",
  treatment_notes: ""
});

const diagnosisForm = reactive({
  medical_record_id: null,
  doctor_name: "",
  diagnosis_result: "",
  advice: ""
});

function normalizeDatetime(value) {
  if (!value) {
    return null;
  }
  return value;
}

async function loadMedicalRecords() {
  loadingMedical.value = true;
  errorMessage.value = "";
  try {
    const params = {};
    if (medicalPetIdFilter.value) {
      params.pet_id = Number(medicalPetIdFilter.value);
    }
    medicalRows.value = await api.listMedicalRecords(params);
  } catch (error) {
    errorMessage.value = error.message;
  } finally {
    loadingMedical.value = false;
  }
}

async function loadDiagnoses() {
  loadingDiagnosis.value = true;
  errorMessage.value = "";
  try {
    const params = {};
    if (diagnosisMedicalFilter.value) {
      params.medical_record_id = Number(diagnosisMedicalFilter.value);
    }
    diagnosisRows.value = await api.listDiagnoses(params);
  } catch (error) {
    errorMessage.value = error.message;
  } finally {
    loadingDiagnosis.value = false;
  }
}

async function createMedicalRecord() {
  if (!medicalForm.pet_id) {
    errorMessage.value = "病历提交失败：pet_id 必填";
    return;
  }
  submittingMedical.value = true;
  errorMessage.value = "";
  try {
    const payload = {
      pet_id: Number(medicalForm.pet_id),
      recognition_id: medicalForm.recognition_id ? Number(medicalForm.recognition_id) : null,
      visit_time: normalizeDatetime(medicalForm.visit_time),
      symptoms: medicalForm.symptoms || null,
      diagnosis_summary: medicalForm.diagnosis_summary || null,
      treatment_notes: medicalForm.treatment_notes || null
    };
    await api.createMedicalRecord(payload);
    await loadMedicalRecords();
  } catch (error) {
    errorMessage.value = error.message;
  } finally {
    submittingMedical.value = false;
  }
}

async function createDiagnosis() {
  if (!diagnosisForm.medical_record_id || !diagnosisForm.doctor_name || !diagnosisForm.diagnosis_result) {
    errorMessage.value = "诊断提交失败：medical_record_id、doctor_name、diagnosis_result 必填";
    return;
  }
  submittingDiagnosis.value = true;
  errorMessage.value = "";
  try {
    const payload = {
      medical_record_id: Number(diagnosisForm.medical_record_id),
      doctor_name: diagnosisForm.doctor_name,
      diagnosis_result: diagnosisForm.diagnosis_result,
      advice: diagnosisForm.advice || null
    };
    await api.createDiagnosis(payload);
    await loadDiagnoses();
  } catch (error) {
    errorMessage.value = error.message;
  } finally {
    submittingDiagnosis.value = false;
  }
}

async function init() {
  await Promise.all([loadMedicalRecords(), loadDiagnoses()]);
}

onMounted(init);
</script>
