<template>
  <div class="p-2 lqg-qclist">
    <el-card shadow="hover">
      <template #header>
        <div class="lqg-qclist__head">
          <span class="lqg-qclist__title">{{ t('lqg.qc.list.title') }}</span>
          <span class="lqg-qclist__subtitle">{{ t('lqg.qc.list.subtitle') }}</span>
        </div>
      </template>

      <!-- 筛选：关键字 / 组织类别 / 种属 / 填写进度 / 收样日期区间 -->
      <el-form :model="queryParams" label-width="86px" class="lqg-qclist__filter" @submit.prevent>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item :label="t('lqg.qc.list.filter.keyword')">
              <el-input
                v-model="queryParams.keyword"
                :placeholder="t('lqg.qc.list.filter.keywordPlaceholder')"
                clearable
                class="lqg-qclist__control"
                @keyup.enter="handleQuery"
                @clear="handleQuery"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item :label="t('lqg.qc.list.filter.typeName')">
              <el-input
                v-model="queryParams.typeName"
                :placeholder="t('lqg.qc.list.filter.typeNamePlaceholder')"
                clearable
                class="lqg-qclist__control"
                @keyup.enter="handleQuery"
                @clear="handleQuery"
              />
            </el-form-item>
          </el-col>
          <!-- 种属（CR-20261009-18） -->
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item :label="t('lqg.species.label')">
              <SpeciesSelect v-model="queryParams.species" filter class="lqg-qclist__control" @update:model-value="handleQuery" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item :label="t('lqg.qc.list.filter.progress')">
              <el-select v-model="queryParams.progress" clearable class="lqg-qclist__control" @change="handleQuery">
                <el-option v-for="p in PROGRESSES" :key="p" :label="t(`lqg.qc.list.progress.${p}`)" :value="p" />
              </el-select>
            </el-form-item>
          </el-col>
          <!-- 单日筛选：与其它筛选同宽，列表和导出都按所选当天查询。 -->
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item :label="t('lqg.qc.list.filter.receiveRange')">
              <SingleDateFilter v-model="receiveRange" :placeholder="t('lqg.qc.list.filter.receiveRange')" @update:model-value="handleQuery" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label=" ">
              <el-button type="primary" icon="Search" @click="handleQuery">{{ t('lqg.qc.list.search') }}</el-button>
              <el-button icon="Refresh" @click="resetQuery">{{ t('lqg.qc.list.reset') }}</el-button>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <el-table v-loading="loading" :data="rows" border @row-dblclick="openQc">
        <template #empty>
          <div v-if="!loading && !loadError && !lastQueryFiltered && total === 0" class="lqg-qclist__empty-guide">
            <strong>{{ t('lqg.qc.list.emptyGuide.title') }}</strong>
            <p>{{ t('lqg.qc.list.emptyGuide.hint') }}</p>
            <div class="lqg-qclist__empty-actions">
              <el-button v-for="page in samplePages" :key="page.path" type="primary" plain @click="router.push(page.path)">
                {{ t(page.titleKey) }}
              </el-button>
            </div>
          </div>
          <TableEmpty v-else :error="loadError" :text="t('lqg.qc.list.empty')" @retry="getList" />
        </template>
        <el-table-column align="center" :label="t('lqg.qc.list.col.internalNo')" prop="internalNo" min-width="110" :show-overflow-tooltip="true">
          <template #default="scope">
            <el-link type="primary" underline="never" class="lqg-qclist__mono" @click="openQc(scope.row)">
              {{ scope.row.internalNo || '—' }}
            </el-link>
          </template>
        </el-table-column>
        <el-table-column align="center" :label="t('lqg.qc.list.col.typeName')" prop="typeName" min-width="125" show-overflow-tooltip>
          <template #default="scope">{{ scope.row.typeName || '—' }}</template>
        </el-table-column>
        <el-table-column align="center" :label="t('lqg.qc.list.col.sourceUnit')" prop="sourceUnitName" min-width="100" :show-overflow-tooltip="true">
          <template #default="scope">{{ scope.row.sourceUnitName || '—' }}</template>
        </el-table-column>
        <el-table-column align="center" :label="t('lqg.species.label')" prop="species" width="80" :show-overflow-tooltip="true">
          <template #default="scope">{{ speciesText(scope.row.species) }}</template>
        </el-table-column>
        <el-table-column align="center" :label="t('lqg.qc.list.col.receiveDate')" prop="receiveDate" width="100">
          <template #default="scope">{{ scope.row.receiveDate || '—' }}</template>
        </el-table-column>
        <el-table-column align="center" v-for="c in DOC_COLUMNS" :key="c.key" :label="t(c.labelKey)" width="135">
          <template #default="scope">
            <el-tag size="small" :type="statusTagType(scope.row[c.key])" effect="light">
              {{ t(`lqg.qc.list.status.${scope.row[c.key] || 'none'}`) }}
            </el-tag>
            <span v-if="c.key === 'scoreStatus' && scope.row.totalScore != null" class="lqg-qclist__score">
              {{ t('lqg.qc.list.totalScore', { n: scope.row.totalScore }) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column align="center" :label="t('lqg.qc.list.col.progress')" prop="progress" width="115">
          <template #default="scope">
            <span :class="['lqg-qclist__progress', `is-${scope.row.progress}`]">
              {{
                scope.row.progress === 'doing'
                  ? t('lqg.qc.list.doneCount', { n: scope.row.publishedCount })
                  : t(`lqg.qc.list.progress.${scope.row.progress}`)
              }}
            </span>
          </template>
        </el-table-column>
        <el-table-column align="center" :label="t('lqg.qc.list.col.lastUpdate')" prop="lastUpdateTime" width="170">
          <!-- 只显示到分钟（秒没有意义，而且整串会被右侧固定列压住） -->
          <template #default="scope">{{ scope.row.lastUpdateTime ? scope.row.lastUpdateTime.slice(0, 16) : '—' }}</template>
        </el-table-column>
        <el-table-column align="center" :label="t('lqg.qc.list.col.action')" width="80" fixed="right">
          <template #default="scope">
            <el-button link type="primary" @click="openQc(scope.row)">{{ t('lqg.qc.list.open') }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
  </div>
</template>

<script setup name="LqgQcList" lang="ts">
import SingleDateFilter from '@/components/lqg/SingleDateFilter/index.vue';
import { listQcDocs } from '@/api/lqg/qc';
import type { QcDocListQuery, QcDocListVO, QcDocStatus } from '@/api/lqg/qc';
import { useI18n } from 'vue-i18n';
import TableEmpty from '@/components/lqg/TableEmpty/index.vue';
import SpeciesSelect from '@/components/lqg/SpeciesSelect/index.vue';
import { speciesText } from '@/components/lqg/SpeciesSelect/species';
import { SAMPLE_KINDS, samplePageOf } from '@/views/lqg/sample/pages';

// 「质控文档」板块（CR-20260930-11，飞书「网页工作台」第 17 行，甲方 2026-09-30 确认）：
// 三份质控表单独成一个板块 —— 一行一个已核验有效的样本，三列是三份表各自的状态，
// 可按关键字 / 组织类别 / 填写进度 / 收样日期筛选，点「进入」到质控文档编辑页。
// ★ 编辑页带 `from=qc-docs`：那边的「返回」据此回到本页，而不是样本表。

const { t } = useI18n();
const router = useRouter();
const samplePages = SAMPLE_KINDS.map(samplePageOf);

const PROGRESSES = ['none', 'doing', 'done'] as const;
const DOC_COLUMNS = [
  { key: 'sampleQcStatus', labelKey: 'lqg.qc.list.col.sampleQc' },
  { key: 'organoidQcStatus', labelKey: 'lqg.qc.list.col.organoidQc' },
  { key: 'scoreStatus', labelKey: 'lqg.qc.list.col.score' }
] as const;

const loading = ref(false);
const rows = ref<QcDocListVO[]>([]);
const total = ref(0);
const receiveRange = ref<[string, string] | null>(null);
const queryParams = reactive<QcDocListQuery>({
  pageNum: 1,
  pageSize: 20,
  keyword: undefined,
  typeName: undefined,
  species: null,
  progress: undefined
});
const hasFilters = computed(() =>
  Boolean(queryParams.keyword?.trim() || queryParams.typeName?.trim() || queryParams.species || queryParams.progress || receiveRange.value)
);
const lastQueryFiltered = ref(false);

const statusTagType = (status: QcDocStatus) => (status === 'published' ? 'success' : status === 'draft' ? 'warning' : 'info');

// 最近一次取数失败了没有：失败时表格空白处说「没加载出来」而不是「没有数据」（工作台 UX 测试 WEB-06）
const loadError = ref(false);

const getList = async () => {
  loading.value = true;
  loadError.value = false;
  lastQueryFiltered.value = hasFilters.value;
  try {
    const [receiveBegin, receiveEnd] = receiveRange.value ?? [];
    const res: any = await listQcDocs({ ...queryParams, receiveBegin, receiveEnd });
    rows.value = (res.rows ?? []) as QcDocListVO[];
    total.value = res.total ?? 0;
  } catch {
    // 请求层已经弹过报错；这里把表格清空并标记失败
    loadError.value = true;
    rows.value = [];
    total.value = 0;
  } finally {
    loading.value = false;
  }
};

const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const resetQuery = () => {
  queryParams.keyword = undefined;
  queryParams.typeName = undefined;
  queryParams.species = null;
  queryParams.progress = undefined;
  receiveRange.value = null;
  handleQuery();
};

const openQc = (row: QcDocListVO) => {
  router.push({ path: '/qc-console/qc-editor', query: { sampleId: String(row.sampleId), from: 'qc-docs' } });
};

// 从编辑页「完成并同步」回来时状态要是新的：keep-alive 重新激活也拉一次。
// ★ 第一次挂载时 onMounted 与 onActivated 都会触发 —— 跳过那一次 onActivated，不发两遍请求。
let mounted = false;
onMounted(() => {
  getList();
  mounted = true;
});
onActivated(() => {
  if (mounted) {
    mounted = false;
    return;
  }
  getList();
});
</script>

<style scoped lang="scss">
.lqg-qclist {
  .lqg-qclist__head {
    display: flex;
    align-items: baseline;
    gap: 12px;
    flex-wrap: wrap;
  }
  .lqg-qclist__title {
    font-size: 16px;
    font-weight: 600;
    color: var(--lqg-ink);
  }
  .lqg-qclist__subtitle {
    font-size: 12px;
    color: var(--lqg-ink-3);
  }
  .lqg-qclist__filter {
    margin-bottom: 16px;
  }
  .lqg-qclist__control {
    width: 100%;
  }
  .lqg-qclist__empty-guide {
    max-width: 42rem;
    margin: 0 auto;
    padding: 20px 12px;
    line-height: 1.6;
    white-space: normal;

    p {
      margin: 6px 0 12px;
    }
  }
  .lqg-qclist__empty-actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: center;
    gap: 8px;

    .el-button {
      margin: 0;
    }
  }
  .lqg-qclist__mono {
    font-family: var(--lqg-font-mono);
  }
  .lqg-qclist__score {
    margin-left: 6px;
    font-size: 12px;
    color: var(--lqg-ink-3);
  }
  .lqg-qclist__progress {
    font-size: 13px;
    color: var(--lqg-ink-2);
    &.is-done {
      color: var(--lqg-ok, var(--el-color-success));
      font-weight: 600;
    }
    &.is-none {
      color: var(--lqg-ink-3);
    }
  }
}
</style>
