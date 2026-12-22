<template>
  <el-drawer v-model="visible" :title="title" size="700px" class="lqg-drawer-el" append-to-body :close-on-click-modal="false" :before-close="closeGuard.beforeClose" @closed="handleClosed">
    <div v-if="loading" class="lqg-cryo-drawer__muted">{{ t('lqg.cryo.loading') }}</div>

    <template v-else>
      <!-- 顶部小字「最后修改：某某 · 时间」—— updateTime 为 null = 从没改过（跨票语义） -->
      <div v-if="mode === 'edit'" class="lqg-cryo-drawer__lastmod">
        <span v-if="neverModified(form)">{{ t('lqg.cryo.drawer.lastModifiedNever') }}</span>
        <span v-else>{{ t('lqg.cryo.drawer.lastModified', { name: form.updateByName || '—', time: form.updateTime }) }}</span>
      </div>

      <!-- ★ 字段先后逐字照甲方 -80 冻存模板（2026-09-24「请参照我发你的模板，理解先后顺序」）：
           冻存时间、冻存样品、冻存数量/支、冻存密度、暂存-80、冻存人、转移至液氮时间、液氮中储存位置、备注；
           模板没有的「代数」放在最后。「选择样本」是挂样本用的，放在最前。
           ★ 一个 el-form 包全部字段：以前「存放位置」那一段是第二个没挂 rules 的 el-form，
             液氮中储存位置的必填校验根本没跑（只靠后端 400 兜底）。 -->
      <el-form ref="formRef" :model="form" :rules="rules" label-width="170px">
        <div class="lqg-cryo-drawer__section">{{ t('lqg.cryo.drawer.sectionBatch') }}</div>
        <el-row :gutter="12">
          <el-col :span="24">
            <el-form-item
              :label="t(manualEntry ? 'lqg.cryo.drawer.manualSampleNo' : 'lqg.cryo.drawer.sample')"
              :prop="manualEntry ? 'manualSampleNo' : 'sampleId'"
            >
              <div class="w-full">
                <el-input
                  v-if="manualEntry"
                  v-model="form.manualSampleNo"
                  :placeholder="t('lqg.cryo.drawer.manualSamplePlaceholder')"
                  maxlength="64"
                  class="lqg-cryo-drawer__control"
                />
                <el-select
                  v-else-if="mode === 'create'"
                  v-model="form.sampleId"
                  remote
                  filterable
                  reserve-keyword
                  :remote-method="searchSamples"
                  @change="onSampleChange"
                  :loading="sampleSearching"
                  :placeholder="t('lqg.cryo.drawer.samplePlaceholder')"
                  class="lqg-cryo-drawer__control"
                >
                  <el-option v-for="s in sampleOptions" :key="String(s.id)" :label="sampleLabel(s)" :value="s.id" />
                </el-select>
                <span v-else>
                  <span class="lqg-cryo-drawer__mono">{{ form.internalNo || '—' }}</span>
                  <span class="lqg-cryo-drawer__muted"> · {{ form.submitNo || '—' }}</span>
                  <span class="lqg-cryo-drawer__muted"> · {{ t('lqg.cryo.drawer.sampleLocked') }}</span>
                </span>
                <el-button v-if="mode === 'create'" link type="primary" @click="manualEntry = !manualEntry">
                  {{ t(manualEntry ? 'lqg.cryo.drawer.switchToLinked' : 'lqg.cryo.drawer.switchToManual') }}
                </el-button>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('lqg.species.label')" prop="species">
              <el-input
                v-model="form.species"
                :placeholder="sampleSpecies ? t('lqg.cryo.drawer.speciesDefault', { species: sampleSpecies }) : t('lqg.cryo.drawer.speciesPlaceholder')"
                maxlength="50"
                clearable
              />
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item :label="t('lqg.cryo.drawer.freezeTime')" prop="freezeTime">
              <el-date-picker v-model="form.freezeTime" type="date" value-format="YYYY-MM-DD" class="lqg-cryo-drawer__control" clearable />
            </el-form-item>
          </el-col>

          <el-col :span="24">
            <el-form-item :label="t('lqg.cryo.drawer.cryoName')" prop="cryoName">
              <el-input
                v-model="form.cryoName"
                :placeholder="t('lqg.cryo.drawer.cryoNamePlaceholder')"
                maxlength="100"
                clearable
                class="lqg-cryo-drawer__mono-input"
              />
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item :label="t('lqg.cryo.drawer.initQty')" prop="initQty">
              <div class="lqg-cryo-drawer__stack">
                <el-input-number v-model="form.initQty" :min="1" :precision="0" :step="1" controls-position="right" class="lqg-cryo-drawer__control" />
                <!-- ★ 初始支数可改（CR-20260917-04）；改小到透支后端会 400 并把差额说清楚 -->
                <span class="lqg-cryo-drawer__tip">{{ t('lqg.cryo.drawer.initQtyTip') }}</span>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('lqg.cryo.drawer.density')" prop="density">
              <el-input v-model="form.density" :placeholder="t('lqg.cryo.drawer.densityPlaceholder')" maxlength="50" clearable />
            </el-form-item>
          </el-col>
        </el-row>

        <div class="lqg-cryo-drawer__section">{{ t('lqg.cryo.drawer.sectionStore') }}</div>
        <el-row :gutter="12">
          <el-col :span="24">
            <el-form-item :label="t('lqg.cryo.drawer.inMinus80')" prop="inMinus80">
              <!-- ★ 是 / 否 两个按钮，不是开关（模板写的就是「是 否（按钮）」） -->
              <SegButtons v-model="form.inMinus80" :options="flagOptions" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <!-- 冻存人（CR-20261012-22）：从内部人员名单里选；新增时默认当前登录人 -->
            <el-form-item :label="t('lqg.cryo.drawer.frozenBy')">
              <StaffSelect v-model:id="form.frozenById" v-model:name="form.frozenBy" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('lqg.cryo.drawer.toLn2Time')" prop="toLn2Time">
              <el-date-picker v-model="form.toLn2Time" type="date" value-format="YYYY-MM-DD" class="lqg-cryo-drawer__control" clearable />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('lqg.cryo.drawer.ln2Location')" prop="ln2Location">
              <el-input
                v-model="form.ln2Location"
                :placeholder="t('lqg.cryo.drawer.ln2LocationPlaceholder')"
                maxlength="100"
                clearable
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('lqg.cryo.drawer.remark')">
              <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" />
            </el-form-item>
          </el-col>
        </el-row>

        <div class="lqg-cryo-drawer__section">{{ t('lqg.cryo.drawer.sectionExtra') }}</div>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item :label="t('lqg.cryo.drawer.passage')" prop="passage">
              <el-input v-model="form.passage" :placeholder="t('lqg.cryo.drawer.passagePlaceholder')" maxlength="10" clearable />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('lqg.cryo.drawer.passageCycle')" prop="passageCycleDays">
              <el-input
                v-model="form.passageCycleDays"
                inputmode="numeric"
                maxlength="10"
                :placeholder="t('lqg.cryo.drawer.passageCyclePlaceholder')"
                clearable
              >
                <template #prepend>{{ t('lqg.cryo.drawer.every') }}</template>
                <template #append>{{ t('lqg.cryo.drawer.days') }}</template>
              </el-input>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </template>

    <template #footer>
      <el-button type="primary" :loading="submitting" @click="submit">{{ t('lqg.cryo.drawer.save') }}</el-button>
      <el-button @click="closeGuard.requestClose(() => (visible = false))">{{ t('lqg.cryo.drawer.cancel') }}</el-button>
    </template>
  </el-drawer>
</template>

<script setup name="LqgCryoDrawer" lang="ts">
import SegButtons from '@/components/lqg/SegButtons/index.vue';
import StaffSelect from '@/components/lqg/StaffSelect/index.vue';
import { defaultPerson } from '@/components/lqg/StaffSelect/staff';
import { useStaff } from '@/components/lqg/StaffSelect/useStaff';
import { useUserStore } from '@/store/modules/user';
import { addBatch, getBatch, neverModified, updateBatch } from '@/api/lqg/cryo';
import type { CryoBatchForm, CryoBatchVO } from '@/api/lqg/cryo';
import { listSamples } from '@/api/lqg/sample';
import type { SampleVO } from '@/api/lqg/sample';
import { failText } from './flow';
import { useI18n } from 'vue-i18n';
import { useCloseGuard } from '@/utils/lqgCloseGuard';
import { normalizePassage } from '../sample/passage';
import { normalizeSpecies, SPECIES_MAX } from '@/components/lqg/SpeciesSelect/species';

/**
 * 冻存批次的新增 / 编辑抽屉（UI:admin.cryo.list：「新增 / 编辑用抽屉；初始支数可改」）。
 *
 * ★ 「暂存-80度超低温冰箱」用 {@link SegButtons}（是 / 否 两个按钮），**不是**开关控件：
 *   模板那一格写的就是「是 否（按钮）」，accept 2 的最后一段会扫 `views/lqg/cryo/*.vue`
 *   里不许出现 Element 的开关标签（SAMPLE-WEB-001 的四个「有无」字段同一条口径——
 *   ★ 连注释里都不能写出那个标签字面量，否则那一段 grep 会命中本文件）。
 * ★ 初始支数可改（CR-20260917-04）：改了之后后端锁批次行、按 flow_time 逐笔重算，
 *   任一步 < 0 就 400 且库里不变；被拒时把后端那句**原话**（如「已取走 N 支…」）弹出来。
 */
const emit = defineEmits<{ (e: 'saved'): void }>();

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();

type Mode = 'create' | 'edit';

const visible = ref(false);
const loading = ref(false);
const submitting = ref(false);
const mode = ref<Mode>('create');
const sampleSearching = ref(false);
const sampleOptions = ref<SampleVO[]>([]);
const manualEntry = ref(false);
const formRef = ref<ElFormInstance>();

const emptyForm = () => ({
  id: null as string | number | null,
  sampleId: null as string | number | null,
  manualSampleNo: null as string | null,
  internalNo: null as string | null,
  submitNo: null as string | null,
  species: null as string | null,
  sampleSpecies: null as string | null,
  cryoName: null as string | null,
  passage: null as string | null,
  passageCycleDays: '',
  freezeTime: null as string | null,
  initQty: null as number | null,
  density: null as string | null,
  inMinus80: null as string | null,
  frozenBy: null as string | null,
  frozenById: null as string | number | null,
  toLn2Time: null as string | null,
  ln2Location: null as string | null,
  remark: null as string | null,
  updateByName: null as string | null,
  updateTime: null as string | null
});

const form = ref<ReturnType<typeof emptyForm>>(emptyForm());

const title = computed(() => (mode.value === 'create' ? t('lqg.cryo.drawer.addTitle') : t('lqg.cryo.drawer.editTitle')));

/** 「是 / 否」两个按钮：值是落库的 Y / N，标签是中文 */
const flagOptions = computed(() => [
  { label: t('lqg.cryo.flag.yes'), value: 'Y' },
  { label: t('lqg.cryo.flag.no'), value: 'N' }
]);

/** 代数形如 P2（与后端 CryoBalanceChecker.requirePassage 同一条正则） */
const PASSAGE_PATTERN = /^P\d{1,3}$/;

const rules = computed<ElFormRules>(() => ({
  sampleId: mode.value === 'create' ? [{ required: true, message: t('lqg.cryo.drawer.sampleRequired'), trigger: 'change' }] : [],
  manualSampleNo: [{ required: true, whitespace: true, message: t('lqg.cryo.drawer.manualSampleRequired'), trigger: 'blur' }],
  cryoName: [{ required: true, message: t('lqg.cryo.drawer.cryoNameRequired'), trigger: 'blur' }],
  species: [
    {
      validator: (_rule: unknown, value: string | null, callback: (error?: Error) => void) => {
        const species = normalizeSpecies(value);
        callback(species && Array.from(species).length > SPECIES_MAX ? new Error(t('lqg.species.tooLong')) : undefined);
      },
      trigger: 'blur'
    }
  ],
  passage: [
    { required: true, message: t('lqg.cryo.drawer.passageRequired'), trigger: 'blur' },
    // 小写 p 先转大写再判（与类器官收样同一套 normalizePassage）；格式不对单独一句，不再说「必填」（工作台 UX 测试 WEB-18）
    {
      validator: (_rule: unknown, value: string | null, callback: (error?: Error) => void) => {
        const v = normalizePassage(value);
        if (v && !PASSAGE_PATTERN.test(v)) {
          callback(new Error(t('lqg.cryo.drawer.passageFormat')));
          return;
        }
        callback();
      },
      trigger: 'blur'
    }
  ],
  freezeTime: [{ required: true, message: t('lqg.cryo.drawer.freezeTimeRequired'), trigger: 'change' }],
  passageCycleDays: [
    {
      validator: (_rule: unknown, value: string, callback: (error?: Error) => void) => {
        const cycle = value.trim();
        callback(
          cycle && (!/^[0-9]+$/.test(cycle) || Number(cycle) <= 0 || Number(cycle) > 2147483647)
            ? new Error(t('lqg.cryo.drawer.passageCycleInvalid'))
            : undefined
        );
      },
      trigger: 'blur'
    }
  ],
  initQty: [{ required: true, message: t('lqg.cryo.drawer.initQtyRequired'), trigger: 'change' }],
  inMinus80: [{ required: true, message: t('lqg.cryo.drawer.inMinus80Required'), trigger: 'change' }],
  // 直接进液氮或登记了转液氮时间 → 必须有位置（后端 CryoBalanceChecker.requireLn2Location 同判据）
  ln2Location: [
    {
      validator: (_rule: unknown, value: string | null, callback: (error?: Error) => void) => {
        const needsLocation = form.value.inMinus80 === 'N' || !!form.value.toLn2Time;
        if (needsLocation && !(value ?? '').trim()) {
          callback(new Error(t('lqg.cryo.drawer.ln2LocationRequired')));
          return;
        }
        callback();
      },
      trigger: 'blur'
    }
  ]
}));

// 有改动时按 ESC / 点 × / 点「取消」先问一句；点遮罩不再关（工作台 UX 测试 WEB-04）
const closeGuard = useCloseGuard(() => form.value, () => visible.value && !loading.value);

const { load: loadStaff } = useStaff();
const userStore = useUserStore();

const openAdd = async (presetSample?: SampleVO | null) => {
  mode.value = 'create';
  manualEntry.value = false;
  form.value = emptyForm();
  // 冻存人默认当前登录人（在内部人员名单里才带）—— 先带出来再打开，关闭前「有没有改动」的基线里要包含它
  const me = defaultPerson(await loadStaff(), userStore.userId);
  form.value.frozenById = me.id;
  form.value.frozenBy = me.name;
  sampleOptions.value = presetSample ? [presetSample] : [];
  if (presetSample) {
    form.value.sampleId = presetSample.id;
    form.value.internalNo = presetSample.internalNo ?? null;
    form.value.sampleSpecies = presetSample.species ?? null;
  }
  visible.value = true;
};

const open = async (row: CryoBatchVO) => {
  mode.value = 'edit';
  manualEntry.value = false;
  visible.value = true;
  loading.value = true;
  try {
    const res = await getBatch(row.id);
    const detail = (res.data ?? row) as CryoBatchVO;
    manualEntry.value = !detail.sampleId && !!detail.manualSampleNo;
    form.value = {
      ...emptyForm(),
      id: detail.id,
      sampleId: detail.sampleId,
      manualSampleNo: detail.manualSampleNo ?? null,
      internalNo: detail.internalNo ?? null,
      submitNo: detail.submitNo ?? null,
      species: detail.recordedSpecies ?? null,
      sampleSpecies: detail.sampleSpecies ?? null,
      cryoName: detail.cryoName ?? null,
      passage: detail.passage ?? null,
      passageCycleDays: String(detail.passageCycleDays ?? ''),
      freezeTime: detail.freezeTime ?? null,
      initQty: detail.initQty ?? null,
      density: detail.density ?? null,
      inMinus80: detail.inMinus80 ?? null,
      frozenBy: detail.frozenBy ?? null,
      frozenById: detail.frozenById ?? null,
      toLn2Time: detail.toLn2Time ?? null,
      ln2Location: detail.ln2Location ?? null,
      remark: detail.remark ?? null,
      updateByName: detail.updateByName ?? null,
      updateTime: detail.updateTime ?? null
    };
  } catch (e) {
    proxy?.$modal.msgError(failText(e, t('lqg.cryo.drawer.loadFailed')));
  } finally {
    loading.value = false;
  }
};

const handleClosed = () => {
  form.value = emptyForm();
};

const searchSamples = async (keyword: string) => {
  sampleSearching.value = true;
  try {
    const res = await listSamples({ verifyStatus: 'valid', internalNo: keyword || null, pageNum: 1, pageSize: 20 });
    sampleOptions.value = (res.rows ?? []) as SampleVO[];
  } finally {
    sampleSearching.value = false;
  }
};

const sampleLabel = (sample: SampleVO) => [sample.internalNo, sample.submitNo, sample.species].filter(Boolean).join(' · ');

const onSampleChange = (id: string | number) => {
  const sample = sampleOptions.value.find((item) => String(item.id) === String(id));
  form.value.sampleSpecies = sample?.species ?? null;
};

const sampleSpecies = computed(() => (manualEntry.value ? null : form.value.sampleSpecies));

const payload = (): CryoBatchForm => ({
  id: form.value.id,
  sampleId: manualEntry.value ? null : form.value.sampleId,
  manualSampleNo: manualEntry.value ? (form.value.manualSampleNo?.trim() || null) : null,
  species: normalizeSpecies(form.value.species),
  cryoName: form.value.cryoName,
  passage: normalizePassage(form.value.passage),
  passageCycleDays: form.value.passageCycleDays.trim() === '' ? null : Number(form.value.passageCycleDays),
  freezeTime: form.value.freezeTime,
  initQty: form.value.initQty,
  density: form.value.density,
  inMinus80: form.value.inMinus80,
  frozenBy: form.value.frozenBy,
  frozenById: form.value.frozenById,
  toLn2Time: form.value.toLn2Time,
  ln2Location: form.value.ln2Location,
  remark: form.value.remark
});

const submit = async () => {
  if (!(await formRef.value?.validate().then(() => true).catch(() => false))) {
    return;
  }
  submitting.value = true;
  try {
    if (mode.value === 'create') {
      await addBatch(payload());
    } else {
      await updateBatch(payload());
    }
    proxy?.$modal.msgSuccess(t('lqg.cryo.drawer.saved'));
    visible.value = false;
    emit('saved');
  } catch (e) {
    // ★ 被拒（例如初始支数改到透支）：把后端原话弹出来、不关抽屉、不静默
    proxy?.$modal.msgError(failText(e, t('lqg.cryo.msg.saveFailed')));
  } finally {
    submitting.value = false;
  }
};

defineExpose({ openAdd, open });
</script>

<style scoped lang="scss">
.lqg-cryo-drawer__section {
  margin: 8px 0 12px;
  padding-left: 8px;
  font-weight: 600;
  color: var(--lqg-ink);
  border-left: 3px solid var(--lqg-primary);
}
.lqg-cryo-drawer__lastmod {
  margin-bottom: 8px;
  font-size: 12px;
  color: var(--lqg-ink-2);
}
.lqg-cryo-drawer__control {
  width: 100%;
}
.lqg-cryo-drawer__stack {
  display: flex;
  flex-direction: column;
  gap: 4px;
  width: 100%;
}
.lqg-cryo-drawer__mono {
  font-family: var(--lqg-font-mono);
}
.lqg-cryo-drawer__mono-input :deep(.el-input__inner) {
  font-family: var(--lqg-font-mono);
}
.lqg-cryo-drawer__muted {
  font-size: 12px;
  color: var(--lqg-ink-3);
}
/* 「冻存数量/支」下面那句说明：表单内容区的行高是 32px，原来每折一行就空出一大截（飞书工作台 row16 截图），
   这里按正文行高排，读起来是一段话 */
.lqg-cryo-drawer__tip {
  font-size: 12px;
  line-height: 18px;
  color: var(--lqg-ink-3);
}
</style>
