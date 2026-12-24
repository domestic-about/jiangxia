ALTER TABLE t_lqg_embed ADD COLUMN IF NOT EXISTS species VARCHAR(50);

COMMENT ON COLUMN t_lqg_embed.species IS '石蜡包埋记录手填种属，为空时沿用已关联样本种属';

ALTER TABLE t_lqg_cryo_batch ALTER COLUMN passage DROP NOT NULL;

COMMENT ON COLUMN t_lqg_cryo_batch.passage IS '代数，选填，有值时形如 P3（正则 ^P\d{1,3}$）；同一样本多条批次的代数不要求连续';
