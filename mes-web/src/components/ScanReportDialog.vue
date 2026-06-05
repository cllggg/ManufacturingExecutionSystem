<!--
  ScanReportDialog
  ---------------
  「快捷扫码报工」弹窗：操作工扫码后，自动定位工单、预填数量、一键提交。
  - 视频流区域（调用浏览器原生 BarcodeDetector 解析工单号；不支持时显示提示）
  - 手动输入工单号（扫码枪/外接扫描器都会触发到 input）
  - 自动查询工单详情、班次、剩余计划量
-->
<template>
  <el-dialog
    v-model="visible"
    title="扫码快速报工 / Quick Scan Report"
    width="680px"
    :close-on-click-modal="false"
    :destroy-on-close="true"
    @closed="handleClosed"
  >
    <!-- 步骤条 -->
    <div class="scan-steps">
      <div :class="['step', step >= 1 && 'on', step === 1 && 'active']">
        <span class="dot">1</span><span>扫描 / 输入工单号</span>
      </div>
      <div class="line" :class="step >= 2 && 'on'"></div>
      <div :class="['step', step >= 2 && 'on', step === 2 && 'active']">
        <span class="dot">2</span><span>核对工单 / 填数</span>
      </div>
      <div class="line" :class="step >= 3 && 'on'"></div>
      <div :class="['step', step >= 3 && 'on', step === 3 && 'active']">
        <span class="dot">3</span><span>提交报工</span>
      </div>
    </div>

    <!-- Step 1: Scan / Input -->
    <div v-show="step === 1" class="scan-step">
      <div class="scan-grid">
        <div class="scan-video-wrap">
          <video ref="videoRef" class="scan-video" playsinline muted></video>
          <div class="scan-overlay">
            <div class="scan-line"></div>
            <div class="scan-corners">
              <span class="c tl"></span><span class="c tr"></span>
              <span class="c bl"></span><span class="c br"></span>
            </div>
            <div v-if="!cameraOn" class="scan-tip">
              <el-icon><Camera /></el-icon>
              <p>点击下方"开启摄像头"使用扫码</p>
            </div>
          </div>
          <div class="scan-actions">
            <el-button v-if="!cameraOn" type="primary" :icon="VideoCamera" @click="startCamera">
              开启摄像头
            </el-button>
            <el-button v-else type="danger" plain :icon="VideoPause" @click="stopCamera">
              关闭摄像头
            </el-button>
            <span class="scan-support" v-if="cameraOn && !barcodeSupported">
              <el-text type="warning" size="small">当前浏览器不支持扫码识别，请使用手动输入</el-text>
            </span>
          </div>
        </div>

        <div class="scan-input-wrap">
          <el-alert type="info" :closable="false" style="margin-bottom: 12px">
            <template #title>
              <span style="font-weight:600">手动输入 / 扫码枪</span>
            </template>
            扫描枪会自动填入并触发查询。
          </el-alert>
          <el-input
            ref="inputRef"
            v-model="workOrderNo"
            placeholder="请输入或扫描工单号 (如: WO20260601-L01-001)"
            size="large"
            clearable
            @keyup.enter="onManualLookup"
          >
            <template #prefix>
              <el-icon><Document /></el-icon>
            </template>
            <template #append>
              <el-button type="primary" @click="onManualLookup">查询</el-button>
            </template>
          </el-input>

          <div class="scan-history" v-if="recentWO.length">
            <div class="sh-title">最近工单</div>
            <div class="sh-list">
              <el-tag
                v-for="(item, i) in recentWO"
                :key="i"
                class="sh-tag"
                effect="plain"
                @click="workOrderNo = item; onManualLookup()"
              >
                {{ item }}
              </el-tag>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Step 2: Confirm & Fill -->
    <div v-show="step === 2" class="scan-step" v-loading="loadingWO">
      <el-empty v-if="!currentWO" description="未找到该工单号" />
      <template v-else>
        <el-descriptions :column="2" border size="default" class="wo-desc">
          <el-descriptions-item label="工单号">{{ currentWO.workOrderNo }}</el-descriptions-item>
          <el-descriptions-item label="产品">{{ currentWO.productName }}</el-descriptions-item>
          <el-descriptions-item label="产线">{{ currentWO.lineName || lineName }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="woStatusType(currentWO.status)" effect="dark" size="small">
              {{ woStatusText(currentWO.status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="计划数量">{{ fmtQty(currentWO.planQty) }}</el-descriptions-item>
          <el-descriptions-item label="已报工">
            <span style="color:#67c23a">{{ fmtQty(currentWO.reportedQty) }}</span>
            <span style="color:#909399;margin-left:4px">/ 剩余 {{ fmtQty(remainingQty) }}</span>
          </el-descriptions-item>
        </el-descriptions>

        <el-form :model="form" :rules="formRules" ref="formRef" label-width="92px" class="report-form">
          <el-row :gutter="12">
            <el-col :span="12">
              <el-form-item label="报工数量" prop="reportQty">
                <el-input-number v-model="form.reportQty" :min="0" :max="9999" :step="1" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="合格品" prop="goodQty">
                <el-input-number v-model="form.goodQty" :min="0" :max="form.reportQty" :step="1" style="width:100%" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="不良品">
            <el-input-number v-model="form.defectQty" :min="0" :max="form.reportQty" :step="1" style="width:100%" disabled />
            <span class="form-hint">不合格 = 报工数 - 合格品</span>
          </el-form-item>
          <el-form-item label="备注">
            <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="可填写班次、设备、首件/末件等" />
          </el-form-item>
        </el-form>
      </template>
    </div>

    <!-- Step 3: Done -->
    <div v-show="step === 3" class="scan-step scan-success">
      <el-result icon="success" :title="`报工成功`" :subtitle="`工单 ${currentWO?.workOrderNo} 已新增报工 ${form.reportQty} 件`">
        <template #extra>
          <el-button type="primary" @click="continueReport">继续报工</el-button>
          <el-button @click="visible = false">关闭</el-button>
        </template>
      </el-result>
    </div>

    <template #footer>
      <div v-if="step === 1">
        <el-button @click="visible = false">取消</el-button>
      </div>
      <div v-else-if="step === 2">
        <el-button @click="step = 1">返回扫描</el-button>
        <el-button type="primary" :loading="submitting" :disabled="!currentWO" @click="onSubmit">
          提交报工
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, watch, nextTick, computed, onUnmounted } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import {
  Document, VideoCamera, VideoPause, Camera
} from '@element-plus/icons-vue'
import { workOrderApi, reportApi } from '@/api'
import { userStore } from '@/store/user'
import { fmtQty } from '@/utils/number-format'

const props = defineProps<{ modelValue: boolean }>()
const emit = defineEmits<{ (e: 'update:modelValue', v: boolean): void; (e: 'success'): void }>()

const visible = ref(props.modelValue)
watch(() => props.modelValue, v => (visible.value = v))
watch(visible, v => emit('update:modelValue', v))

// ============ 状态 ============
const step = ref<1 | 2 | 3>(1)
const workOrderNo = ref('')
const recentWO = ref<string[]>([])
const currentWO = ref<any>(null)
const loadingWO = ref(false)
const submitting = ref(false)
const formRef = ref<FormInstance>()
const inputRef = ref<any>()

const videoRef = ref<HTMLVideoElement>()
const cameraOn = ref(false)
const barcodeSupported = ref<boolean>(typeof (window as any).BarcodeDetector !== 'undefined')
let stream: MediaStream | null = null
let detectorTimer: number | null = null

const employeeId = computed(() => userStore.current?.employeeId || 0)
const lineId = computed(() => userStore.current?.lineId || 0)
// 取当前用户的产线名称（userStore 注入过 master 缓存时优先），其次回退到工单上的产线名
const lineName = computed(() => {
  const cached = localStorage.getItem('mes:user:master')
  if (cached) {
    try { const m = JSON.parse(cached); if (m?.lineName) return m.lineName } catch { /* ignore */ }
  }
  return currentWO.value?.lineName || ''
})

const form = reactive({
  reportQty: 10,
  goodQty: 10,
  defectQty: 0,
  remark: ''
})
const formRules: FormRules = {
  reportQty: [{ required: true, message: '请填写报工数量', trigger: 'blur' }],
  goodQty: [{ required: true, message: '请填写合格品', trigger: 'blur' }]
}

const remainingQty = computed(() => {
  if (!currentWO.value) return 0
  return Math.max(0, (currentWO.value.planQty || 0) - (currentWO.value.reportedQty || 0))
})

watch(() => form.reportQty, v => {
  if (v < 0) form.reportQty = 0
  if (form.goodQty > v) form.goodQty = v
  form.defectQty = Math.max(0, v - form.goodQty)
})
watch(() => form.goodQty, v => {
  if (v < 0) form.goodQty = 0
  if (v > form.reportQty) form.goodQty = form.reportQty
  form.defectQty = Math.max(0, form.reportQty - v)
})

// ============ 工具 ============
const woStatusType = (s: string) => ({
  released: 'info', in_process: 'primary', paused: 'warning',
  completed: 'success', closed: 'info', cancelled: 'danger', draft: ''
} as any)[s] || ''
const woStatusText = (s: string) => ({
  released: '已下发', in_process: '生产中', paused: '已暂停',
  completed: '已完工', closed: '已关闭', cancelled: '已取消', draft: '草稿'
} as any)[s] || s

// ============ 摄像头扫码 ============
async function startCamera() {
  try {
    stream = await navigator.mediaDevices.getUserMedia({
      video: { facingMode: { ideal: 'environment' } }, audio: false
    })
    if (videoRef.value) {
      videoRef.value.srcObject = stream
      await videoRef.value.play()
    }
    cameraOn.value = true
    if (barcodeSupported.value) startDetectionLoop()
  } catch (e) {
    ElMessage.warning('无法访问摄像头，请使用手动输入或扫码枪')
    cameraOn.value = false
  }
}

function stopCamera() {
  if (detectorTimer) { clearInterval(detectorTimer); detectorTimer = null }
  if (stream) { stream.getTracks().forEach(t => t.stop()); stream = null }
  if (videoRef.value) videoRef.value.srcObject = null
  cameraOn.value = false
}

function startDetectionLoop() {
  const Detector = (window as any).BarcodeDetector
  if (!Detector) return
  const detector = new Detector({ formats: ['qr_code', 'code_128', 'code_39', 'ean_13'] })
  detectorTimer = window.setInterval(async () => {
    if (!videoRef.value || videoRef.value.readyState < 2) return
    try {
      const codes = await detector.detect(videoRef.value)
      if (codes && codes.length) {
        const raw = (codes[0].rawValue || '').trim()
        // 提取工单号（兼容前缀/JSON）
        const match = raw.match(/WO\d{8}-[A-Z0-9]+-\d{3}/)
        const target = match ? match[0] : raw
        if (target && target !== workOrderNo.value) {
          workOrderNo.value = target
          stopCamera()
          await onManualLookup()
        }
      }
    } catch { /* ignore */ }
  }, 600)
}

// ============ 查询 / 提交 ============
async function onManualLookup() {
  const no = workOrderNo.value.trim()
  if (!no) { ElMessage.warning('请先输入或扫描工单号'); return }
  loadingWO.value = true
  try {
    const r: any = await workOrderApi.page({ pageNo: 1, pageSize: 1, keyword: no })
    const list = r.data?.data?.records || []
    if (!list.length) {
      ElMessage.error('未找到该工单，请确认工单号')
      currentWO.value = null
      return
    }
    currentWO.value = list[0]
    if (!currentWO.value.lineId && lineId.value) currentWO.value.lineId = lineId.value
    // 预填一个合理的报工数：剩余计划量 或 10
    form.reportQty = Math.min(10, remainingQty.value) || 1
    form.goodQty = form.reportQty
    form.defectQty = 0
    form.remark = ''
    // 保存到历史
    if (!recentWO.value.includes(no)) {
      recentWO.value = [no, ...recentWO.value].slice(0, 5)
    }
    step.value = 2
  } catch (e) {
    currentWO.value = null
  } finally {
    loadingWO.value = false
  }
}

async function onSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  if (!currentWO.value) return
  if (form.reportQty > remainingQty.value) {
    ElMessage.warning(`报工数量不能超过剩余计划量 (${remainingQty.value})`)
    return
  }
  submitting.value = true
  try {
    await reportApi.submit({
      workOrderId: currentWO.value.id,
      employeeId: employeeId.value,
      reportQty: form.reportQty,
      goodQty: form.goodQty,
      defectQty: form.defectQty,
      lineId: currentWO.value.lineId || lineId.value,
      remark: form.remark
    })
    step.value = 3
    emit('success')
  } catch (e: any) {
    // 错误由拦截器统一提示
  } finally {
    submitting.value = false
  }
}

function continueReport() {
  // 连续报工：清空但保留工单号
  form.reportQty = Math.min(10, remainingQty.value) || 1
  form.goodQty = form.reportQty
  form.defectQty = 0
  form.remark = ''
  step.value = 2
}

function handleClosed() {
  stopCamera()
  step.value = 1
  workOrderNo.value = ''
  currentWO.value = null
  form.reportQty = 10; form.goodQty = 10; form.defectQty = 0; form.remark = ''
}

onUnmounted(stopCamera)
</script>

<style scoped>
.scan-steps {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0;
  margin-bottom: 20px;
  padding: 12px 0;
  background: linear-gradient(90deg, #f0f4fa, #e7eef9, #f0f4fa);
  border-radius: 8px;
}
.step {
  display: flex; align-items: center; gap: 6px;
  color: #909399; font-size: 13px; font-weight: 500;
  transition: color 0.3s;
}
.step.on { color: var(--el-color-primary); }
.step.active { color: var(--el-color-primary); font-weight: 700; }
.step .dot {
  display: inline-flex; align-items: center; justify-content: center;
  width: 22px; height: 22px; border-radius: 50%;
  background: #c0c4cc; color: #fff; font-size: 12px;
  transition: all 0.3s;
}
.step.on .dot { background: var(--el-color-primary); }
.step.active .dot { box-shadow: 0 0 0 4px rgba(64,158,255,.15); }
.scan-steps .line {
  width: 60px; height: 2px; background: #dcdfe6; margin: 0 8px;
  transition: background 0.3s;
}
.scan-steps .line.on { background: var(--el-color-primary); }

.scan-step { min-height: 360px; }
.scan-grid {
  display: grid; grid-template-columns: 1fr 1fr; gap: 18px;
}
.scan-video-wrap {
  position: relative; background: #0c1a2b; border-radius: 8px;
  aspect-ratio: 4/3; overflow: hidden;
}
.scan-video { width: 100%; height: 100%; object-fit: cover; }
.scan-overlay {
  position: absolute; inset: 0; display: flex; align-items: center; justify-content: center;
  pointer-events: none;
}
.scan-tip { color: #fff; text-align: center; opacity: 0.85; }
.scan-tip .el-icon { font-size: 36px; }
.scan-tip p { font-size: 12px; margin-top: 6px; }
.scan-line {
  position: absolute; left: 12%; right: 12%; top: 12%; height: 2px;
  background: linear-gradient(90deg, transparent, #409eff, transparent);
  animation: scanline 2.2s ease-in-out infinite;
}
@keyframes scanline {
  0%   { transform: translateY(0); opacity: 0.6; }
  50%  { transform: translateY(150px); opacity: 1; }
  100% { transform: translateY(0); opacity: 0.6; }
}
.scan-corners { position: absolute; inset: 12%; }
.scan-corners .c {
  position: absolute; width: 22px; height: 22px;
  border: 2px solid #409eff;
}
.scan-corners .c.tl { top:0; left:0; border-right:none; border-bottom:none; }
.scan-corners .c.tr { top:0; right:0; border-left:none; border-bottom:none; }
.scan-corners .c.bl { bottom:0; left:0; border-right:none; border-top:none; }
.scan-corners .c.br { bottom:0; right:0; border-left:none; border-top:none; }
.scan-actions {
  position: absolute; left: 0; right: 0; bottom: 8px;
  display: flex; justify-content: center; align-items: center; gap: 8px;
  z-index: 2;
}
.scan-support { background: rgba(0,0,0,.6); padding: 2px 6px; border-radius: 4px; }

.scan-input-wrap { display: flex; flex-direction: column; }
.scan-history { margin-top: 14px; }
.sh-title { font-size: 12px; color: #909399; margin-bottom: 6px; }
.sh-list { display: flex; flex-wrap: wrap; gap: 6px; }
.sh-tag { cursor: pointer; }

.wo-desc { margin-bottom: 16px; }
.report-form { padding: 8px 4px; }
.form-hint { font-size: 12px; color: #909399; margin-left: 8px; }
.scan-success { display: flex; align-items: center; justify-content: center; min-height: 360px; }
</style>
