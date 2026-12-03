-- ----------------------------
-- 1、建表说明与删除段（先删旧遗留表，再删并重建本阶段 19 张表）
-- ----------------------------

-- 旧分析 / 评分（只删不建；先删除下游评分，再删除分析）
DROP TABLE IF EXISTS `fx67ll_dortmund_match_score`;
DROP TABLE IF EXISTS `fx67ll_dortmund_match_analysis`;

-- 旧 AI 模块（只删不建；模板引用分组、场景、模型，模型引用密钥表）
DROP TABLE IF EXISTS `fx67ll_ai_prompt_template`;
DROP TABLE IF EXISTS `fx67ll_ai_request_log`;
DROP TABLE IF EXISTS `fx67ll_ai_request_daily_log`;
DROP TABLE IF EXISTS `fx67ll_ai_request_monthly_log`;
DROP TABLE IF EXISTS `fx67ll_ai_request_yearly_log`;
DROP TABLE IF EXISTS `fx67ll_ai_request_limit_rule`;
DROP TABLE IF EXISTS `fx67ll_ai_prompt_group`;
DROP TABLE IF EXISTS `fx67ll_ai_prompt_scene`;
DROP TABLE IF EXISTS `fx67ll_ai_prompt_model`;

-- 本阶段表（先删除子表，再删除父表）
DROP TABLE IF EXISTS `fx67ll_dortmund_round_plan_rel`;
DROP TABLE IF EXISTS `fx67ll_dortmund_extra_plan_rel`;
DROP TABLE IF EXISTS `fx67ll_dortmund_extra_simulate`;
DROP TABLE IF EXISTS `fx67ll_dortmund_extra_simulate_version`;
DROP TABLE IF EXISTS `fx67ll_dortmund_extra`;
DROP TABLE IF EXISTS `fx67ll_dortmund_plan_match_rel`;
DROP TABLE IF EXISTS `fx67ll_dortmund_plan_return_rel`;
DROP TABLE IF EXISTS `fx67ll_dortmund_return_image`;
DROP TABLE IF EXISTS `fx67ll_dortmund_return_combination_item`;
DROP TABLE IF EXISTS `fx67ll_dortmund_return_combination`;
DROP TABLE IF EXISTS `fx67ll_dortmund_return_evidence`;
DROP TABLE IF EXISTS `fx67ll_dortmund_return_generation`;
DROP TABLE IF EXISTS `fx67ll_dortmund_odds`;
DROP TABLE IF EXISTS `fx67ll_dortmund_plan`;
DROP TABLE IF EXISTS `fx67ll_dortmund_info_point_team_rel`;
DROP TABLE IF EXISTS `fx67ll_dortmund_info_point`;
DROP TABLE IF EXISTS `fx67ll_dortmund_match`;
DROP TABLE IF EXISTS `fx67ll_dortmund_team`;
DROP TABLE IF EXISTS `fx67ll_dortmund_season`;

-- ----------------------------
-- 2、赛季管理表（结构保持现状）
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_season` (
  `season_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '赛季唯一标识（主键）',
  `season_code` varchar(23) NOT NULL COMMENT '赛季业务编码（全局唯一，不按用户拆分，如2025-2026_Bundesliga）',
  `season_name` varchar(233) NOT NULL COMMENT '赛季业务名称（如2025-2026赛季德甲联赛）',
  `season_start_date` date NOT NULL COMMENT '赛季开始日期',
  `season_end_date` date NOT NULL COMMENT '赛季结束日期',
  `season_status` char(1) NOT NULL DEFAULT '0' COMMENT '赛季状态（字典码：0-进行中，1-已结束，2-未开始）',
  `season_sort` int(4) DEFAULT 0 COMMENT '赛季展示排序（升序排列，数值越小越靠前）',
  `season_remark` varchar(1023) DEFAULT '' COMMENT '赛季业务备注（说明赛事级别、规则等）',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录最后更新者用户名',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '逻辑删除标志（字典码：0-存在，2-已删除）',
  PRIMARY KEY (`season_id`),
  UNIQUE KEY `uk_season_code` (`season_code`) COMMENT '赛季编码全局唯一索引（不参与 user_id 隔离）',
  KEY `idx_season_status` (`season_status`) COMMENT '赛季状态索引（加速筛选进行中/已结束赛季）',
  KEY `idx_season_sort` (`season_sort`) COMMENT '赛季排序索引（加速前端展示排序）',
  KEY `idx_user_id_status` (`user_id`, `season_status`) COMMENT '用户+状态组合索引（优化按用户筛选进行中赛季）'
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='赛季管理表';

-- ----------------------------
-- 3、球队管理表（结构保持现状）
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_team` (
  `team_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '球队唯一标识（主键）',
  `team_code` varchar(23) NOT NULL COMMENT '球队业务编码（全局唯一，不按用户拆分，如DORTMUND、BAYERN）',
  `team_name` varchar(233) NOT NULL COMMENT '球队全称（如多特蒙德足球俱乐部）',
  `team_name_short` varchar(10) NOT NULL COMMENT '球队简称或昵称（如我横、大黄蜂）',
  `team_name_en` varchar(233) NOT NULL COMMENT '球队英文全称（如Borussia Dortmund）',
  `team_logo_url` varchar(1023) NOT NULL COMMENT '球队Logo图片URL地址',
  `team_venue` varchar(233) NOT NULL COMMENT '球队主场（如伊杜纳信号公园球场）',
  `team_country` varchar(23) NOT NULL COMMENT '球队所属地区/联赛（如德甲、英超、日职；同一国家多级联赛时填写具体联赛）',
  `team_tag` varchar(1023) NOT NULL COMMENT '球队标签（如主场龙、客场虫，只做展示）',
  `team_status` char(1) NOT NULL DEFAULT '0' COMMENT '球队状态（字典码：0-启用，1-停用）',
  `team_sort` int(4) DEFAULT 0 COMMENT '球队展示排序（升序排列，数值越小越靠前）',
  `team_remark` varchar(1023) DEFAULT '' COMMENT '球队业务备注',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录最后更新者用户名',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '逻辑删除标志（字典码：0-存在，2-已删除）',
  PRIMARY KEY (`team_id`),
  UNIQUE KEY `uk_team_code` (`team_code`) COMMENT '球队编码全局唯一索引（不参与 user_id 隔离）',
  KEY `idx_team_status` (`team_status`) COMMENT '球队状态索引（加速筛选启用/停用球队）',
  KEY `idx_team_sort` (`team_sort`) COMMENT '球队排序索引（加速前端展示排序）',
  KEY `idx_team_country` (`team_country`) COMMENT '球队地区/联赛索引（加速按联赛筛选球队）',
  KEY `idx_user_id_country` (`user_id`, `team_country`) COMMENT '用户+地区/联赛组合索引（优化按用户筛选某联赛球队）'
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='球队管理表';

-- ----------------------------
-- 4、比赛记录表（本阶段校准：唯一索引、分析次数默认值、赛果空值、状态注释）
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_match` (
  `match_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '比赛唯一标识（主键）',
  `match_code` varchar(23) NOT NULL COMMENT '官方比赛标识（全局唯一，不按用户拆分，创建后不可修改）',
  `season_id` bigint(20) NOT NULL COMMENT '所属赛季ID（外键，关联fx67ll_dortmund_season.season_id）',
  `home_team_id` bigint(20) NOT NULL COMMENT '主队球队ID（外键，关联fx67ll_dortmund_team.team_id）',
  `away_team_id` bigint(20) NOT NULL COMMENT '客队球队ID（外键，关联fx67ll_dortmund_team.team_id）',
  `match_time` datetime NOT NULL COMMENT '比赛开球时间',
  `match_venue` varchar(233) DEFAULT '' COMMENT '球队主场名称（随主队主场维护，用于比赛场地展示与筛选）',
  `match_status` char(1) NOT NULL DEFAULT '0' COMMENT '比赛状态（字典码：0-正常，1-关闭，沿用sys_notice_status，表示资料状态；默认0）',
  `analysis_count` int(11) unsigned NOT NULL DEFAULT 0 COMMENT 'AI分析次数（统计该比赛已生成的分析报告数量，只由服务端维护）',
  `match_result` char(1) DEFAULT NULL COMMENT '比赛结果（字典码：0-主队胜，1-平局，2-客队胜；未产生赛果时为空）',
  `odds_result` varchar(23) DEFAULT NULL COMMENT '倍率赛果（逗号分隔的倍率类型编码：HW-主胜、DR-平、AW-客胜、HH-让分主胜、HD-让分平、HA-让分客胜；可多选）',
  `match_remark` varchar(1023) DEFAULT '' COMMENT '比赛业务备注（如轮次、特殊说明）',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录最后更新者用户名',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '逻辑删除标志（字典码：0-存在，2-已删除）',
  PRIMARY KEY (`match_id`),
  UNIQUE KEY `uk_match_code` (`match_code`) COMMENT '官方比赛标识全局唯一索引（不参与 user_id 隔离）',
  UNIQUE KEY `uk_season_home_away_time` (`season_id`, `home_team_id`, `away_team_id`, `match_time`) COMMENT '赛季+主队+客队+开赛时间唯一索引（重复时改选已有比赛；前缀同时覆盖按赛季查询和赛季外键）',
  KEY `idx_home_team_id` (`home_team_id`) COMMENT '主队ID索引（主队外键和主队搜索）',
  KEY `idx_away_team_id` (`away_team_id`) COMMENT '客队ID索引（客队外键和客队搜索）',
  KEY `idx_match_time` (`match_time`) COMMENT '开赛时间索引（总览按时间范围查询和倒序）',
  KEY `idx_season_match_time` (`season_id`, `match_time`) COMMENT '赛季+时间组合索引（某赛季比赛按时间排序）',
  KEY `idx_status_match_time` (`match_status`, `match_time`) COMMENT '状态+时间组合索引（选择器只取正常比赛并按时间排序）',
  KEY `idx_user_id` (`user_id`) COMMENT '用户ID索引（数据范围过滤）',
  FOREIGN KEY (`season_id`) REFERENCES `fx67ll_dortmund_season`(`season_id`) ON DELETE RESTRICT,
  FOREIGN KEY (`home_team_id`) REFERENCES `fx67ll_dortmund_team`(`team_id`) ON DELETE RESTRICT,
  FOREIGN KEY (`away_team_id`) REFERENCES `fx67ll_dortmund_team`(`team_id`) ON DELETE RESTRICT
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='比赛记录表';

-- ----------------------------
-- 5、统一信息点表
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_info_point` (
  `info_point_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '信息点唯一标识（主键）',
  `info_point_type` char(1) NOT NULL COMMENT '信息点类型（T-赛季球队信息点，M-比赛临时信息点；创建后不可修改）',
  `season_id` bigint(20) DEFAULT NULL COMMENT 'T类型所属赛季ID（外键，关联fx67ll_dortmund_season.season_id；创建后不可修改；M类型为空）',
  `match_id` bigint(20) DEFAULT NULL COMMENT 'M类型所属比赛ID（外键，关联fx67ll_dortmund_match.match_id；创建后不可修改；T类型为空）',
  `point_title` varchar(233) NOT NULL COMMENT '标题',
  `point_content` mediumtext NOT NULL COMMENT '客观信息内容',
  `source_name` varchar(233) NOT NULL COMMENT '信息来源名称',
  `source_url` varchar(1023) DEFAULT NULL COMMENT '来源地址',
  `source_publish_time` datetime DEFAULT NULL COMMENT '来源发布时间',
  `collect_time` datetime NOT NULL COMMENT '采集或录入时间',
  `effective_start_time` datetime DEFAULT NULL COMMENT '生效时间（空表示该端不限制）',
  `effective_end_time` datetime DEFAULT NULL COMMENT '失效时间（空表示该端不限制）',
  `point_status` char(1) NOT NULL DEFAULT '0' COMMENT '信息点状态（0-启用，1-停用，复用sys_normal_disable）',
  `allow_public` char(1) NOT NULL DEFAULT '0' COMMENT '是否可公开（0-不可公开，1-可公开，字典fx67ll_dortmund_allow_public）',
  `point_remark` varchar(1023) DEFAULT NULL COMMENT '备注',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID（服务端写入）',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录最后更新者用户名',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  PRIMARY KEY (`info_point_id`),
  KEY `idx_info_point_type` (`info_point_type`) COMMENT '信息点类型索引',
  KEY `idx_season_id` (`season_id`) COMMENT '赛季ID索引',
  KEY `idx_match_id` (`match_id`) COMMENT '比赛ID索引',
  KEY `idx_point_status` (`point_status`) COMMENT '信息点状态索引',
  KEY `idx_user_id_type` (`user_id`, `info_point_type`) COMMENT '用户+类型组合索引',
  FOREIGN KEY (`season_id`) REFERENCES `fx67ll_dortmund_season`(`season_id`) ON DELETE RESTRICT,
  FOREIGN KEY (`match_id`) REFERENCES `fx67ll_dortmund_match`(`match_id`) ON DELETE RESTRICT
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='统一信息点表';

-- ----------------------------
-- 6、信息点球队关联表
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_info_point_team_rel` (
  `relation_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '关联唯一标识（主键）',
  `info_point_id` bigint(20) NOT NULL COMMENT '信息点ID（必须指向T类型，由服务层校验；外键关联fx67ll_dortmund_info_point.info_point_id）',
  `team_id` bigint(20) NOT NULL COMMENT '球队ID（外键，关联fx67ll_dortmund_team.team_id）',
  `relation_status` char(1) NOT NULL DEFAULT '0' COMMENT '关联状态（0-有效，1-停用，复用sys_normal_disable）',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录最后更新者用户名',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  PRIMARY KEY (`relation_id`),
  UNIQUE KEY `uk_info_point_team` (`info_point_id`, `team_id`) COMMENT '同一信息点与球队只保留一行（停用行同样占用）',
  KEY `idx_team_id` (`team_id`) COMMENT '球队ID索引（按球队反查信息点）',
  FOREIGN KEY (`info_point_id`) REFERENCES `fx67ll_dortmund_info_point`(`info_point_id`) ON DELETE RESTRICT,
  FOREIGN KEY (`team_id`) REFERENCES `fx67ll_dortmund_team`(`team_id`) ON DELETE RESTRICT
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='信息点球队关联表';

-- ----------------------------
-- 7、odds快照表
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_odds` (
  `odds_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'odds快照唯一标识（主键）',
  `match_id` bigint(20) NOT NULL COMMENT '所属比赛ID（外键）',
  `odds_code` varchar(23) NOT NULL COMMENT 'odds快照业务编码（用户内唯一）',
  `source_time` datetime NOT NULL COMMENT '该组odds对应时间',
  `handicap_value` decimal(8,2) NOT NULL COMMENT '让分值（完整六类odds固定必填）',
  `home_win_odds` decimal(10,4) NOT NULL COMMENT '主胜倍率',
  `home_win_weight` int(11) DEFAULT NULL COMMENT '主胜权重×10000（0-10000；界面/API为0.0000-1.0000，空值按10000）',
  `draw_odds` decimal(10,4) NOT NULL COMMENT '平倍率',
  `draw_weight` int(11) DEFAULT NULL COMMENT '平权重×10000（0-10000；界面/API为0.0000-1.0000，空值按10000）',
  `away_win_odds` decimal(10,4) NOT NULL COMMENT '客胜倍率',
  `away_win_weight` int(11) DEFAULT NULL COMMENT '客胜权重×10000（0-10000；界面/API为0.0000-1.0000，空值按10000）',
  `handicap_home_win_odds` decimal(10,4) NOT NULL COMMENT '让分主胜倍率',
  `handicap_home_win_weight` int(11) DEFAULT NULL COMMENT '让分主胜权重×10000（0-10000；界面/API为0.0000-1.0000，空值按10000）',
  `handicap_draw_odds` decimal(10,4) NOT NULL COMMENT '让分平倍率',
  `handicap_draw_weight` int(11) DEFAULT NULL COMMENT '让分平权重×10000（0-10000；界面/API为0.0000-1.0000，空值按10000）',
  `handicap_away_win_odds` decimal(10,4) NOT NULL COMMENT '让分客胜倍率',
  `handicap_away_win_weight` int(11) DEFAULT NULL COMMENT '让分客胜权重×10000（0-10000；界面/API为0.0000-1.0000，空值按10000）',
  `active_flag` char(1) NOT NULL DEFAULT 'N' COMMENT '当前有效记录（复用sys_yes_no）',
  `odds_remark` varchar(1023) DEFAULT NULL COMMENT '来源说明或业务备注',
  `user_id` bigint(20) NOT NULL COMMENT '服务端写入的归属用户',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录最后更新者用户名',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '逻辑删除标志（0-存在，2-已删除）',
  PRIMARY KEY (`odds_id`),
  UNIQUE KEY `uk_odds_user_code` (`user_id`, `odds_code`) COMMENT '用户+odds编码唯一索引',
  KEY `idx_odds_match_time` (`match_id`, `source_time`) COMMENT '比赛+来源时间索引',
  KEY `idx_odds_match_active` (`match_id`, `active_flag`) COMMENT '比赛+有效状态索引',
  FOREIGN KEY (`match_id`) REFERENCES `fx67ll_dortmund_match` (`match_id`) ON DELETE RESTRICT
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='比赛odds快照表';

-- ----------------------------
-- 8、回报组合生成批次表
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_return_generation` (
  `generation_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '生成批次唯一标识（主键）',
  `generation_code` varchar(23) NOT NULL COMMENT '生成批次业务编码（用户内唯一）',
  `generation_mode` char(1) NOT NULL COMMENT '生成模式（S-主观模式，A-AI辅助模式，M-手动补充模式）',
  `input_amount` decimal(14,2) NOT NULL COMMENT '基础金额',
  `target_amount` decimal(14,2) NOT NULL COMMENT '目标金额',
  `request_snapshot` mediumtext NOT NULL COMMENT '业务输入JSON快照（不含AI治理元数据）',
  `generation_status` char(1) NOT NULL DEFAULT '0' COMMENT '生成状态（0-处理中，1-成功，2-失败，3-待人工导入，复用fx67ll_ai_analysis_status）',
  `generation_remark` varchar(1023) DEFAULT NULL COMMENT '成功或失败的最新受控备注',
  `generated_count` int(11) unsigned NOT NULL DEFAULT 0 COMMENT '后端校验通过并落库的组合数',
  `started_time` datetime NOT NULL COMMENT '生成批次受理并开始排队的时间；实际worker领取时间由lease_expire_time与尝试次数体现',
  `finished_time` datetime DEFAULT NULL COMMENT '生成批次业务结束时间',
  `user_id` bigint(20) NOT NULL COMMENT '归属用户',
  `client_request_id` varchar(64) NOT NULL COMMENT '客户端幂等请求号（同一用户内唯一）',
  `worker_id` varchar(64) DEFAULT NULL COMMENT '当前异步任务租约持有者',
  `lease_expire_time` datetime DEFAULT NULL COMMENT '异步任务租约到期时间',
  `attempt_count` int(11) NOT NULL DEFAULT 0 COMMENT '已尝试次数（含当前执行）',
  `max_attempts` int(11) NOT NULL DEFAULT 3 COMMENT '最大尝试次数',
  `next_retry_time` datetime DEFAULT NULL COMMENT '下次允许重试时间',
  `result_source` char(1) NOT NULL DEFAULT 'A' COMMENT '结果来源（A-自动AI，M-人工AI处理，L-手动补充模式）',
  `manual_import_by` varchar(64) DEFAULT NULL COMMENT '人工导入操作人用户名',
  `manual_import_time` datetime DEFAULT NULL COMMENT '人工导入完成时间',
  `data_as_of` datetime NOT NULL COMMENT '业务快照数据截止时间（受理批次时冻结）',
  `ai_scene_code` varchar(64) NOT NULL DEFAULT 'DORTMUND_RETURN_COMBINATION' COMMENT '通用AI场景编码，稳定值不随供应商、模型或模板变化',
  `ai_contract_version` varchar(32) NOT NULL DEFAULT '2.1' COMMENT 'AI标准化响应契约版本（自动AI为2.1，人工AI为1.0）',
  `ai_plan_run_ref` varchar(128) DEFAULT NULL COMMENT '证据规划调用的供应商无关引用，不建外键',
  `ai_analysis_run_ref` varchar(128) DEFAULT NULL COMMENT '最终分析调用的供应商无关引用，不建外键',
  `ai_plan_input_snapshot` mediumtext COMMENT '证据规划调用的业务输入快照，仅含业务数据',
  `ai_analysis_input_snapshot` mediumtext COMMENT '最终分析调用的业务输入快照，仅含业务数据',
  `ai_call_refs` mediumtext COMMENT '供应商无关的调用阶段审计数组（阶段、场景、契约版本、请求号和耗时）',
  `ai_result_snapshot` mediumtext COMMENT '标准化AI结果快照（analysisContent与candidates），不含供应商、模型、Prompt、Token、费用等治理元数据',
  `ai_evidence_status` char(1) NOT NULL DEFAULT 'N' COMMENT '自动AI证据流程状态（N-不适用，P-规划或检索中，R-检索完成，S-证据已固化，F-失败）',
  `ai_evidence_plan` mediumtext COMMENT '自动AI证据检索计划快照，仅供审计与后续通用AI模块复用',
  `ai_evidence_error` varchar(1023) DEFAULT NULL COMMENT '自动AI证据规划或检索的受控错误摘要',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录最后更新者用户名',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  PRIMARY KEY (`generation_id`),
  UNIQUE KEY `uk_generation_user_code` (`user_id`, `generation_code`) COMMENT '用户+批次编码唯一索引',
  UNIQUE KEY `uk_generation_client_request` (`user_id`, `client_request_id`) COMMENT '用户+客户端请求号幂等唯一索引',
  KEY `idx_generation_user_status_time` (`user_id`, `generation_status`, `create_time`) COMMENT '用户+状态+创建时间索引',
  KEY `idx_generation_mode_time` (`generation_mode`, `create_time`) COMMENT '模式+创建时间索引',
  KEY `idx_generation_source_time` (`result_source`, `create_time`) COMMENT '结果来源+创建时间索引',
  KEY `idx_generation_ai_plan_run_ref` (`ai_plan_run_ref`) COMMENT '证据规划调用引用检索索引',
  KEY `idx_generation_ai_analysis_run_ref` (`ai_analysis_run_ref`) COMMENT '最终分析调用引用检索索引',
  KEY `idx_generation_evidence_status` (`ai_evidence_status`) COMMENT '证据流程状态检索索引',
  KEY `idx_generation_dispatch` (`generation_status`, `lease_expire_time`, `next_retry_time`, `create_time`) COMMENT '异步任务领取与租约恢复索引'
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='回报组合生成批次表';

-- ----------------------------
-- 9、回报组合证据表（自动AI专用）
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_return_evidence` (
  `evidence_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '证据唯一标识（主键）',
  `generation_id` bigint(20) NOT NULL COMMENT '所属生成批次ID（外键）',
  `evidence_code` varchar(64) NOT NULL COMMENT 'AI可引用的稳定证据编码（S-业务证据，R-检索证据）',
  `match_id` bigint(20) NOT NULL COMMENT '关联比赛ID（外键）',
  `evidence_origin` char(1) NOT NULL COMMENT '证据来源（S-提交时冻结的业务证据，R-系统受控检索证据）',
  `evidence_type` varchar(64) NOT NULL COMMENT '证据类型（MATCH_CONTEXT、TEAM_CONTEXT、SEASON_INFO、MATCH_INFO、ODDS、RETRIEVAL）',
  `source_ref_id` varchar(64) DEFAULT NULL COMMENT '原始业务主键或检索条目序号',
  `plan_query` varchar(512) DEFAULT NULL COMMENT '触发系统检索的AI规划查询',
  `title` varchar(512) DEFAULT NULL COMMENT '证据标题',
  `content` mediumtext COMMENT '清洗、规范化并冻结后的证据正文',
  `source_name` varchar(233) DEFAULT NULL COMMENT '来源名称，仅来自后端记录',
  `source_url` varchar(1023) DEFAULT NULL COMMENT '来源地址，仅来自后端记录，不接受AI生成URL',
  `published_time` datetime DEFAULT NULL COMMENT '来源发布时间（可空）',
  `retrieved_time` datetime DEFAULT NULL COMMENT '系统检索时间（业务证据为空）',
  `content_hash` char(64) NOT NULL COMMENT '规范化证据内容SHA-256',
  `source_tier` varchar(32) NOT NULL DEFAULT 'UNKNOWN' COMMENT '供应商无关来源层级（OFFICIAL/MAJOR_MEDIA/SPECIALIST/AGGREGATOR/UNKNOWN）',
  `confidence` decimal(5,2) DEFAULT NULL COMMENT '系统证据置信度（可空）',
  `create_by` varchar(64) DEFAULT '' COMMENT '固化操作人用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  PRIMARY KEY (`evidence_id`),
  UNIQUE KEY `uk_return_evidence_code` (`generation_id`, `evidence_code`) COMMENT '批次+证据编码唯一索引',
  KEY `idx_return_evidence_generation` (`generation_id`) COMMENT '按批次查询冻结证据',
  KEY `idx_return_evidence_match` (`generation_id`, `match_id`) COMMENT '按批次+比赛查询证据',
  KEY `idx_return_evidence_type` (`generation_id`, `evidence_type`) COMMENT '按批次+证据类型查询',
  KEY `idx_return_evidence_tier` (`generation_id`, `source_tier`) COMMENT '按批次+来源层级查询',
  FOREIGN KEY (`generation_id`) REFERENCES `fx67ll_dortmund_return_generation` (`generation_id`) ON DELETE RESTRICT,
  FOREIGN KEY (`match_id`) REFERENCES `fx67ll_dortmund_match` (`match_id`) ON DELETE RESTRICT
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='回报组合证据冻结表（自动AI专用）';

-- ----------------------------
-- 10、回报组合主表
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_return_combination` (
  `combination_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '回报组合唯一标识（主键）',
  `generation_id` bigint(20) NOT NULL COMMENT '所属生成批次ID（外键）',
  `combination_code` varchar(23) NOT NULL COMMENT '组合业务编码（用户内唯一）',
  `combination_title` varchar(233) NOT NULL COMMENT '组合短标题',
  `combination_reason` varchar(2047) DEFAULT NULL COMMENT '组合简要理由',
  `combined_odds` decimal(18,6) NOT NULL COMMENT '明细倍率快照乘积',
  `estimated_return` decimal(14,2) NOT NULL COMMENT '基础金额乘组合倍率得到的预计回报',
  `deviation_amount` decimal(14,2) NOT NULL COMMENT '预计回报减目标金额',
  `actual_principal` decimal(14,2) DEFAULT NULL COMMENT '实际本金（选填，非组合金额公式输入）',
  `actual_odds` decimal(18,6) DEFAULT NULL COMMENT '实际倍率（选填，非组合金额公式输入）',
  `actual_return` decimal(14,2) DEFAULT NULL COMMENT '实际回报（选填，非组合金额公式输入）',
  `adopted_flag` char(1) NOT NULL DEFAULT 'N' COMMENT '是否采用（复用sys_yes_no）',
  `review_by` varchar(64) DEFAULT NULL COMMENT '最近决定采用状态的用户名',
  `review_time` datetime DEFAULT NULL COMMENT '最近决定采用状态的时间',
  `verification_status` char(1) DEFAULT NULL COMMENT '赛果核验状态（复用sys_yes_no：Y-已达成，N-未达成，空-未核验）',
  `verify_by` varchar(64) DEFAULT NULL COMMENT '最近执行赛果核验的用户名',
  `verify_time` datetime DEFAULT NULL COMMENT '最近执行赛果核验的时间',
  `combination_remark` mediumtext COMMENT '完整业务分析内容及组合处理备注（不含AI治理元数据）',
  `evidence_chain` mediumtext COMMENT '候选完整证据链JSON，仅用于自动AI复核，不参与任何金额计算',
  `ai_confidence` int(11) DEFAULT NULL COMMENT '候选置信度（0-100），仅用于复核与排序，不参与任何金额计算',
  `risk_notes` varchar(2047) DEFAULT NULL COMMENT '候选风险说明，仅用于复核',
  `user_id` bigint(20) NOT NULL COMMENT '归属用户',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录最后更新者用户名',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  PRIMARY KEY (`combination_id`),
  UNIQUE KEY `uk_combination_user_code` (`user_id`, `combination_code`) COMMENT '用户+组合编码唯一索引',
  KEY `idx_combination_generation` (`generation_id`) COMMENT '按生成批次查询组合',
  KEY `idx_combination_user_adopted_time` (`user_id`, `adopted_flag`, `create_time`) COMMENT '用户+采用状态+创建时间索引',
  KEY `idx_combination_verification` (`verification_status`, `verify_time`) COMMENT '赛果核验状态+核验时间索引',
  FOREIGN KEY (`generation_id`) REFERENCES `fx67ll_dortmund_return_generation` (`generation_id`) ON DELETE RESTRICT
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='回报组合主表';

-- ----------------------------
-- 11、回报组合明细表
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_return_combination_item` (
  `item_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '组合明细唯一标识（主键）',
  `combination_id` bigint(20) NOT NULL COMMENT '所属组合ID（外键）',
  `match_id` bigint(20) NOT NULL COMMENT '比赛ID（外键）',
  `odds_id` bigint(20) NOT NULL COMMENT '生成时使用的odds快照ID（外键）',
  `selection_type` char(2) NOT NULL COMMENT '选择类型（HW/DR/AW/HH/HD/HA）',
  `odds_value_snapshot` decimal(10,4) NOT NULL COMMENT '生成时倍率值快照',
  `manual_weight_snapshot` int(11) DEFAULT NULL COMMENT '用户原始权重快照×10000（0-10000；界面/API为0.0000-1.0000）',
  `applied_weight` int(11) NOT NULL COMMENT 'AI评估权重×10000（0-10000；界面/API为0.0000-1.0000），仅用于解释与复核，不参与任何金额计算',
  `selection_reason` varchar(1023) DEFAULT NULL COMMENT '逐场选择理由快照，仅用于复核，不参与任何金额计算',
  `weight_rationale` mediumtext COMMENT '完整权重推导说明，仅用于自动AI复核，不参与任何金额计算',
  `evidence_refs` text COMMENT '本选择引用的候选证据因子编码JSON数组，仅用于复核',
  `counter_evidence_refs` text COMMENT '已考虑但未占主导的反向证据因子编码JSON数组，仅用于复核',
  `item_sort` int(4) NOT NULL DEFAULT 0 COMMENT '组合内展示顺序',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  PRIMARY KEY (`item_id`),
  UNIQUE KEY `uk_combination_match` (`combination_id`, `match_id`) COMMENT '同一组合内同一比赛只保留一行',
  KEY `idx_item_match` (`match_id`) COMMENT '按比赛反查组合明细',
  KEY `idx_item_odds` (`odds_id`) COMMENT '按odds反查组合明细',
  FOREIGN KEY (`combination_id`) REFERENCES `fx67ll_dortmund_return_combination` (`combination_id`) ON DELETE RESTRICT,
  FOREIGN KEY (`match_id`) REFERENCES `fx67ll_dortmund_match` (`match_id`) ON DELETE RESTRICT,
  FOREIGN KEY (`odds_id`) REFERENCES `fx67ll_dortmund_odds` (`odds_id`) ON DELETE RESTRICT
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='回报组合明细表';

-- ----------------------------
-- 12、回报组合图片登记表
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_return_image` (
  `image_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '图片登记唯一标识（主键）',
  `combination_id` bigint(20) DEFAULT NULL COMMENT '关联的回报组合ID；T状态未绑定时为空，B状态必须指向已采用组合',
  `item_id` bigint(20) DEFAULT NULL COMMENT '关联的组合明细ID；M模式必须指向具体比赛倍率明细，S/A模式为空',
  `object_key` varchar(512) NOT NULL COMMENT 'RuoYi返回的相对对象键，全局唯一，不保存服务器绝对路径',
  `original_name` varchar(255) DEFAULT NULL COMMENT '上传原始文件名',
  `content_type` varchar(128) DEFAULT NULL COMMENT '文件MIME类型',
  `file_size` bigint(20) NOT NULL DEFAULT 0 COMMENT '文件大小（字节）',
  `user_id` bigint(20) NOT NULL COMMENT '图片归属用户，必须与所属组合user_id一致',
  `image_state` char(1) NOT NULL DEFAULT 'T' COMMENT '图片状态（T-已存储未绑定，B-已绑定已采用组合，D-待删除，Q-隔离）',
  `expire_time` datetime DEFAULT NULL COMMENT 'T状态临时过期时间；B状态为空',
  `delete_attempts` int(11) NOT NULL DEFAULT 0 COMMENT '删除尝试次数',
  `next_retry_time` datetime DEFAULT NULL COMMENT 'D/Q状态下次删除重试时间',
  `last_error` varchar(500) DEFAULT NULL COMMENT '最近一次删除失败的受控错误摘要，不保存完整堆栈',
  `create_by` varchar(64) DEFAULT '' COMMENT '实际上传人用户名，用于审计',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录最后更新者用户名',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  PRIMARY KEY (`image_id`),
  UNIQUE KEY `uk_return_image_object_key` (`object_key`) COMMENT '对象键全局唯一',
  KEY `idx_return_image_combination_state` (`combination_id`, `image_state`) COMMENT '组合+状态索引（详情、计数与按组合清理）',
  KEY `idx_return_image_item_state` (`item_id`, `image_state`) COMMENT '明细+状态索引（M模式按明细计数与清理）',
  KEY `idx_return_image_user_state_time` (`user_id`, `image_state`, `create_time`) COMMENT '用户+状态+上传时间索引',
  KEY `idx_return_image_cleanup_expire` (`image_state`, `expire_time`) COMMENT 'T状态过期回收索引',
  KEY `idx_return_image_cleanup_retry` (`image_state`, `next_retry_time`) COMMENT 'D/Q状态重试回收索引',
  FOREIGN KEY (`combination_id`) REFERENCES `fx67ll_dortmund_return_combination` (`combination_id`) ON DELETE RESTRICT,
  FOREIGN KEY (`item_id`) REFERENCES `fx67ll_dortmund_return_combination_item` (`item_id`) ON DELETE RESTRICT
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='回报组合图片登记与孤儿回收表';

-- ----------------------------
-- 13、方案计划表（第 1.5 阶段最终定义）
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_plan` (
  `plan_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '方案计划唯一标识（主键）',
  `plan_content` varchar(1023) NOT NULL COMMENT '正文',
  `plan_expected_principal` decimal(24,2) DEFAULT NULL COMMENT '方案预计本金前端自动汇总或手工修正后的最终确认值，最多22位整数与2位小数',
  `plan_expected_odds` decimal(24,6) DEFAULT NULL COMMENT '方案预计倍率前端自动汇总或手工修正后的最终确认值，最多18位整数与6位小数',
  `plan_expected_return` decimal(24,2) DEFAULT NULL COMMENT '方案预计回报前端自动汇总或手工修正后的最终确认值，最多22位整数与2位小数',
  `plan_actual_principal` decimal(24,2) NOT NULL COMMENT '方案实际本金前端自动汇总或手工修正后的最终确认值，必填，最多22位整数与2位小数',
  `plan_actual_return` decimal(24,2) NOT NULL COMMENT '方案实际回报前端自动汇总或手工修正后的最终确认值，必填，允许为0',
  `plan_actual_odds` decimal(24,6) NOT NULL COMMENT '方案实际倍率前端自动汇总或手工修正后的最终确认值，必填，允许为0',
  `summary_content` mediumtext COMMENT '最近一次成功保存的方案计划摘要正文',
  `summary_update_flag` char(1) NOT NULL DEFAULT 'Y' COMMENT '摘要更新标记（Y-需要刷新，N-与当前数据一致）',
  `summary_update_time` datetime DEFAULT NULL COMMENT '最近一次成功保存摘要正文的时间',
  `plan_remark` varchar(1023) DEFAULT NULL COMMENT '其他说明',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID（服务端写入）',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录最后更新者用户名',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '逻辑删除标志（0-存在，2-已删除）',
  PRIMARY KEY (`plan_id`),
  KEY `idx_user_id` (`user_id`) COMMENT '按用户查询'
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='方案计划表';

-- ----------------------------
-- 14、方案计划与回报组合关系表
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_plan_return_rel` (
  `rel_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '关系唯一标识（主键）',
  `plan_id` bigint(20) NOT NULL COMMENT '方案计划ID（外键）',
  `combination_id` bigint(20) NOT NULL COMMENT '已采用组合ID（外键）',
  `rel_sort` int(4) NOT NULL DEFAULT 0 COMMENT '方案计划内展示顺序',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录最后更新者用户名',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  PRIMARY KEY (`rel_id`),
  UNIQUE KEY `uk_plan_return_combination` (`combination_id`) COMMENT '同一组合最多被一个方案计划使用',
  KEY `idx_plan_id` (`plan_id`) COMMENT '按方案计划查询并支撑plan_id外键',
  FOREIGN KEY (`plan_id`) REFERENCES `fx67ll_dortmund_plan` (`plan_id`) ON DELETE RESTRICT,
  FOREIGN KEY (`combination_id`) REFERENCES `fx67ll_dortmund_return_combination` (`combination_id`) ON DELETE RESTRICT
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='方案计划与回报组合关系表';

-- ----------------------------
-- 15、方案计划与比赛关系表
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_plan_match_rel` (
  `rel_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '关系唯一标识（主键）',
  `plan_id` bigint(20) NOT NULL COMMENT '方案计划ID（外键，关联fx67ll_dortmund_plan.plan_id）',
  `match_id` bigint(20) NOT NULL COMMENT '比赛ID（外键，关联fx67ll_dortmund_match.match_id）',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录最后更新者用户名',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  PRIMARY KEY (`rel_id`),
  UNIQUE KEY `uk_plan_match` (`plan_id`, `match_id`) COMMENT '同一方案计划与比赛只保留一行',
  KEY `idx_match_id` (`match_id`) COMMENT '按比赛反查方案计划',
  FOREIGN KEY (`plan_id`) REFERENCES `fx67ll_dortmund_plan`(`plan_id`) ON DELETE RESTRICT,
  FOREIGN KEY (`match_id`) REFERENCES `fx67ll_dortmund_match`(`match_id`) ON DELETE RESTRICT
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='方案计划与比赛关系表';

-- ----------------------------
-- 16、外快盈亏表（第 6 周，保留历史文本数值语义并补齐归属、时间默认值与索引）
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_extra` (
  `extra_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '外快记录主键',
  `extra_money` varchar(23) NOT NULL DEFAULT '0' COMMENT '当前外快总金额（十进制文本，服务端按BigDecimal转换，不参与SQL算术）',
  `is_win` char(1) DEFAULT 'N' COMMENT '是否盈利（Y是 N否）',
  `win_money` varchar(23) NOT NULL DEFAULT '0' COMMENT '外快盈亏金额（十进制文本，服务端按BigDecimal转换）',
  `seed_money` varchar(23) NOT NULL DEFAULT '0' COMMENT '当前投入本金（十进制文本，服务端按BigDecimal转换）',
  `save_money` varchar(23) NOT NULL DEFAULT '0' COMMENT '已经落袋为安的盈利金额（十进制文本，服务端按BigDecimal转换）',
  `target_money` varchar(23) NOT NULL DEFAULT '0' COMMENT '目标金额（十进制文本，服务端按BigDecimal转换）',
  `extra_remark` varchar(1023) DEFAULT '' COMMENT '外快盈亏备注',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 2代表删除）',
  `user_id` bigint(20) NOT NULL COMMENT '归属用户ID（服务端写入）',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录更新时间',
  PRIMARY KEY (`extra_id`),
  KEY `idx_extra_user_create_time` (`user_id`, `create_time`) COMMENT '用户+创建时间索引（历史列表与APP查询）',
  KEY `idx_extra_user_win_time` (`user_id`, `is_win`, `create_time`) COMMENT '用户+盈利状态+创建时间索引（筛选）'
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='外快盈亏记录表';

-- ----------------------------
-- 17、外快盈亏与方案计划关系表（第 6 周）
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_extra_plan_rel` (
  `rel_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '关系唯一标识（主键）',
  `extra_id` bigint(20) NOT NULL COMMENT '外快盈亏ID（外键，关联fx67ll_dortmund_extra.extra_id）',
  `plan_id` bigint(20) NOT NULL COMMENT '方案计划ID（外键，关联fx67ll_dortmund_plan.plan_id）',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录最后更新者用户名',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  PRIMARY KEY (`rel_id`),
  UNIQUE KEY `uk_extra_plan` (`extra_id`, `plan_id`) COMMENT '同一外快盈亏与方案计划只保留一行',
  KEY `idx_plan_id` (`plan_id`) COMMENT '按方案计划反查外快盈亏（引用检查）',
  FOREIGN KEY (`extra_id`) REFERENCES `fx67ll_dortmund_extra`(`extra_id`) ON DELETE RESTRICT,
  FOREIGN KEY (`plan_id`) REFERENCES `fx67ll_dortmund_plan`(`plan_id`) ON DELETE RESTRICT
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='外快盈亏与方案计划关系表';

-- ----------------------------
-- 18、数值模拟版本表（第 8 周，保留历史文本数值语义并补齐唯一约束与索引）
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_extra_simulate_version` (
  `version_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '数值模拟版本记录主键',
  `version_no` int(11) NOT NULL DEFAULT 1 COMMENT '版本序号（同一用户内递增，数据库唯一约束兜底）',
  `version_name` varchar(64) DEFAULT '' COMMENT '版本名称',
  `sim_mode` varchar(8) DEFAULT 'full' COMMENT '模拟模式（full全量滚动 half半量滚动）',
  `initial_value` varchar(23) NOT NULL DEFAULT '0' COMMENT '初始数值（十进制文本，服务端按BigDecimal转换）',
  `coefficient` varchar(23) NOT NULL DEFAULT '0' COMMENT '每轮系数（十进制文本，服务端按BigDecimal转换）',
  `target_value` varchar(23) NOT NULL DEFAULT '0' COMMENT '目标数值（十进制文本，服务端按BigDecimal转换）',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 2代表删除）',
  `invalid_flag` char(1) DEFAULT '0' COMMENT '作废标志（0代表正常 1代表已作废，作废后不在列表中展示）',
  `user_id` bigint(20) NOT NULL COMMENT '归属用户ID（服务端写入）',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录更新时间',
  PRIMARY KEY (`version_id`),
  UNIQUE KEY `uk_sim_version_user_no` (`user_id`, `version_no`) COMMENT '同一用户的版本序号唯一',
  KEY `idx_sim_version_user_invalid_time` (`user_id`, `invalid_flag`, `create_time`) COMMENT '用户+作废状态+创建时间索引'
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='外快盈亏数值模拟版本记录表';

-- ----------------------------
-- 19、数值模拟轮次表（第 8 周，保留历史文本数值语义并补齐唯一约束与版本外键）
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_extra_simulate` (
  `sim_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '数值模拟轮次记录主键',
  `version_id` bigint(20) NOT NULL COMMENT '所属模拟版本主键',
  `sim_mode` varchar(8) DEFAULT 'full' COMMENT '模拟模式（full全量滚动 half半量滚动）',
  `round_no` int(11) NOT NULL DEFAULT 1 COMMENT '轮次序号（版本内序号，新版本从1开始；负值表示强制作废版本）',
  `start_value` varchar(23) NOT NULL DEFAULT '0' COMMENT '本轮开始数值（十进制文本，服务端按BigDecimal转换）',
  `join_value` varchar(23) NOT NULL DEFAULT '0' COMMENT '本轮参与滚动数值（十进制文本，服务端按BigDecimal转换）',
  `is_hit` char(1) DEFAULT 'N' COMMENT '本轮是否达成（Y是 N否）',
  `return_value` varchar(23) NOT NULL DEFAULT '0' COMMENT '本轮实际回收数值（十进制文本，允许部分回本）',
  `end_value` varchar(23) NOT NULL DEFAULT '0' COMMENT '本轮结束数值（十进制文本，服务端按BigDecimal转换）',
  `round_change` varchar(23) NOT NULL DEFAULT '0' COMMENT '本轮数值变动倍数（十进制文本，服务端按BigDecimal转换）',
  `coefficient` varchar(23) NOT NULL DEFAULT '0' COMMENT '本轮使用系数（十进制文本，服务端按BigDecimal转换）',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 2代表删除）',
  `user_id` bigint(20) NOT NULL COMMENT '归属用户ID（服务端写入）',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录更新时间',
  PRIMARY KEY (`sim_id`),
  UNIQUE KEY `uk_sim_round_version_no` (`version_id`, `round_no`) COMMENT '同一版本内轮次序号唯一',
  KEY `idx_simulate_user_version_time` (`user_id`, `version_id`, `create_time`) COMMENT '用户+版本+创建时间索引',
  FOREIGN KEY (`version_id`) REFERENCES `fx67ll_dortmund_extra_simulate_version`(`version_id`) ON DELETE RESTRICT
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='外快盈亏数值模拟轮次记录表';

-- ----------------------------
-- 20、数值轮次与方案计划关系表（第 8 周）
-- ----------------------------
CREATE TABLE `fx67ll_dortmund_round_plan_rel` (
  `rel_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '关系唯一标识（主键）',
  `round_id` bigint(20) NOT NULL COMMENT '数值模拟轮次ID（外键，关联fx67ll_dortmund_extra_simulate.sim_id）',
  `plan_id` bigint(20) NOT NULL COMMENT '方案计划ID（外键，关联fx67ll_dortmund_plan.plan_id）',
  `create_by` varchar(64) DEFAULT '' COMMENT '记录创建者用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '记录最后更新者用户名',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  PRIMARY KEY (`rel_id`),
  UNIQUE KEY `uk_round_plan` (`round_id`, `plan_id`) COMMENT '同一轮次与方案计划只保留一行',
  KEY `idx_plan_id` (`plan_id`) COMMENT '按方案计划反查轮次（引用检查）',
  FOREIGN KEY (`round_id`) REFERENCES `fx67ll_dortmund_extra_simulate`(`sim_id`) ON DELETE RESTRICT,
  FOREIGN KEY (`plan_id`) REFERENCES `fx67ll_dortmund_plan`(`plan_id`) ON DELETE RESTRICT
) ENGINE=innodb DEFAULT CHARSET=utf8mb4 COMMENT='数值轮次与方案计划关系表';

-- ----------------------------
-- 21、字典类型（复用字典自 fx67ll_ry_2023.sql 原样迁入，沿用原字典主键 18、19；本阶段新增字典从 20 起分配）
-- ----------------------------

-- 比赛标准化评分记录管理枚举项插入值
insert into sys_dict_type values(18, '比赛结果类型',  'fx67ll_match_result',    '0', 'admin', sysdate(), '', null, '比赛结果类型列表');

-- 比赛/赛季等通用管理枚举项插入值
insert into sys_dict_type values(19, '我横状态类型',  'fx67ll_dortmund_status',    '0', 'admin', sysdate(), '', null, '我横状态类型');

-- 统一信息点管理枚举项插入值（第 4 周）
insert into sys_dict_type values(20, '信息点类型',          'fx67ll_dortmund_info_point_type',    '0', 'admin', sysdate(), '', null, '信息点类型列表');
insert into sys_dict_type values(21, '是否可公开',          'fx67ll_dortmund_allow_public',       '0', 'admin', sysdate(), '', null, '是否可公开列表');

-- 1.5阶段相关枚举项插入值
insert into sys_dict_type values(22, '倍率类型',             'fx67ll_dortmund_odds_type',           '0', 'admin', sysdate(), '', null, '倍率类型列表');
insert into sys_dict_type values(23, '回报生成模式',         'fx67ll_dortmund_generation_mode',     '0', 'admin', sysdate(), '', null, '回报生成模式列表');
insert into sys_dict_type values(24, 'AI分析统一状态',       'fx67ll_ai_analysis_status',             '0', 'admin', sysdate(), '', null, 'AI统一状态列表：0处理中、1成功、2失败、3待人工导入；生成、分析、评分及公开文本检测、审核、发布复用，页面按业务语境映射文案');

-- ----------------------------
-- 21、字典数据（复用字典自 fx67ll_ry_2023.sql 原样迁入，沿用原字典编码 56 到 61；本阶段新增字典数据从 62 起分配）
-- ----------------------------

-- 比赛结果枚举项插入值
insert into sys_dict_data values(56, 1,  '胜',       '0',       'fx67ll_match_result',         '',   '',     'N', '0', 'admin', sysdate(), '', null, '胜');
insert into sys_dict_data values(57, 2,  '平',       '1',       'fx67ll_match_result',         '',   '',     'N', '0', 'admin', sysdate(), '', null, '平');
insert into sys_dict_data values(58, 3,  '负',       '2',       'fx67ll_match_result',         '',   '',     'N', '0', 'admin', sysdate(), '', null, '负');

-- 比赛/赛季等通用管理枚举项插入值
insert into sys_dict_data values(59, 1,  '进行中',   '0',       'fx67ll_dortmund_status',         '',   '',     'N', '0', 'admin', sysdate(), '', null, '进行中');
insert into sys_dict_data values(60, 2,  '已结束',   '1',       'fx67ll_dortmund_status',         '',   '',     'N', '0', 'admin', sysdate(), '', null, '已结束');
insert into sys_dict_data values(61, 3,  '未开始',   '2',       'fx67ll_dortmund_status',         '',   '',     'N', '0', 'admin', sysdate(), '', null, '未开始');

-- 统一信息点类型枚举项插入值（第 4 周）
insert into sys_dict_data values(62, 1,  '赛季球队信息点',  'T',  'fx67ll_dortmund_info_point_type',    '',   '',     'N', '0', 'admin', sysdate(), '', null, '赛季球队信息点');
insert into sys_dict_data values(63, 2,  '比赛临时信息点',  'M',  'fx67ll_dortmund_info_point_type',    '',   '',     'N', '0', 'admin', sysdate(), '', null, '比赛临时信息点');

-- 统一信息点是否可公开枚举项插入值（第 4 周）
insert into sys_dict_data values(64, 1,  '不可公开',        '0',  'fx67ll_dortmund_allow_public',       '',   '',     'N', '0', 'admin', sysdate(), '', null, '不可公开');
insert into sys_dict_data values(65, 2,  '可公开',          '1',  'fx67ll_dortmund_allow_public',       '',   '',     'N', '0', 'admin', sysdate(), '', null, '可公开');

-- 倍率类型枚举项
insert into sys_dict_data values(66, 1,  '主胜',            'HW', 'fx67ll_dortmund_odds_type',          '',   '',     'N', '0', 'admin', sysdate(), '', null, '主胜');
insert into sys_dict_data values(67, 2,  '平',              'DR', 'fx67ll_dortmund_odds_type',          '',   '',     'N', '0', 'admin', sysdate(), '', null, '平');
insert into sys_dict_data values(68, 3,  '客胜',            'AW', 'fx67ll_dortmund_odds_type',          '',   '',     'N', '0', 'admin', sysdate(), '', null, '客胜');
insert into sys_dict_data values(69, 4,  '让分主胜',        'HH', 'fx67ll_dortmund_odds_type',          '',   '',     'N', '0', 'admin', sysdate(), '', null, '让分主胜');
insert into sys_dict_data values(70, 5,  '让分平',          'HD', 'fx67ll_dortmund_odds_type',          '',   '',     'N', '0', 'admin', sysdate(), '', null, '让分平');
insert into sys_dict_data values(71, 6,  '让分客胜',        'HA', 'fx67ll_dortmund_odds_type',          '',   '',     'N', '0', 'admin', sysdate(), '', null, '让分客胜');

-- 回报生成模式枚举项
insert into sys_dict_data values(72, 1,  '主观模式',        'S',  'fx67ll_dortmund_generation_mode',    '',   '',     'N', '0', 'admin', sysdate(), '', null, '主观模式');
insert into sys_dict_data values(73, 2,  'AI辅助模式',      'A',  'fx67ll_dortmund_generation_mode',    '',   '',     'N', '0', 'admin', sysdate(), '', null, 'AI辅助模式');
insert into sys_dict_data values(74, 3,  '手动补充模式',    'M',  'fx67ll_dortmund_generation_mode',    '',   '',     'N', '0', 'admin', sysdate(), '', null, '手动补充模式');

-- AI统一状态枚举项（0/1/2 保持历史编码；生成、分析、评分及公开文本检测、审核、发布的 0/1/2 共用）
insert into sys_dict_data values(75, 1,  '处理中',          '0',  'fx67ll_ai_analysis_status',            '',   '',     'N', '0', 'admin', sysdate(), '', null, '处理中');
insert into sys_dict_data values(76, 2,  '成功',            '1',  'fx67ll_ai_analysis_status',            '',   '',     'N', '0', 'admin', sysdate(), '', null, '成功');
insert into sys_dict_data values(77, 3,  '失败',            '2',  'fx67ll_ai_analysis_status',            '',   '',     'N', '0', 'admin', sysdate(), '', null, '失败');
insert into sys_dict_data values(78, 4,  '待人工导入',      '3',  'fx67ll_ai_analysis_status',            '',   '',     'N', '0', 'admin', sysdate(), '', null, '待人工导入');


-- ----------------------------
-- 22、历史外快数据重新插入
-- ----------------------------
INSERT INTO `fx67ll_dortmund_extra` (`extra_id`,`extra_money`,`is_win`,`win_money`,`seed_money`,`target_money`,`extra_remark`,`del_flag`,`user_id`,`create_by`,`create_time`,`update_by`,`update_time`,`save_money`) VALUES
(1,'-135','N','-135.00','0','500000','2026年Q1投资失败记录','0',1,'fx67ll','2026-03-18 09:46:49','fx67ll','2026-10-20 16:26:47','0'),
(2,'-1053','N','-918.00','0','500000','2026年Q2投资失败记录','0',1,'fx67ll','2026-06-08 15:25:51','fx67ll','2026-10-20 16:26:19','0'),
(3,'-3315','N','-2262.00','0','500000','2026年世界杯投资失败记录','0',1,'fx67ll','2026-07-18 15:16:08','fx67ll','2026-10-20 16:26:28','0'),
(4,'-4285','N','-970.00','0','500000','2026年Q3投资失败记录','0',1,'fx67ll','2026-10-19 14:37:49','fx67ll','2026-10-20 16:26:31','0'),
(5,'-4515','N','-230.00','0','500000','不做好记录就永远都是凭感觉┐(´-｀)┌','0',1,'fx67ll','2026-10-25 01:47:44','fx67ll','2026-10-27 10:50:17','0'),
(6,'-4741','N','-226.00','0','500000','后续不再主观判断，全部改为AI理性分析方式_(:ι」∠)_','0',1,'fx67ll','2026-11-20 00:00:00','fx67ll','2026-11-20 00:00:00','0');

