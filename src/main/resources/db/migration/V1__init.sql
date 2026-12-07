-- 1 号：全新安装时建好全部公用的表，放进初始数据。
-- 栏目的数据表（域名_栏目英文代号）和站点自己的几张表（标签、标签关系、附件、图片使用、友情链接、字典，
-- 例如 域名__tag、域名__file）不在这里建：两个站点的内容不放在同一张表里，表名每个站点都不一样，
-- 新增站点、填域名、新建栏目时由程序去建。
-- 这个文件发布以后不能再改。以后要改数据库，新增 V2__xxx.sql、V3__xxx.sql……

CREATE TABLE sys_site (
  id INT NOT NULL AUTO_INCREMENT COMMENT '站点编号',
  name VARCHAR(100) NOT NULL COMMENT '站点名称',
  domain VARCHAR(100) DEFAULT NULL COMMENT '域名，小写，不带 http 和端口。填好后不能改',
  title VARCHAR(200) DEFAULT NULL COMMENT '网页标题',
  keywords VARCHAR(300) DEFAULT NULL COMMENT '搜索关键词',
  description VARCHAR(500) DEFAULT NULL COMMENT '站点简介',
  enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  is_default TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是不是默认站点：没被别的站点填过的域名和 IP 都打开它',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  api_key VARCHAR(64) DEFAULT NULL COMMENT '发布接口的密钥，空着表示没开',
  PRIMARY KEY (id),
  UNIQUE KEY uk_site_domain (domain)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站点';

CREATE TABLE sys_role (
  id INT NOT NULL AUTO_INCREMENT COMMENT '角色编号',
  name VARCHAR(50) NOT NULL COMMENT '角色名称',
  description VARCHAR(200) DEFAULT NULL COMMENT '角色说明',
  all_modules TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否拥有全部菜单',
  need_review TINYINT(1) NOT NULL DEFAULT 0 COMMENT '发布的内容要不要审核',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色';

CREATE TABLE sys_role_module (
  role_id INT NOT NULL COMMENT '角色编号',
  module_code VARCHAR(50) NOT NULL COMMENT '菜单代号',
  PRIMARY KEY (role_id, module_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色可以使用的菜单';

CREATE TABLE sys_user (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户编号',
  username VARCHAR(50) NOT NULL COMMENT '登录账号',
  password_hash VARCHAR(100) NOT NULL COMMENT '加密后的密码',
  nickname VARCHAR(50) NOT NULL COMMENT '显示名称',
  role_id INT NOT NULL COMMENT '角色编号',
  enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  last_login_at DATETIME DEFAULT NULL COMMENT '最近登录时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_username (username),
  KEY idx_user_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台用户';

-- 栏目：一个栏目 = 一种内容 = 一张自己的数据表（table_name）= 一套模板
CREATE TABLE cms_category (
  id INT NOT NULL AUTO_INCREMENT COMMENT '栏目编号',
  site_id INT NOT NULL COMMENT '所属站点',
  parent_id INT NOT NULL DEFAULT 0 COMMENT '上级栏目，0 表示没有上级',
  name VARCHAR(100) NOT NULL COMMENT '栏目名称',
  code VARCHAR(50) NOT NULL COMMENT '栏目英文代号，用在网址里',
  type_code VARCHAR(30) DEFAULT NULL COMMENT '栏目类型的代号，建好后不能换',
  table_name VARCHAR(64) NOT NULL COMMENT '存放这个栏目内容的数据表',
  title VARCHAR(200) DEFAULT NULL COMMENT '栏目页的网页标题，不填就用"栏目名称 - 站点名称"',
  keywords VARCHAR(300) DEFAULT NULL COMMENT '搜索关键词，不填就用站点的',
  description VARCHAR(500) DEFAULT NULL COMMENT '栏目简介，不填就用站点的',
  sort INT NOT NULL DEFAULT 0 COMMENT '排序，数字小的在前',
  visible TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否显示',
  page_size INT NOT NULL DEFAULT 10 COMMENT '栏目页每页显示几条内容',
  list_template VARCHAR(120) DEFAULT NULL COMMENT '列表模板（单页栏目是单页模板）的文件名',
  detail_template VARCHAR(120) DEFAULT NULL COMMENT '内容模板的文件名，单页栏目没有',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_category_code (site_id, code),
  KEY idx_category_sort (site_id, sort),
  KEY idx_category_table (table_name),
  KEY idx_category_parent (site_id, parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='栏目';

CREATE TABLE cms_category_field (
  id INT NOT NULL AUTO_INCREMENT COMMENT '字段编号',
  category_id INT NOT NULL COMMENT '所属栏目',
  code VARCHAR(30) NOT NULL COMMENT '字段英文代号，也是栏目数据表里的字段名',
  name VARCHAR(50) NOT NULL COMMENT '字段名称，显示在表单上',
  field_type VARCHAR(20) NOT NULL COMMENT '字段类型：TEXT 单行文字，TEXTAREA 多行文字，RICHTEXT 带排版的正文，INTEGER 整数，DECIMAL 小数，DATETIME 日期时间，IMAGE 单张图片，IMAGES 多张图片，SELECT 下拉选择',
  required TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否必填',
  max_length INT DEFAULT NULL COMMENT '单行文字最多多少个字',
  decimal_scale INT DEFAULT NULL COMMENT '小数保留几位',
  options VARCHAR(2000) DEFAULT NULL COMMENT '下拉选择的选项，一行一个',
  hint VARCHAR(200) DEFAULT NULL COMMENT '显示在输入框下面的填写说明',
  indexed TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否建了索引，用来按这个字段排序和筛选',
  sort INT NOT NULL DEFAULT 0 COMMENT '排序，数字小的在前',
  PRIMARY KEY (id),
  UNIQUE KEY uk_category_field_code (category_id, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='栏目的字段';

CREATE TABLE log_operate (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '日志编号',
  site_id INT DEFAULT NULL COMMENT '所属站点',
  user_id BIGINT DEFAULT NULL COMMENT '操作人编号',
  username VARCHAR(50) DEFAULT NULL COMMENT '操作人账号',
  module_code VARCHAR(50) DEFAULT NULL COMMENT '菜单代号',
  action VARCHAR(50) NOT NULL COMMENT '做了什么操作',
  detail VARCHAR(1000) DEFAULT NULL COMMENT '操作详情',
  ip VARCHAR(64) DEFAULT NULL COMMENT '来源地址',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (id),
  KEY idx_log_time (site_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志';

-- ---------- 初始数据 ----------

-- 默认站点先不填域名，第一次进后台时由用户自己填
INSERT INTO sys_site (id, name, is_default) VALUES (1, '默认站点', 1);

INSERT INTO sys_role (id, name, description, all_modules) VALUES
  (1, '超级管理员', '可以使用全部菜单', 1),
  (2, '编辑', '只能使用内容管理下的菜单', 0);

INSERT INTO sys_role_module (role_id, module_code) VALUES
  (2, 'category'),
  (2, 'content'),
  (2, 'file');

-- 初始账号：admin 密码 admin，editor 密码 editor。这里存的是加密后的结果。
INSERT INTO sys_user (username, password_hash, nickname, role_id) VALUES
  ('admin', '$2a$10$z5UGdafSKvxEspawoC.by.ARpimOfmtSfOBqF6YHtJzwrq5Eqk.dW', '管理员', 1),
  ('editor', '$2a$10$RzbrNbyYeYgu7zrcFdSGr.oYeOX37/gfsdK9D3KvyiYuP2g7/zpN2', '编辑', 2);
