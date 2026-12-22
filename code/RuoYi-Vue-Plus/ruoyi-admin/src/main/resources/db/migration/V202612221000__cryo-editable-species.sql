ALTER TABLE t_lqg_cryo_batch ADD COLUMN species VARCHAR(50);

COMMENT ON COLUMN t_lqg_cryo_batch.species IS '冻存批次手填种属，为空时沿用已关联样本种属';
