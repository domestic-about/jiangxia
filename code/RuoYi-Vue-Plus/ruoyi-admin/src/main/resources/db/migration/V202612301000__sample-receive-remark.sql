ALTER TABLE t_lqg_sample ADD COLUMN IF NOT EXISTS receive_remark VARCHAR(500);

COMMENT ON COLUMN t_lqg_sample.receive_remark IS '收样备注（收样信息段，组织样本与类器官共用，仅内部人员可见可填，不对外暴露）';
