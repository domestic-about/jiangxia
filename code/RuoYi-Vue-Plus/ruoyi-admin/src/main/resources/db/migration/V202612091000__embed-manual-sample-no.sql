ALTER TABLE t_lqg_embed
    ALTER COLUMN sample_id DROP NOT NULL,
    ADD COLUMN manual_sample_no VARCHAR(64);

COMMENT ON COLUMN t_lqg_embed.sample_id IS '关联样本主档；内部手填样本编号时为空';
COMMENT ON COLUMN t_lqg_embed.manual_sample_no IS '内部人员手填的样本编号，不关联样本主档';

ALTER TABLE t_lqg_embed ADD CONSTRAINT ck_lqg_embed_sample_reference CHECK (
    (sample_id IS NOT NULL AND manual_sample_no IS NULL)
    OR (sample_id IS NULL AND submit_source = 'internal' AND manual_sample_no IS NOT NULL AND btrim(manual_sample_no) <> '')
);
