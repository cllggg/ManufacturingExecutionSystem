<template>
  <div class="master-data-page">
    <!-- 页面一级标题 -->
    <div class="page-header">
      <div class="bilingual-title lg">
        <span class="divider" />
        <span class="zh">基础资料</span>
        <span class="en">Master Data</span>
      </div>
      <p class="page-desc">统一维护产品 / 工序 / 产线 / 设备 / 人员 / 不良代码 / 班组，支持 CSV 导入导出</p>
    </div>

    <!-- 操作指引 -->
    <el-alert
      title="基础资料管理：统一管理系统的基础数据，包括产品、工序、产线、设备、不良代码和人员信息。切换Tab查看不同类型资料，支持增删改操作。"
      type="info"
      show-icon
      :closable="true"
      class="guide-banner"
    />

    <el-tabs v-model="activeTab" type="border-card" @tab-change="handleTabChange">
      <!-- 产品资料 -->
      <el-tab-pane :label="`产品资料 (${products.length})`" name="product">
        <div class="tab-toolbar">
          <el-input v-model="productKeyword" placeholder="搜索产品名称/编码" style="width: 240px;" clearable @input="filterProducts" />
          <el-button icon="Download" @click="onExport('product')">导出</el-button>
          <el-button icon="DocumentCopy" @click="onDownloadTemplate('product')">模板</el-button>
          <el-upload :show-file-list="false" accept=".csv" :before-upload="(f: File) => onBeforeImport('product', f)" style="display:inline-block">
            <el-button icon="Upload">导入</el-button>
          </el-upload>
          <el-button type="primary" icon="Plus" @click="openDialog('product')">新增产品</el-button>
        </div>
        <el-table :data="filteredProducts" v-loading="loading" stripe empty-text="暂无产品资料">
          <el-table-column prop="code" label="编码" width="150" />
          <el-table-column prop="name" label="名称" min-width="160" />
          <el-table-column prop="spec" label="规格" width="200" />
          <el-table-column prop="unit" label="单位" width="80" />
          <el-table-column prop="status" label="状态" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 'active' ? 'success' : 'danger'" size="small" effect="light">
                {{ row.status === 'active' ? '启用' : '停用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="{ row }">
              <el-button text type="primary" @click="openDialog('product', row)">编辑</el-button>
              <el-button text type="danger" @click="handleDelete('product', row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loading && filteredProducts.length === 0" description="暂无产品数据" />
      </el-tab-pane>

      <!-- 工序 -->
      <el-tab-pane :label="`工序 (${operations.length})`" name="operation">
        <div class="tab-toolbar">
          <el-input v-model="opKeyword" placeholder="搜索工序名称/编码" style="width: 240px;" clearable @input="filterOperations" />
          <el-button icon="Download" @click="onExport('operation')">导出</el-button>
          <el-button icon="DocumentCopy" @click="onDownloadTemplate('operation')">模板</el-button>
          <el-upload :show-file-list="false" accept=".csv" :before-upload="(f: File) => onBeforeImport('operation', f)" style="display:inline-block">
            <el-button icon="Upload">导入</el-button>
          </el-upload>
          <el-button type="primary" icon="Plus" @click="openDialog('operation')">新增工序</el-button>
        </div>
        <el-table :data="filteredOperations" v-loading="loading" stripe empty-text="暂无工序数据">
          <el-table-column prop="code" label="编码" width="150" />
          <el-table-column prop="name" label="名称" min-width="160" />
          <el-table-column prop="standardTime" label="标准工时(分钟)" width="140" align="right" />
          <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="{ row }">
              <el-button text type="primary" @click="openDialog('operation', row)">编辑</el-button>
              <el-button text type="danger" @click="handleDelete('operation', row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loading && filteredOperations.length === 0" description="暂无工序数据" />
      </el-tab-pane>

      <!-- 产线 -->
      <el-tab-pane :label="`产线 (${lines.length})`" name="line">
        <div class="tab-toolbar">
          <el-button icon="Download" @click="onExport('line')">导出</el-button>
          <el-button icon="DocumentCopy" @click="onDownloadTemplate('line')">模板</el-button>
          <el-upload :show-file-list="false" accept=".csv" :before-upload="(f: File) => onBeforeImport('line', f)" style="display:inline-block">
            <el-button icon="Upload">导入</el-button>
          </el-upload>
          <el-button type="primary" icon="Plus" @click="openDialog('line')">新增产线</el-button>
        </div>
        <el-table :data="lines" v-loading="loading" stripe empty-text="暂无产线数据">
          <el-table-column prop="code" label="编码" width="150" />
          <el-table-column prop="name" label="名称" min-width="200" />
          <el-table-column prop="type" label="类型" width="100" />
          <el-table-column prop="status" label="状态" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 'active' ? 'success' : 'danger'" size="small" effect="light">
                {{ row.status === 'active' ? '启用' : '停用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="{ row }">
              <el-button text type="primary" @click="openDialog('line', row)">编辑</el-button>
              <el-button text type="danger" @click="handleDelete('line', row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 设备 -->
      <el-tab-pane :label="`设备 (${equipmentList.length})`" name="equipment">
        <div class="tab-toolbar">
          <el-button icon="Download" @click="onExport('equipment')">导出</el-button>
          <el-button icon="DocumentCopy" @click="onDownloadTemplate('equipment')">模板</el-button>
          <el-upload :show-file-list="false" accept=".csv" :before-upload="(f: File) => onBeforeImport('equipment', f)" style="display:inline-block">
            <el-button icon="Upload">导入</el-button>
          </el-upload>
          <el-button type="primary" icon="Plus" @click="openDialog('equipment')">新增设备</el-button>
        </div>
        <el-table :data="equipmentList" v-loading="loading" stripe empty-text="暂无设备数据">
          <el-table-column prop="code" label="编码" width="150" />
          <el-table-column prop="name" label="名称" min-width="160" />
          <el-table-column prop="model" label="型号" width="150" />
          <el-table-column label="所属产线" width="120">
            <template #default="{ row }">
              {{ lineNameMap[row.lineId] || ('ID:' + row.lineId) }}
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="equipmentStatusTag(row.status)" size="small" effect="light">
                {{ equipmentStatusLabel(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="{ row }">
              <el-button text type="primary" @click="openDialog('equipment', row)">编辑</el-button>
              <el-button text type="danger" @click="handleDelete('equipment', row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 不良代码 -->
      <el-tab-pane :label="`不良代码 (${defectCodes.length})`" name="defect">
        <div class="tab-toolbar">
          <el-button icon="Download" @click="onExport('defect')">导出</el-button>
          <el-button icon="DocumentCopy" @click="onDownloadTemplate('defect')">模板</el-button>
          <el-upload :show-file-list="false" accept=".csv" :before-upload="(f: File) => onBeforeImport('defect', f)" style="display:inline-block">
            <el-button icon="Upload">导入</el-button>
          </el-upload>
          <el-button type="primary" icon="Plus" @click="openDialog('defect')">新增不良代码</el-button>
        </div>
        <el-table :data="defectCodes" v-loading="loading" stripe empty-text="暂无不良代码">
          <el-table-column prop="code" label="编码" width="150" />
          <el-table-column prop="name" label="名称" min-width="200" />
          <el-table-column prop="category" label="分类" width="120" />
          <el-table-column prop="status" label="状态" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 'active' ? 'success' : 'danger'" size="small" effect="light">
                {{ row.status === 'active' ? '启用' : '停用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="{ row }">
              <el-button text type="primary" @click="openDialog('defect', row)">编辑</el-button>
              <el-button text type="danger" @click="handleDelete('defect', row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 人员 -->
      <el-tab-pane :label="`人员 (${employees.length})`" name="employee">
        <div class="tab-toolbar">
          <el-input v-model="empKeyword" placeholder="搜索姓名/工号" style="width: 240px;" clearable @input="filterEmployees" />
          <el-button type="primary" icon="Plus" @click="openDialog('employee')">新增人员</el-button>
        </div>
        <el-table :data="filteredEmployees" v-loading="loading" stripe empty-text="暂无人员数据">
          <el-table-column prop="code" label="工号" width="120" />
          <el-table-column prop="name" label="姓名" width="120" />
          <el-table-column label="班组" width="120">
            <template #default="{ row }">
              {{ teamNameMap[row.teamId] || ('ID:' + row.teamId) }}
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="{ row }">
              <el-button text type="primary" @click="openDialog('employee', row)">编辑</el-button>
              <el-button text type="danger" @click="handleDelete('employee', row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- V3.10 班组 -->
      <el-tab-pane :label="`班组 (${teamList.length})`" name="team">
        <div class="tab-toolbar">
          <el-button type="primary" icon="Plus" @click="openTeamDialog()">新增班组</el-button>
        </div>
        <el-table :data="teamList" v-loading="loading" stripe empty-text="暂无班组数据">
          <el-table-column prop="code" label="编码" width="150" />
          <el-table-column prop="name" label="名称" min-width="160" />
          <el-table-column label="所属产线" width="160">
            <template #default="{ row }">
              {{ lineNameMap[row.lineId] || (row.lineId ? 'ID:' + row.lineId : '—') }}
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 'active' ? 'success' : 'danger'" size="small" effect="light">
                {{ row.status === 'active' ? '启用' : '停用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="{ row }">
              <el-button text type="primary" @click="openTeamDialog(row)">编辑</el-button>
              <el-button text type="danger" @click="handleDeleteTeam(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- V3.10 异常类型 -->
      <el-tab-pane :label="`异常类型 (${exceptionTypeList.length})`" name="exceptionType">
        <el-alert
          title="异常类型用于在「异常管理」中分类上报,等级 L1(提示) / L2(一般) / L3(严重) / L4(紧急),可配置超时自动升级时长。"
          type="info" show-icon :closable="false" class="guide-banner" />
        <div class="tab-toolbar">
          <el-button type="primary" icon="Plus" @click="openExceptionTypeDialog()">新增异常类型</el-button>
        </div>
        <el-table :data="exceptionTypeList" v-loading="loading" stripe empty-text="暂无异常类型">
          <el-table-column prop="code" label="编码" width="150" />
          <el-table-column prop="name" label="名称" min-width="160" />
          <el-table-column label="等级" width="100" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.level" :type="exceptionLevelTag(row.level)" size="small" effect="light">
                {{ row.level }}
              </el-tag>
              <span v-else>—</span>
            </template>
          </el-table-column>
          <el-table-column prop="timeoutMinutes" label="超时(分)" width="110" align="right" />
          <el-table-column prop="description" label="说明" min-width="200" show-overflow-tooltip />
          <el-table-column prop="status" label="状态" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 'active' ? 'success' : 'danger'" size="small" effect="light">
                {{ row.status === 'active' ? '启用' : '停用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="{ row }">
              <el-button text type="primary" @click="openExceptionTypeDialog(row)">编辑</el-button>
              <el-button text type="danger" @click="handleDeleteExceptionType(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 工艺路线 (V3.5) -->
      <el-tab-pane :label="`工艺路线 (${routings.length})`" name="routing">
        <el-alert
          title="工艺路线定义产品的工序流转顺序,创建工单时可自动带入。每个产品推荐维护一条主线。"
          type="info" show-icon :closable="false" class="guide-banner" />
        <div class="tab-toolbar">
          <el-input v-model="routingKeyword" placeholder="搜索路线编码/名称" style="width: 240px;" clearable
            @input="filterRoutings" />
          <el-button type="primary" icon="Plus" @click="openRoutingDialog()">新增工艺路线</el-button>
        </div>
        <el-table :data="filteredRoutings" v-loading="loading" stripe empty-text="暂无工艺路线"
          @row-click="(row: any) => openRoutingDialog(row)">
          <el-table-column prop="code" label="路线编码" width="160" />
          <el-table-column prop="name" label="路线名称" min-width="180" show-overflow-tooltip />
          <el-table-column label="关联产品" min-width="180">
            <template #default="{ row }">{{ productName(row.productId) }}</template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 'active' ? 'success' : 'danger'" size="small" effect="light">
                {{ row.status === 'active' ? '启用' : '停用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="description" label="说明" min-width="200" show-overflow-tooltip />
          <el-table-column prop="createdTime" label="创建时间" width="170" />
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="{ row }">
              <el-button text type="primary" @click.stop="openRoutingDialog(row)">编辑</el-button>
              <el-button text type="danger" @click.stop="handleDeleteRouting(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loading && filteredRoutings.length === 0" description="暂无工艺路线数据" />
      </el-tab-pane>
    </el-tabs>

    <!-- 编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="520px" :close-on-click-modal="false" destroy-on-close @keyup.enter="handleSave">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="110px">
        <el-form-item label="编码" prop="code">
          <el-input v-model="form.code" placeholder="请输入编码" />
        </el-form-item>
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入名称" />
        </el-form-item>

        <!-- 产品特有字段 -->
        <template v-if="dialogType === 'product'">
          <el-form-item label="规格" prop="spec">
            <el-input v-model="form.spec" placeholder="如：A4 / 500g" />
          </el-form-item>
          <el-form-item label="单位" prop="unit">
            <el-select v-model="form.unit" style="width: 100%">
              <el-option label="件" value="件" />
              <el-option label="个" value="个" />
              <el-option label="套" value="套" />
              <el-option label="KG" value="KG" />
              <el-option label="M" value="M" />
            </el-select>
          </el-form-item>
        </template>

        <!-- 工序特有字段 -->
        <template v-if="dialogType === 'operation'">
          <el-form-item label="标准工时" prop="standardTime">
            <el-input-number v-model="form.standardTime" :min="0" :precision="1" style="width: 100%" />
          </el-form-item>
          <el-form-item label="描述" prop="description">
            <el-input v-model="form.description" type="textarea" :rows="2" placeholder="工序说明" />
          </el-form-item>
        </template>

        <!-- 产线 -->
        <template v-if="dialogType === 'line'">
          <el-form-item label="类型" prop="type">
            <el-input v-model="form.type" placeholder="如：装配线/喷涂线" />
          </el-form-item>
        </template>

        <!-- 设备 -->
        <template v-if="dialogType === 'equipment'">
          <el-form-item label="型号" prop="model">
            <el-input v-model="form.model" />
          </el-form-item>
          <el-form-item label="所属产线" prop="lineId">
            <el-select v-model="form.lineId" style="width: 100%" filterable>
              <el-option v-for="l in lines" :key="l.id" :label="l.name" :value="l.id" />
            </el-select>
          </el-form-item>
        </template>

        <!-- 不良代码 -->
        <template v-if="dialogType === 'defect'">
          <el-form-item label="分类" prop="category">
            <el-input v-model="form.category" placeholder="如：外观/尺寸/性能" />
          </el-form-item>
        </template>

        <!-- 人员 -->
        <template v-if="dialogType === 'employee'">
          <el-form-item label="班组" prop="teamId">
            <el-select v-model="form.teamId" style="width: 100%" filterable>
              <el-option v-for="t in teams" :key="t.id" :label="t.name" :value="t.id" />
            </el-select>
          </el-form-item>
        </template>

        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="启用" value="active" />
            <el-option label="停用" value="inactive" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>

    <!-- 工艺路线编辑对话框 (V3.5) -->
    <el-dialog v-model="routingDialogVisible" :title="routingDialogTitle" width="880px" :close-on-click-modal="false" destroy-on-close>
      <el-form :model="routingForm" :rules="routingFormRules" ref="routingFormRef" label-width="110px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="路线编码" prop="code">
              <el-input v-model="routingForm.code" placeholder="如：RT-A001" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="路线名称" prop="name">
              <el-input v-model="routingForm.name" placeholder="如：变速箱壳体标准工艺" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="关联产品" prop="productId">
              <el-select v-model="routingForm.productId" placeholder="选择产品" style="width: 100%" filterable>
                <el-option v-for="p in activeProducts" :key="p.id" :label="`${p.code} - ${p.name}`" :value="p.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-radio-group v-model="routingForm.status">
                <el-radio-button value="active">启用</el-radio-button>
                <el-radio-button value="inactive">停用</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="说明">
          <el-input v-model="routingForm.description" type="textarea" :rows="2" />
        </el-form-item>

        <el-divider content-position="left">
          <span style="font-weight: 600;">工序明细</span>
          <el-button text type="primary" size="small" icon="Plus" @click="addRoutingItem" style="margin-left: 12px;">添加工序</el-button>
        </el-divider>

        <el-table :data="routingForm.items" border size="small" empty-text="请添加工序">
          <el-table-column label="序号" width="80" align="center">
            <template #default="{ $index }">{{ $index + 1 }}</template>
          </el-table-column>
          <el-table-column label="工序" min-width="200">
            <template #default="{ row }">
              <el-select v-model="row.operationId" placeholder="选择工序" style="width: 100%" filterable>
                <el-option v-for="op in activeOperations" :key="op.id" :label="`${op.code} - ${op.name}`" :value="op.id" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="标准工时(分)" width="140">
            <template #default="{ row }">
              <el-input-number v-model="row.standardTime" :min="0" :precision="2" :step="1" style="width: 100%" />
            </template>
          </el-table-column>
          <el-table-column label="说明" min-width="180">
            <template #default="{ row }">
              <el-input v-model="row.description" placeholder="工序说明(可选)" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="100" align="center" fixed="right">
            <template #default="{ $index }">
              <el-button text type="danger" @click="removeRoutingItem($index)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div style="margin-top: 12px; color: #909399; font-size: 12px;">
          <el-icon><InfoFilled /></el-icon>
          共 {{ routingForm.items.length }} 道工序,
          累计标准工时 {{ totalStandardTime }} 分钟
          （约 {{ (totalStandardTime / 60).toFixed(2) }} 小时）
        </div>
      </el-form>
      <template #footer>
        <el-button @click="routingDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="routingSaving" @click="handleSaveRouting">保存</el-button>
      </template>
    </el-dialog>

    <!-- V3.10 班组编辑对话框 -->
    <el-dialog v-model="teamDialogVisible" :title="teamDialogTitle" width="520px" :close-on-click-modal="false" destroy-on-close>
      <el-form ref="teamFormRef" :model="teamForm" :rules="teamFormRules" label-width="100px">
        <el-form-item label="编码" prop="code">
          <el-input v-model="teamForm.code" placeholder="如：TEAM-A" />
        </el-form-item>
        <el-form-item label="名称" prop="name">
          <el-input v-model="teamForm.name" placeholder="如：A 班" />
        </el-form-item>
        <el-form-item label="所属产线">
          <el-select v-model="teamForm.lineId" placeholder="(可选) 关联产线" style="width: 100%" clearable filterable>
            <el-option v-for="l in lines" :key="l.id" :label="l.name" :value="l.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="teamForm.status" style="width: 100%">
            <el-option label="启用" value="active" />
            <el-option label="停用" value="inactive" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="teamDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="teamSaving" @click="handleSaveTeam">保存</el-button>
      </template>
    </el-dialog>

    <!-- V3.10 异常类型编辑对话框 -->
    <el-dialog v-model="exceptionTypeDialogVisible" :title="exceptionTypeDialogTitle" width="560px" :close-on-click-modal="false" destroy-on-close>
      <el-form ref="exceptionTypeFormRef" :model="exceptionTypeForm" :rules="exceptionTypeFormRules" label-width="100px">
        <el-form-item label="编码" prop="code">
          <el-input v-model="exceptionTypeForm.code" placeholder="如：EQ-BREAKDOWN" />
        </el-form-item>
        <el-form-item label="名称" prop="name">
          <el-input v-model="exceptionTypeForm.name" placeholder="如：设备故障" />
        </el-form-item>
        <el-form-item label="等级" prop="level">
          <el-select v-model="exceptionTypeForm.level" style="width: 100%">
            <el-option label="L1 提示" value="L1" />
            <el-option label="L2 一般" value="L2" />
            <el-option label="L3 严重" value="L3" />
            <el-option label="L4 紧急" value="L4" />
          </el-select>
        </el-form-item>
        <el-form-item label="超时(分钟)">
          <el-input-number v-model="exceptionTypeForm.timeoutMinutes" :min="0" :step="10" style="width: 100%" />
          <div style="font-size: 12px; color: #999; margin-top: 4px;">超过该时长未关闭将自动升级一级</div>
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="exceptionTypeForm.description" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="exceptionTypeForm.status" style="width: 100%">
            <el-option label="启用" value="active" />
            <el-option label="停用" value="inactive" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="exceptionTypeDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="exceptionTypeSaving" @click="handleSaveExceptionType">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { masterDataApi } from '@/api'
import { exportCsv, exportTemplate, importCsv, type CsvColumn } from '@/utils/csv'
import { InfoFilled } from '@element-plus/icons-vue'

const activeTab = ref('product')
const loading = ref(false)
const products = ref<any[]>([])
const operations = ref<any[]>([])
const lines = ref<any[]>([])
const teams = ref<any[]>([])
const defectCodes = ref<any[]>([])
const employees = ref<any[]>([])
const equipmentList = ref<any[]>([])
// V3.5 工艺路线
const routings = ref<any[]>([])
const routingKeyword = ref('')

// V3.5 派生：仅启用的产品/工序（用于下拉）
const activeProducts = computed(() => products.value.filter((p: any) => p.status === 'active'))
const activeOperations = computed(() => operations.value.filter((o: any) => o.status === 'active'))

const filteredRoutings = computed(() => {
  if (!routingKeyword.value) return routings.value
  const kw = routingKeyword.value.toLowerCase()
  return routings.value.filter((r: any) => r.code?.toLowerCase().includes(kw) || r.name?.toLowerCase().includes(kw))
})

// V3.5 工艺路线 dialog state
const routingDialogVisible = ref(false)
const routingDialogTitle = ref('')
const routingEditingId = ref<number | null>(null)
const routingSaving = ref(false)
const routingFormRef = ref<FormInstance>()
const routingForm = reactive({
  code: '',
  name: '',
  productId: null as number | null,
  status: 'active',
  description: '',
  items: [] as any[]
})
const routingFormRules: FormRules = {
  code: [{ required: true, message: '请输入路线编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入路线名称', trigger: 'blur' }],
  productId: [{ required: true, message: '请选择关联产品', trigger: 'change' }]
}

// ========== V3.10 班组 dialog state ==========
const teamList = ref<any[]>([])
const teamDialogVisible = ref(false)
const teamDialogTitle = ref('')
const teamEditingId = ref<number | null>(null)
const teamSaving = ref(false)
const teamFormRef = ref<FormInstance>()
const teamForm = reactive({
  code: '',
  name: '',
  lineId: null as number | null,
  status: 'active'
})
const teamFormRules: FormRules = {
  code: [{ required: true, message: '请输入班组编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入班组名称', trigger: 'blur' }]
}

// ========== V3.10 异常类型 dialog state ==========
const exceptionTypeList = ref<any[]>([])
const exceptionTypeDialogVisible = ref(false)
const exceptionTypeDialogTitle = ref('')
const exceptionTypeEditingId = ref<number | null>(null)
const exceptionTypeSaving = ref(false)
const exceptionTypeFormRef = ref<FormInstance>()
const exceptionTypeForm = reactive({
  code: '',
  name: '',
  level: 'L2',
  timeoutMinutes: 60,
  description: '',
  status: 'active'
})
const exceptionTypeFormRules: FormRules = {
  code: [{ required: true, message: '请输入异常类型编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入异常类型名称', trigger: 'blur' }],
  level: [{ required: true, message: '请选择等级', trigger: 'change' }]
}
const exceptionLevelTag = (lv: string) => ({ L1: 'info', L2: '', L3: 'warning', L4: 'danger' } as any)[lv] || ''
const totalStandardTime = computed(() =>
  (routingForm.items || []).reduce((s: number, x: any) => s + (Number(x.standardTime) || 0), 0)
)
const productName = (id: number) => {
  if (!id) return '-'
  const p = products.value.find((x: any) => x.id === id)
  return p ? `${p.code} - ${p.name}` : `ID:${id}`
}

const addRoutingItem = () => {
  routingForm.items.push({ operationId: null, standardTime: 0, description: '' })
}
const removeRoutingItem = (i: number) => {
  routingForm.items.splice(i, 1)
}
// V3.3 设备状态机展示
const equipmentStatusLabel = (v: string) => ({
  idle: '空闲', running: '运行中', down: '故障', maintenance: '维修中'
})[v || 'idle'] || (v || '-')
const equipmentStatusTag = (v: string) => ({
  idle: 'info', running: 'success', down: 'danger', maintenance: 'warning'
})[v || 'idle'] || ''

// 搜索关键词
const productKeyword = ref('')
const opKeyword = ref('')
const empKeyword = ref('')

const filteredProducts = computed(() => {
  if (!productKeyword.value) return products.value
  const kw = productKeyword.value.toLowerCase()
  return products.value.filter((p: any) => p.code?.toLowerCase().includes(kw) || p.name?.toLowerCase().includes(kw))
})
const filteredOperations = computed(() => {
  if (!opKeyword.value) return operations.value
  const kw = opKeyword.value.toLowerCase()
  return operations.value.filter((o: any) => o.code?.toLowerCase().includes(kw) || o.name?.toLowerCase().includes(kw))
})
const filteredEmployees = computed(() => {
  if (!empKeyword.value) return employees.value
  const kw = empKeyword.value.toLowerCase()
  return employees.value.filter((e: any) => e.code?.toLowerCase().includes(kw) || e.name?.toLowerCase().includes(kw))
})

// 名称映射
const lineNameMap = computed(() => {
  const map: Record<number, string> = {}
  lines.value.forEach((l: any) => { map[l.id] = l.name })
  return map
})
const teamNameMap = computed(() => {
  const map: Record<number, string> = {}
  teams.value.forEach((t: any) => { map[t.id] = t.name })
  return map
})

// Dialog state
const formRef = ref<FormInstance>()
const dialogVisible = ref(false)
const dialogType = ref('')
const dialogTitle = ref('')
const editingId = ref<number | null>(null)
const saving = ref(false)
const form = reactive<any>({ code: '', name: '', status: 'active' })

const formRules: FormRules = {
  code: [{ required: true, message: '请输入编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }]
}

const loadData = async () => {
  loading.value = true
  try {
    const [prodRes, opRes, lineRes, teamRes, defRes, empRes, eqpRes, rtRes, exTypeRes] = await Promise.allSettled([
      masterDataApi.products({ pageSize: 200 }),
      masterDataApi.operations({ pageSize: 200 }),
      masterDataApi.lines(),
      masterDataApi.teams(),
      masterDataApi.defectCodes(),
      masterDataApi.employees(),
      masterDataApi.equipment(),
      masterDataApi.routings({ pageSize: 200 }),
      masterDataApi.exceptionTypes()
    ])
    products.value = prodRes.status === 'fulfilled' ? (prodRes.value.data.data.records || []) : []
    operations.value = opRes.status === 'fulfilled' ? (opRes.value.data.data.records || []) : []
    lines.value = lineRes.status === 'fulfilled' ? (lineRes.value.data.data || []) : []
    teams.value = teamRes.status === 'fulfilled' ? (teamRes.value.data.data || []) : []
    teamList.value = teams.value // V3.10 班组 Tab 数据源
    defectCodes.value = defRes.status === 'fulfilled' ? (defRes.value.data.data || []) : []
    employees.value = empRes.status === 'fulfilled' ? (empRes.value.data.data || []) : []
    equipmentList.value = eqpRes.status === 'fulfilled' ? (eqpRes.value.data.data || []) : []
    routings.value = rtRes.status === 'fulfilled' ? (rtRes.value.data.data.records || []) : []
    exceptionTypeList.value = exTypeRes.status === 'fulfilled' ? (exTypeRes.value.data.data || []) : []
  } catch {
    /* 所有子接口已用 allSettled 隔离错误 */
  } finally {
    loading.value = false
  }
}

const handleTabChange = () => {
  // 每次切换Tab重置该Tab的关键词
}

const filterProducts = () => {}
const filterOperations = () => {}
const filterEmployees = () => {}
const filterRoutings = () => {}

// ========== V3.5 工艺路线 handlers ==========
const openRoutingDialog = async (row?: any) => {
  routingEditingId.value = row?.id || null
  routingDialogTitle.value = row ? '编辑工艺路线' : '新增工艺路线'
  // reset
  routingForm.code = ''
  routingForm.name = ''
  routingForm.productId = null
  routingForm.status = 'active'
  routingForm.description = ''
  routingForm.items = []
  if (row) {
    routingForm.code = row.code || ''
    routingForm.name = row.name || ''
    routingForm.productId = row.productId || null
    routingForm.status = row.status || 'active'
    routingForm.description = row.description || ''
    // 加载明细
    try {
      const res = await masterDataApi.listRoutingItems(row.id)
      routingForm.items = (res.data.data || []).map((x: any) => ({
        operationId: x.operationId,
        standardTime: x.standardTime,
        description: x.description
      }))
    } catch {
      routingForm.items = []
    }
  }
  routingDialogVisible.value = true
}

const handleSaveRouting = async () => {
  const valid = await routingFormRef.value?.validate().catch(() => false)
  if (!valid) return
  if (!routingForm.items.length) {
    ElMessage.warning('请至少添加一道工序')
    return
  }
  // 校验：每行工序必选
  if (routingForm.items.some((x: any) => !x.operationId)) {
    ElMessage.warning('请为每道工序选择具体工序')
    return
  }
  routingSaving.value = true
  try {
    const items = routingForm.items.map((x: any, idx: number) => ({
      seqNo: idx + 1,
      operationId: x.operationId,
      standardTime: x.standardTime || 0,
      description: x.description || ''
    }))
    const payload = { routing: { ...routingForm }, items }
    if (routingEditingId.value) {
      await masterDataApi.updateRouting(routingEditingId.value, payload)
      ElMessage.success('工艺路线更新成功')
    } else {
      await masterDataApi.createRouting(payload)
      ElMessage.success('工艺路线创建成功')
    }
    routingDialogVisible.value = false
    loadData()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    routingSaving.value = false
  }
}

const handleDeleteRouting = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定删除工艺路线「${row.name}」?明细会一并删除,不可恢复。`, '删除确认', { type: 'warning' })
    await masterDataApi.deleteRouting(row.id)
    ElMessage.success('已删除')
    loadData()
  } catch (e: any) {
    if (e !== 'cancel' && e?.message !== 'cancel') {
      ElMessage.error(e?.response?.data?.message || '删除失败')
    }
  }
}

// ========== V3.10 班组 handlers ==========
const openTeamDialog = (row?: any) => {
  teamEditingId.value = row?.id || null
  teamDialogTitle.value = row ? '编辑班组' : '新增班组'
  teamForm.code = row?.code || ''
  teamForm.name = row?.name || ''
  teamForm.lineId = row?.lineId || null
  teamForm.status = row?.status || 'active'
  teamDialogVisible.value = true
}

const handleSaveTeam = async () => {
  if (!teamFormRef.value) return
  await teamFormRef.value.validate()
  teamSaving.value = true
  try {
    const payload = { ...teamForm }
    if (teamEditingId.value) {
      await masterDataApi.updateTeam(teamEditingId.value, payload)
    } else {
      await masterDataApi.createTeam(payload)
    }
    ElMessage.success('已保存')
    teamDialogVisible.value = false
    loadData()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    teamSaving.value = false
  }
}

const handleDeleteTeam = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定停用班组「${row.name}」?`, '停用确认', { type: 'warning' })
    await masterDataApi.deleteTeam(row.id)
    ElMessage.success('已停用')
    loadData()
  } catch (e: any) {
    if (e !== 'cancel' && e?.message !== 'cancel') {
      ElMessage.error(e?.response?.data?.message || '操作失败')
    }
  }
}

// ========== V3.10 异常类型 handlers ==========
const openExceptionTypeDialog = (row?: any) => {
  exceptionTypeEditingId.value = row?.id || null
  exceptionTypeDialogTitle.value = row ? '编辑异常类型' : '新增异常类型'
  exceptionTypeForm.code = row?.code || ''
  exceptionTypeForm.name = row?.name || ''
  exceptionTypeForm.level = row?.level || 'L2'
  exceptionTypeForm.timeoutMinutes = row?.timeoutMinutes ?? 60
  exceptionTypeForm.description = row?.description || ''
  exceptionTypeForm.status = row?.status || 'active'
  exceptionTypeDialogVisible.value = true
}

const handleSaveExceptionType = async () => {
  if (!exceptionTypeFormRef.value) return
  await exceptionTypeFormRef.value.validate()
  exceptionTypeSaving.value = true
  try {
    const payload = { ...exceptionTypeForm }
    if (exceptionTypeEditingId.value) {
      await masterDataApi.updateExceptionType(exceptionTypeEditingId.value, payload)
    } else {
      await masterDataApi.createExceptionType(payload)
    }
    ElMessage.success('已保存')
    exceptionTypeDialogVisible.value = false
    loadData()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    exceptionTypeSaving.value = false
  }
}

const handleDeleteExceptionType = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定停用异常类型「${row.name}」?历史异常记录不受影响。`, '停用确认', { type: 'warning' })
    await masterDataApi.deleteExceptionType(row.id)
    ElMessage.success('已停用')
    loadData()
  } catch (e: any) {
    if (e !== 'cancel' && e?.message !== 'cancel') {
      ElMessage.error(e?.response?.data?.message || '操作失败')
    }
  }
}

onMounted(loadData)

const typeLabel: Record<string, string> = {
  product: '产品', operation: '工序', line: '产线',
  equipment: '设备', defect: '不良代码', employee: '人员'
}

const openDialog = (type: string, row?: any) => {
  dialogType.value = type
  editingId.value = row?.id || null
  dialogTitle.value = row ? '编辑' + typeLabel[type] : '新增' + typeLabel[type]
  // Reset form
  Object.assign(form, {
    code: '', name: '', status: 'active',
    spec: '', unit: '', standardTime: 0, description: '',
    type: '', model: '', lineId: null, category: '', teamId: null
  })
  if (row) Object.assign(form, row)
  formRef.value?.clearValidate()
  dialogVisible.value = true
}

const handleSave = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const api = masterDataApi as any
    const typeMap: Record<string, string> = {
      product: 'product', operation: 'operation', line: 'line',
      equipment: 'equipment', defect: 'defectCode', employee: 'employee'
    }
    const key = typeMap[dialogType.value]
    const methodPrefix = editingId.value ? 'update' : 'create'
    const methodName = methodPrefix + key.charAt(0).toUpperCase() + key.slice(1)
    if (editingId.value) {
      await api[methodName](editingId.value, { ...form })
      ElMessage.success(typeLabel[dialogType.value] + '更新成功')
    } else {
      await api[methodName]({ ...form })
      ElMessage.success(typeLabel[dialogType.value] + '创建成功')
    }
    dialogVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

const handleDelete = async (type: string, row: any) => {
  try {
    await ElMessageBox.confirm(
      `确认删除${typeLabel[type]} [${row.code} - ${row.name}]？删除后不可恢复。`,
      '删除确认',
      { confirmButtonText: '确认删除', cancelButtonText: '取消', type: 'warning' }
    )
    const api = masterDataApi as any
    const typeMap: Record<string, string> = {
      product: 'product', operation: 'operation', line: 'line',
      equipment: 'equipment', defect: 'defectCode', employee: 'employee'
    }
    const key = typeMap[type]
    const methodName = 'delete' + key.charAt(0).toUpperCase() + key.slice(1)
    await api[methodName](row.id)
    ElMessage.success(typeLabel[type] + '已删除')
    loadData()
  } catch {
    /* cancelled */
  }
}

// ========== 导入 / 导出 / 模板 ==========
const csvSchemas: Record<string, CsvColumn<any>[]> = {
  product: [
    { key: 'code', label: '编码' },
    { key: 'name', label: '名称' },
    { key: 'spec', label: '规格' },
    { key: 'unit', label: '单位' },
    { key: 'status', label: '状态', format: r => r.status === 'active' ? '启用' : '停用' }
  ],
  operation: [
    { key: 'code', label: '编码' },
    { key: 'name', label: '名称' },
    { key: 'standardTime', label: '标准工时(分钟)' },
    { key: 'description', label: '描述' },
    { key: 'status', label: '状态', format: r => r.status === 'active' ? '启用' : '停用' }
  ],
  line: [
    { key: 'code', label: '编码' },
    { key: 'name', label: '名称' },
    { key: 'type', label: '类型' },
    { key: 'status', label: '状态', format: r => r.status === 'active' ? '启用' : '停用' }
  ],
  equipment: [
    { key: 'code', label: '编码' },
    { key: 'name', label: '名称' },
    { key: 'model', label: '型号' },
    { key: 'lineName', label: '所属产线', format: r => lineNameMap.value[r.lineId] || '' },
    { key: 'status', label: '状态', format: r => r.status === 'active' ? '启用' : '停用' }
  ],
  defect: [
    { key: 'code', label: '编码' },
    { key: 'name', label: '名称' },
    { key: 'category', label: '分类' },
    { key: 'status', label: '状态', format: r => r.status === 'active' ? '启用' : '停用' }
  ]
}

const dataSources: Record<string, { rows: () => any[] }> = {
  product: { rows: () => products.value },
  operation: { rows: () => operations.value },
  line: { rows: () => lines.value },
  equipment: { rows: () => equipmentList.value },
  defect: { rows: () => defectCodes.value }
}

const onExport = (type: string) => {
  const src = dataSources[type]
  const schema = csvSchemas[type]
  if (!src || !schema) return
  if (src.rows().length === 0) { ElMessage.warning('当前数据为空，无可导出内容'); return }
  exportCsv(src.rows(), schema, `${typeLabel[type]}_${formatStamp()}.csv`)
  ElMessage.success(`已导出 ${src.rows().length} 条${typeLabel[type]}`)
}

const onDownloadTemplate = (type: string) => {
  const schema = csvSchemas[type]
  if (!schema) return
  const sample: Record<string, any> = {}
  if (type === 'product') { sample.code = 'P0001'; sample.name = '示例产品'; sample.spec = 'A4/500g'; sample.unit = '件' }
  else if (type === 'operation') { sample.code = 'OP01'; sample.name = '示例工序'; sample.standardTime = 10; sample.description = '工序说明' }
  else if (type === 'line') { sample.code = 'L01'; sample.name = '示例产线'; sample.type = '装配线' }
  else if (type === 'equipment') { sample.code = 'E001'; sample.name = '示例设备'; sample.model = 'XYZ-100' }
  else if (type === 'defect') { sample.code = 'D01'; sample.name = '示例不良'; sample.category = '外观' }
  exportTemplate(schema, `${typeLabel[type]}_导入模板.csv`, sample)
  ElMessage.success('模板已下载')
}

const onBeforeImport = async (type: string, file: File) => {
  try {
    const rows = await importCsv(file)
    if (rows.length === 0) { ElMessage.warning('文件中没有可导入的数据'); return false }
    // 预览确认
    const preview = rows.slice(0, 3).map(r => JSON.stringify(r)).join('\n')
    try {
      await ElMessageBox.confirm(
        `共 ${rows.length} 条数据，前 3 条预览：\n\n${preview}\n\n确认导入？`,
        '导入确认',
        { confirmButtonText: '确认导入', cancelButtonText: '取消', type: 'info' }
      )
    } catch { return false }
    await batchImport(type, rows)
  } catch (e: any) {
    ElMessage.error('导入失败：' + (e?.message || e))
  }
  return false // 阻止 upload 自动上传
}

const statusFromText = (s: string): 'active' | 'inactive' => {
  if (!s) return 'active'
  if (s === '启用' || s.toLowerCase() === 'active' || s === '1') return 'active'
  return 'inactive'
}

const batchImport = async (type: string, rows: Record<string, string>[]) => {
  const api = masterDataApi as any
  let ok = 0, fail = 0
  for (const row of rows) {
    try {
      const payload: any = {
        code: row['编码'] || row.code,
        name: row['名称'] || row.name,
        status: statusFromText(row['状态'] || row.status || '启用')
      }
      if (type === 'product') { payload.spec = row['规格'] || ''; payload.unit = row['单位'] || '件' }
      else if (type === 'operation') {
        payload.standardTime = Number(row['标准工时(分钟)'] || row['standardTime'] || 0)
        payload.description = row['描述'] || ''
      }
      else if (type === 'line') { payload.type = row['类型'] || '' }
      else if (type === 'equipment') {
        payload.model = row['型号'] || ''
        const lineName = row['所属产线'] || row['lineName'] || ''
        const line = lines.value.find((l: any) => l.name === lineName)
        payload.lineId = line?.id || null
      }
      else if (type === 'defect') { payload.category = row['分类'] || '' }

      if (!payload.code || !payload.name) { fail++; continue }
      const methodName = 'create' + (type === 'defect' ? 'DefectCode' : type.charAt(0).toUpperCase() + type.slice(1))
      await api[methodName](payload)
      ok++
    } catch { fail++ }
  }
  ElMessage.success(`导入完成：成功 ${ok} 条，失败 ${fail} 条`)
  loadData()
}

const formatStamp = () => {
  const d = new Date()
  const p = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}${p(d.getMonth() + 1)}${p(d.getDate())}_${p(d.getHours())}${p(d.getMinutes())}`
}
</script>

<style scoped>
.master-data-page {
  padding: 0;
}

.guide-banner {
  margin-bottom: 16px;
}

.tab-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

/* Enhance tab pane empty states */
.el-tab-pane .el-empty {
  padding: 40px 0;
}
</style>