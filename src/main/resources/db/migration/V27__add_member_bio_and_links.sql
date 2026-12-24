-- 4-2 프로필: 자기소개(bio)와 소개 링크 목록(links, 최대 3개) 추가
ALTER TABLE member ADD COLUMN bio VARCHAR(100);
ALTER TABLE member ADD COLUMN links JSONB NOT NULL DEFAULT '[]'::jsonb;

-- 기존 소개 링크(portfolio_link) 1개를 링크 목록으로 옮긴다 (종류는 ETC)
UPDATE member
SET links = jsonb_build_array(jsonb_build_object('type', 'ETC', 'url', portfolio_link))
WHERE portfolio_link IS NOT NULL AND portfolio_link <> '';
