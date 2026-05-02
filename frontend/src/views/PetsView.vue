<template>
  <el-row :gutter="16">
    <el-col :xs="24" :lg="10">
      <el-card shadow="never">
        <template #header>
          <div style="display: flex; justify-content: space-between; align-items: center">
            <div style="font-weight: 700">{{ editId ? "编辑宠物档案" : "新建宠物档案" }}</div>
            <el-button @click="resetForm">重置</el-button>
          </div>
        </template>

        <el-form label-position="top">
          <el-row :gutter="12">
            <el-col :span="12">
              <el-form-item label="宠物名称 *">
                <el-input v-model="form.name" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="物种">
                <el-select v-model="form.species" style="width: 100%">
                  <el-option value="unknown" label="unknown" />
                  <el-option value="cat" label="cat" />
                  <el-option value="dog" label="dog" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="品种">
                <el-input v-model="form.breed" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="性别">
                <el-select v-model="form.gender" style="width: 100%">
                  <el-option value="" label="未填写" />
                  <el-option value="male" label="male" />
                  <el-option value="female" label="female" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="出生日期">
                <el-date-picker v-model="form.birth_date" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="主人姓名 *">
                <el-input v-model="form.owner_name" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="主人电话">
                <el-input v-model="form.owner_phone" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="备注">
                <el-input v-model="form.notes" type="textarea" :rows="3" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-alert v-if="formError" type="error" :closable="false" :title="formError" style="margin-bottom: 10px" />

          <el-button type="primary" :loading="submitting" @click="submitPet">
            {{ editId ? "保存修改" : "创建档案" }}
          </el-button>
        </el-form>
      </el-card>
    </el-col>

    <el-col :xs="24" :lg="14">
      <el-card shadow="never">
        <template #header>
          <div style="display: flex; justify-content: space-between; align-items: center">
            <div style="font-weight: 700">宠物档案列表</div>
            <el-button type="primary" :loading="loading" @click="loadPets">查询</el-button>
          </div>
        </template>

        <el-form :inline="true" label-position="top">
          <el-form-item label="搜索">
            <el-input v-model="keyword" placeholder="按宠物名/主人名/品种搜索" clearable style="width: 280px" />
          </el-form-item>
        </el-form>

        <el-alert v-if="listError" type="error" :closable="false" :title="listError" style="margin-bottom: 10px" />

        <el-table :data="pets" style="width: 100%" size="small">
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="name" label="宠物" min-width="120" />
          <el-table-column label="物种/品种" min-width="160">
            <template #default="{ row }">{{ row.species }} / {{ row.breed || "-" }}</template>
          </el-table-column>
          <el-table-column label="主人" min-width="180">
            <template #default="{ row }">{{ row.owner_name }} {{ row.owner_phone || "" }}</template>
          </el-table-column>
          <el-table-column label="更新时间" min-width="150">
            <template #default="{ row }">{{ formatDateTime(row.updated_at) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="170">
            <template #default="{ row }">
              <el-button size="small" @click="startEdit(row)">编辑</el-button>
              <el-button type="danger" size="small" plain @click="removePet(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-empty v-if="pets.length === 0" description="暂无数据" style="padding: 18px 0" />
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup>
import { onMounted, reactive, ref } from "vue";
import { ElMessageBox } from "element-plus";

import { api } from "../api";
import { formatDateTime } from "../utils/format";

const loading = ref(false);
const submitting = ref(false);
const listError = ref("");
const formError = ref("");
const keyword = ref("");
const pets = ref([]);
const editId = ref(null);

const form = reactive({
  name: "",
  species: "unknown",
  breed: "",
  gender: "",
  birth_date: null,
  owner_name: "",
  owner_phone: "",
  notes: ""
});

function resetForm() {
  editId.value = null;
  form.name = "";
  form.species = "unknown";
  form.breed = "";
  form.gender = "";
  form.birth_date = null;
  form.owner_name = "";
  form.owner_phone = "";
  form.notes = "";
  formError.value = "";
}

function startEdit(item) {
  editId.value = item.id;
  form.name = item.name || "";
  form.species = item.species || "unknown";
  form.breed = item.breed || "";
  form.gender = item.gender || "";
  form.birth_date = item.birth_date || null;
  form.owner_name = item.owner_name || "";
  form.owner_phone = item.owner_phone || "";
  form.notes = item.notes || "";
}


async function loadPets() {
  loading.value = true;
  listError.value = "";
  try {
    const params = {};
    if (keyword.value.trim()) {
      params.q = keyword.value.trim();
    }
    pets.value = await api.listPets(params);
  } catch (error) {
    listError.value = error.message;
  } finally {
    loading.value = false;
  }
}

async function submitPet() {
  if (!form.name.trim()) {
    formError.value = "请填写宠物名称";
    return;
  }
  if (!form.owner_name.trim()) {
    formError.value = "请填写主人姓名";
    return;
  }

  submitting.value = true;
  formError.value = "";
  const payload = {
    name: form.name.trim(),
    species: form.species,
    breed: form.breed.trim() || null,
    gender: form.gender || null,
    birth_date: form.birth_date || null,
    owner_name: form.owner_name.trim(),
    owner_phone: form.owner_phone.trim() || null,
    notes: form.notes.trim() || null
  };
  try {
    if (editId.value) {
      await api.updatePet(editId.value, payload);
    } else {
      await api.createPet(payload);
    }
    resetForm();
    await loadPets();
  } catch (error) {
    formError.value = error.message;
  } finally {
    submitting.value = false;
  }
}

async function removePet(id) {
  await ElMessageBox.confirm(`确认删除宠物档案 #${id} 吗？`, "提示", {
    type: "warning",
    confirmButtonText: "删除",
    cancelButtonText: "取消"
  });
  try {
    await api.deletePet(id);
    await loadPets();
  } catch (error) {
    listError.value = error.message;
  }
}

onMounted(loadPets);
</script>
