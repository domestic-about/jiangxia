// ============================================================================
// 域内 i18n（en_US）· EMBED 域 —— EMBED-WEB-001（工作台石蜡包埋页）
//
// 键集合必须与 zh_CN 完全一致（SYS-WEB-001 的约定）。
// ============================================================================

export default {
  title: 'Paraffin embedding records',
  subtitle: 'One row per paraffin block. For linked records, click "Sample no." to open the sample. Partner submissions are verified here: pending ones are pinned on top with a pale row — "Partner submissions to verify" filters them in one click.',
  search: 'Search',
  reset: 'Reset',
  loading: 'Loading…',
  empty: 'No paraffin embedding record matches the filters',

  filter: {
    paraffinBlockNo: 'Block no.',
    paraffinBlockNoPlaceholder: 'Block no. (fuzzy)',
    internalNo: 'Sample no.',
    internalNoPlaceholder: 'Sample no. (exact)',
    stain: 'Stain',
    sectionTimeRange: 'Section time',
    sectionTimeBegin: 'Section from',
    sectionTimeEnd: 'Section to',
    verifyStatus: 'Verify status',
    submitSource: 'Source',
    submitSourceAll: 'All',
    sourceExternal: 'Partner (external)',
    sourceInternal: 'Center internal'
  },

  scope: {
    only: 'Only paraffin embedding records of {sample}',
    total: '{n} in total',
    showAll: 'Show all',
    openSample: 'Open sample',
    sampleFallback: 'sample {id}'
  },

  toolbar: {
    add: 'New embedding record',
    refresh: 'Refresh',
    partnerPending: 'Partner submissions to verify',
    export: 'Export paraffin embedding records',
    exporting: 'Exporting…',
    exportDone: 'Export finished',
    exportEmpty: 'No record to export under the current filters'
  },

  col: {
    receiptKind: 'Receipt kind',
    submitSource: 'Source',
    verifyStatus: 'Verify status',
    paraffinBlockNo: 'Block no.',
    internalNo: 'Sample no.',
    sampleType: 'Sample type',
    organoidSourceType: 'Organoid source type',
    tissueReceiveTime: 'Receive time',
    tissueProcessTime: 'Process time',
    agaroseEmbedTime: 'Agarose embedding time',
    embedBy: 'Embedded by',
    dehydrateTime: 'Dehydration time',
    agaroseSendTime: 'Agarose submission time',
    paraffinEmbedTime: 'Paraffin embedding time',
    sectionTime: 'Section time',
    stain: 'Stain',
    markerExpression: 'mark expression',
    operatorName: 'Operator',
    remark: 'Remark',
    updateTime: 'Last modified',
    action: 'Action'
  },

  badge: {
    pendingBlockNo: 'Pending'
  },

  rowAction: {
    verify: 'Verify',
    edit: 'Edit',
    delete: 'Delete',
    deleteConfirm: 'Delete the embedding record of block "{no}"?',
    deleted: 'Deleted',
    readonlyTip: 'Pending / invalid submissions can only be handled by verification',
    sectioned: 'Sectioned',
    notSectioned: 'Not sectioned'
  },

  cell: {
    stainNone: 'No stain',
    stainOther: 'Other',
    stainOtherFull: 'Other ({name})',
    noStain: '—',
    markerColon: ': ',
    markerSeparator: '; ',
    openSample: 'Back to this sample',
    openSampleBySubmitNo: 'Not verified yet and has no internal no., so the submission no. is shown; click to go back to this sample'
  },

  drawer: {
    receiptKind: 'Receipt kind',
    receiptTissue: 'Tissue',
    receiptOrganoid: 'Organoid',
    tissueReceiveLabel: 'Tissue receive time',
    tissueProcessLabel: 'Tissue process time',
    organoidReceiveLabel: 'Organoid receive time',
    organoidProcessLabel: 'Organoid process time',
    addTitle: 'New embedding record',
    editTitle: 'Edit embedding record',
    verifyTitle: 'Verify embedding submission',
    sectionEmbed: 'Embedding',
    sectionProcess: 'Process times',
    sectionStain: 'Stain and markers',
    sectionOther: 'Operator and remark',
    lastModified: 'Last modified: {name} · {time}',
    lastModifiedNever: 'Last modified: never',
    save: 'Save',
    cancel: 'Cancel',
    saved: 'Saved',
    loadFailed: 'Load failed, please retry',
    required: 'Required',

    sample: 'Sample',
    samplePlaceholder: 'Search by internal no. (verified samples only)',
    sampleSearching: 'Searching…',
    sampleNoResult: 'No verified sample matches',
    manualSampleNo: 'Sample number',
    manualSamplePlaceholder: 'Enter a sample number',
    manualSampleRequired: 'Please enter a sample number',
    switchToManual: 'Enter a number manually',
    switchToLinked: 'Choose a sample instead',
    sampleRequired: 'Please pick the linked sample',
    sampleLocked: 'The linked sample is fixed',
    speciesPlaceholder: 'Enter species (optional)',
    speciesDefault: 'Default from linked sample: {species}',
    sampleInternalNo: 'Internal no.',
    sampleSubmitNo: 'Submission no.',
    sampleTissueReceive: 'Receive date',

    paraffinBlockNo: 'Block no.',
    paraffinBlockNoPlaceholder: 'Optional, globally unique if entered (e.g. T-E01-1)',
    paraffinBlockNoRequired: 'Block no. is required',
    paraffinBlockNoTooLong: 'Block no. must be 64 characters or fewer',
    sampleType: 'Sample type',
    organoidSourceType: 'Organoid source type',
    tissueReceiveTime: 'Tissue/organoid receive time',
    tissueProcessTime: 'Tissue/organoid process time',
    agaroseEmbedTime: 'Agarose embedding time',
    embedBy: 'Embedded by',
    dehydrateTime: 'Dehydration time',
    agaroseSendTime: 'Agarose submission time',
    paraffinEmbedTime: 'Paraffin embedding time',
    sectionTime: 'Section time',
    stain: 'Stain',
    stainOther: 'Stain name',
    stainOtherPlaceholder: 'e.g. Masson',
    stainNoneExclusive: '"No stain" is exclusive with other stains',
    stainOtherRequired: '"Other" requires a concrete stain name',
    marker: 'Markers',
    markerName: 'Name',
    markerNamePlaceholder: 'e.g. Ki67',
    markerExpression: 'Expression',
    markerAdd: 'Add marker',
    markerRemove: 'Remove',
    operatorName: 'Operator',
    remark: 'Remark',

    verifyStatus: 'Verify status',
    submitSource: 'Source',
    invalidReason: 'Invalid reason',
    invalidReasonPlaceholder: 'The external user sees this sentence',
    invalidReasonRequired: 'Please write the invalid reason',
    verifyHint: 'Block no. is optional when approving and must be globally unique if entered. Process times and stains can be added later. Rejecting requires a reason.',
    saveValid: 'Approve and save',
    saveInvalid: 'Reject',
    verifiedValid: 'Approved',
    verifiedInvalid: 'Rejected',
    invalidReasonTitle: 'Reason for rejection',
    sampleNotVerified: 'The linked sample is not verified valid yet (current: {status}), cannot approve',
    sampleVerifiedTip: 'The linked sample is verified valid, approval is allowed',

    stainHint: 'Multiple choice; "No stain" is exclusive with the rest; "Other" requires a concrete name.',
    markerHint: 'One marker per row; a row without a name writes the expression only (same in the export).',

    untitledMarker: '(unnamed)'
  },

  msg: {
    exportNotYet: 'Export is not wired yet',
    loadUnitsFailed: 'Failed to load units / groups',
    /** Fallback when the backend msg is unavailable (issue #145) */
    saveFailed: 'Save failed, please retry',
    verifyFailed: 'Verification failed, please retry'
  }
};
