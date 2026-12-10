ALTER TABLE t_lqg_cryo_batch
    ALTER COLUMN sample_id DROP NOT NULL,
    ADD COLUMN manual_sample_no VARCHAR(64);

COMMENT ON COLUMN t_lqg_cryo_batch.sample_id IS '关联样本主档；手填样本编号时为空';
COMMENT ON COLUMN t_lqg_cryo_batch.manual_sample_no IS '本批次的手填样本编号，与关联样本主档二选一';

ALTER TABLE t_lqg_cryo_batch ADD CONSTRAINT ck_lqg_cryo_batch_sample_reference CHECK (
    (sample_id IS NOT NULL AND manual_sample_no IS NULL)
    OR (sample_id IS NULL AND manual_sample_no IS NOT NULL AND btrim(manual_sample_no) <> '')
);
