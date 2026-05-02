<template>
  <el-row :gutter="16">
    <el-col :xs="24" :lg="12">
      <el-card shadow="never">
        <template #header>
          <div style="display: flex; justify-content: space-between; align-items: center">
            <div>
              <div style="font-weight: 700">员工管理</div>
              <div style="margin-top: 6px; font-size: 12px; color: var(--el-text-color-secondary)">
                创建/停用/启用员工账号
              </div>
            </div>
            <el-button :loading="loadingStaff" @click="loadStaff">刷新</el-button>
          </div>
        </template>

        <el-form label-position="top">
          <el-row :gutter="12">
            <el-col :span="12">
              <el-form-item label="用户名">
                <el-input v-model.trim="createForm.username" placeholder="如 staff_001" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="密码">
                <el-input v-model="createForm.password" type="password" show-password placeholder="至少 6 位" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-button type="primary" :loading="creating" @click="createStaff">创建员工</el-button>
          <el-alert v-if="staffError" type="error" :closable="false" :title="staffError" style="margin-top: 10px" />
        </el-form>

        <el-table :data="staffList" style="width: 100%; margin-top: 12px" size="small">
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="username" label="用户名" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? "启用" : "已停用" }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="240">
            <template #default="{ row }">
              <el-button
                v-if="row.enabled"
                type="danger"
                size="small"
                :loading="actingId === row.id"
                @click="disableStaff(row)"
              >
                停用
              </el-button>
              <el-button
                v-else
                type="success"
                size="small"
                :loading="actingId === row.id"
                @click="enableStaff(row)"
              >
                启用
              </el-button>
              <el-button
                v-if="!row.enabled"
                type="danger"
                plain
                size="small"
                :loading="actingId === row.id"
                @click="deleteStaff(row)"
              >
                彻底删除
              </el-button>
              <el-button size="small" @click="setLogKeyword(row.username)">看记录</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </el-col>

    <el-col :xs="24" :lg="12">
      <el-card shadow="never">
        <template #header>
          <div>
            <div style="font-weight: 700">员工操作记录</div>
            <div style="margin-top: 6px; font-size: 12px; color: var(--el-text-color-secondary)">
              记录员工在系统里的写操作（非 GET 请求）
            </div>
          </div>
        </template>

        <el-form label-position="top">
          <el-row :gutter="12">
            <el-col :span="12">
              <el-form-item label="员工用户名筛选">
                <el-input v-model.trim="logKeyword" placeholder="输入用户名关键字" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="每页条数">
                <el-select v-model="logSize" style="width: 100%">
                  <el-option :value="20" label="20" />
                  <el-option :value="50" label="50" />
                  <el-option :value="100" label="100" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-button type="primary" :loading="loadingLogs" @click="loadLogs(0)">查询</el-button>
          <el-alert v-if="logError" type="error" :closable="false" :title="logError" style="margin-top: 10px" />
        </el-form>

        <el-table :data="logs" style="width: 100%; margin-top: 12px" size="small">
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="actorUsername" label="员工" width="120" />
          <el-table-column prop="action" label="动作" min-width="140" />
          <el-table-column prop="requestMethod" label="方法" width="80" />
          <el-table-column prop="requestPath" label="路径" min-width="180" />
        </el-table>

        <div style="display: flex; justify-content: flex-end; margin-top: 10px">
          <el-pagination
            layout="prev, pager, next, total"
            :page-size="logSize"
            :total="logTotal"
            :current-page="logPage + 1"
            @current-change="onLogPageChange"
          />
        </div>
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup>
import { onMounted, ref } from "vue";
import { ElMessageBox } from "element-plus";

import { api } from "../api";

const staffList = ref([]);
const loadingStaff = ref(false);
const staffError = ref("");
const createForm = ref({ username: "", password: "" });
const creating = ref(false);
const actingId = ref(null);

const logs = ref([]);
const logKeyword = ref("");
const logSize = ref(50);
const logPage = ref(0);
const logTotal = ref(0);
const loadingLogs = ref(false);
const logError = ref("");

async function loadStaff() {
  staffError.value = "";
  loadingStaff.value = true;
  try {
    staffList.value = await api.adminListStaff();
  } catch (err) {
    staffError.value = err?.message || "加载失败";
  } finally {
    loadingStaff.value = false;
  }
}

async function createStaff() {
  staffError.value = "";
  if (!createForm.value.username || !createForm.value.password) {
    staffError.value = "请输入用户名和密码";
    return;
  }
  if (createForm.value.password.length < 6) {
    staffError.value = "密码至少 6 位";
    return;
  }
  creating.value = true;
  try {
    await api.adminCreateStaff({
      username: createForm.value.username,
      password: createForm.value.password
    });
    createForm.value.password = "";
    await loadStaff();
  } catch (err) {
    staffError.value = err?.message || "创建失败";
  } finally {
    creating.value = false;
  }
}

async function disableStaff(item) {
  actingId.value = item.id;
  staffError.value = "";
  try {
    await api.adminDisableStaff(item.id);
    await loadStaff();
  } catch (err) {
    staffError.value = err?.message || "操作失败";
  } finally {
    actingId.value = null;
  }
}

async function enableStaff(item) {
  actingId.value = item.id;
  staffError.value = "";
  try {
    await api.adminEnableStaff(item.id);
    await loadStaff();
  } catch (err) {
    staffError.value = err?.message || "操作失败";
  } finally {
    actingId.value = null;
  }
}

async function deleteStaff(item) {
  await ElMessageBox.confirm(
    `确认彻底删除员工账号 "${item.username}" 吗？此操作不可恢复，并会删除该员工的操作记录。`,
    "危险操作",
    {
      type: "warning",
      confirmButtonText: "删除",
      cancelButtonText: "取消"
    }
  );
  actingId.value = item.id;
  staffError.value = "";
  try {
    await api.adminDeleteStaff(item.id);
    await loadStaff();
    if (logKeyword.value === item.username) {
      await loadLogs(0);
    }
  } catch (err) {
    staffError.value = err?.message || "删除失败";
  } finally {
    actingId.value = null;
  }
}

function setLogKeyword(username) {
  logKeyword.value = username || "";
  loadLogs(0);
}

async function loadLogs(page) {
  logError.value = "";
  loadingLogs.value = true;
  try {
    const data = await api.adminListStaffLogs({
      q: logKeyword.value || undefined,
      page,
      size: logSize.value
    });
    logs.value = data.content || [];
    logPage.value = data.page || 0;
    logTotal.value = data.total || 0;
  } catch (err) {
    logError.value = err?.message || "加载失败";
  } finally {
    loadingLogs.value = false;
  }
}

function onLogPageChange(page) {
  loadLogs(Math.max(Number(page) - 1, 0));
}

onMounted(() => {
  loadStaff();
  loadLogs(0);
});
</script>
