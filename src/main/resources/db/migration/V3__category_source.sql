-- 数据库升级第 3 号：栏目多记一项"调用栏目"。专题栏目用它记自己把哪个栏目的内容聚到专题页上，别的类型的栏目是 0
ALTER TABLE cms_category
  ADD COLUMN source_category_id INT NOT NULL DEFAULT 0 COMMENT '专题栏目调用哪个栏目的内容，0 表示没有' AFTER detail_template;
