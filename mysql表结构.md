CREATE TABLE `t_admin` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `username` varchar(32) NOT NULL COMMENT '登录账号',
  `password` varchar(255) NOT NULL COMMENT '加密密码',
  `nickname` varchar(64) DEFAULT NULL,
  `status` tinyint unsigned NOT NULL DEFAULT '1' COMMENT '0禁用 1启用',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_admin_username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci

CREATE TABLE `t_ai_recipe_generation` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '生成记录ID(genId)',
  `user_id` bigint unsigned NOT NULL COMMENT '用户ID',
  `model` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'deepseek-v3' COMMENT 'AI模型',
  `request_json` text COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '原始请求参数(ingredients/preferences/method/constraints/servings)',
  `prompt` text COLLATE utf8mb4_unicode_ci COMMENT '最终发送给模型的Prompt(可选，用于审计与复现)',
  `draft_json` text COLLATE utf8mb4_unicode_ci COMMENT 'AI生成的食谱草稿JSON(RecipeDraft对象序列化)',
  `status` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '状态:0=生成中,1=成功,2=失败',
  `error_message` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '生成失败时的错误信息',
  `version` int unsigned NOT NULL DEFAULT '1' COMMENT '版本号(用于regenerate审计，每次再生成+1)',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `suggestion` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用户重新生成时的修改建议',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`),
  KEY `idx_user_status` (`user_id`,`status`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=50 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI食谱生成记录表'

CREATE TABLE `t_audit_log` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `target_type` varchar(16) NOT NULL,
  `target_id` bigint unsigned NOT NULL,
  `action` varchar(16) NOT NULL,
  `operator_id` bigint unsigned NOT NULL,
  `note` varchar(255) DEFAULT NULL,
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_audit_target` (`target_type`,`target_id`,`created_at`),
  KEY `idx_audit_operator_time` (`operator_id`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=639 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci

CREATE TABLE `t_blog` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `author_id` bigint unsigned NOT NULL,
  `title` varchar(128) NOT NULL,
  `content` text NOT NULL,
  `media_json` json DEFAULT NULL,
  `recipe_id` bigint unsigned NOT NULL COMMENT '关联的食谱ID，必须关联用户自己的食谱',
  `category_id` tinyint unsigned NOT NULL DEFAULT '1' COMMENT 'Vlog分类ID',
  `status` tinyint unsigned NOT NULL DEFAULT '0',
  `status_reason` varchar(255) DEFAULT NULL,
  `like_count` int unsigned NOT NULL DEFAULT '0',
  `comment_count` int unsigned NOT NULL DEFAULT '0',
  `favorite_count` int unsigned NOT NULL DEFAULT '0',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_blog_recipe` (`recipe_id`),
  KEY `idx_blog_category` (`category_id`),
  KEY `idx_blog_author_status_time` (`author_id`,`status`,`created_at`),
  KEY `idx_blog_status_time` (`status`,`created_at`),
  KEY `idx_blog_status_created` (`status`,`created_at`),
  CONSTRAINT `fk_blog_category` FOREIGN KEY (`category_id`) REFERENCES `t_blog_category` (`id`),
  CONSTRAINT `fk_blog_recipe` FOREIGN KEY (`recipe_id`) REFERENCES `t_recipe` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=248 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci

CREATE TABLE `t_blog_category` (
  `id` tinyint unsigned NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  `name` varchar(16) NOT NULL COMMENT '分类名称（如：减脂餐、家常菜）',
  `icon` varchar(64) DEFAULT NULL COMMENT '分类图标URL',
  `sort_order` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '排序权重，越小越靠前',
  `is_default` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '是否默认选中：0否 1是',
  `is_show` tinyint unsigned NOT NULL DEFAULT '1' COMMENT '是否显示：0隐藏 1显示',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_name` (`name`),
  KEY `idx_sort_show` (`sort_order`,`is_show`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Vlog分类表'

CREATE TABLE `t_blog_favorite` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `blog_id` bigint unsigned NOT NULL,
  `user_id` bigint unsigned NOT NULL,
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_blog_fav` (`blog_id`,`user_id`),
  KEY `idx_user_created_at` (`user_id`,`created_at`),
  KEY `idx_blog_created_at` (`blog_id`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=19 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci

CREATE TABLE `t_blog_like` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `blog_id` bigint unsigned NOT NULL,
  `user_id` bigint unsigned NOT NULL,
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_blog_like` (`blog_id`,`user_id`),
  KEY `idx_vlog_like_user` (`user_id`,`created_at`),
  KEY `idx_blog_like_blog` (`blog_id`,`created_at`),
  CONSTRAINT `fk_blog_like_blog` FOREIGN KEY (`blog_id`) REFERENCES `t_blog` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=155 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci

CREATE TABLE `t_comment` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `blog_id` bigint unsigned NOT NULL,
  `author_id` bigint unsigned NOT NULL,
  `root_comment_id` bigint unsigned DEFAULT NULL,
  `parent_comment_id` bigint unsigned DEFAULT NULL,
  `content` text NOT NULL,
  `mention_user_ids_json` json DEFAULT NULL,
  `like_count` int unsigned NOT NULL DEFAULT '0',
  `status` tinyint unsigned NOT NULL DEFAULT '1',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_comment_thread` (`blog_id`,`root_comment_id`,`created_at`),
  KEY `idx_comment_author_time` (`author_id`,`created_at`),
  KEY `idx_comment_parent` (`parent_comment_id`),
  KEY `idx_comment_blog_time` (`blog_id`,`created_at`),
  CONSTRAINT `fk_comment_blog` FOREIGN KEY (`blog_id`) REFERENCES `t_blog` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=389 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci

CREATE TABLE `t_comment_like` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `comment_id` bigint unsigned NOT NULL,
  `user_id` bigint unsigned NOT NULL,
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_comment_like` (`comment_id`,`user_id`),
  KEY `idx_comment_like_user` (`user_id`,`created_at`),
  KEY `idx_comment_like_comment` (`comment_id`,`created_at`),
  CONSTRAINT `fk_comment_like_comment` FOREIGN KEY (`comment_id`) REFERENCES `t_comment` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=63 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci

CREATE TABLE `t_conversation` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user1_id` bigint unsigned NOT NULL,
  `user2_id` bigint unsigned NOT NULL,
  `last_message_id` bigint unsigned DEFAULT NULL,
  `last_message_content` varchar(255) DEFAULT NULL,
  `user1_unread` int unsigned NOT NULL DEFAULT '0',
  `user2_unread` int unsigned NOT NULL DEFAULT '0',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_conversation_users` (`user1_id`,`user2_id`),
  KEY `idx_conv_user1_time` (`user1_id`,`updated_at`),
  KEY `idx_conv_user2_time` (`user2_id`,`updated_at`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb3

CREATE TABLE `t_follow` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `follower_id` bigint unsigned NOT NULL,
  `followee_id` bigint unsigned NOT NULL,
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_follow_pair` (`follower_id`,`followee_id`),
  KEY `idx_follow_follower` (`follower_id`,`created_at`),
  KEY `idx_follow_followee` (`followee_id`,`created_at`),
  CONSTRAINT `fk_follow_followee` FOREIGN KEY (`followee_id`) REFERENCES `t_user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_follow_follower` FOREIGN KEY (`follower_id`) REFERENCES `t_user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=77 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci

CREATE TABLE `t_hot_search` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `keyword` varchar(64) NOT NULL COMMENT '热搜词',
  `sort_order` int unsigned NOT NULL DEFAULT '0' COMMENT '排序权重，越小越靠前',
  `status` tinyint unsigned NOT NULL DEFAULT '1' COMMENT '0禁用 1启用',
  `hit_count` int unsigned NOT NULL DEFAULT '0' COMMENT '搜索次数（从日志同步）',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_keyword` (`keyword`),
  KEY `idx_sort_status` (`sort_order`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=19 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='运营热搜榜配置表'

CREATE TABLE `t_hot_search_candidate` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `keyword` varchar(64) NOT NULL COMMENT '候选词（如：鸡胸肉）',
  `hit_count` int unsigned NOT NULL DEFAULT '0' COMMENT '从Redis同步的搜索次数',
  `suggested_target` varchar(64) DEFAULT NULL COMMENT '系统建议合并到的已有词（如：鸡肉）',
  `similarity` tinyint unsigned DEFAULT NULL COMMENT '相似度 0-100',
  `status` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '0待处理 1已采纳为新词 2已合并 3已忽略',
  `merged_to` varchar(64) DEFAULT NULL COMMENT '实际合并到的目标词',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_candidate_keyword` (`keyword`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='热搜候选池'

CREATE TABLE `t_ingredient` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `code` varchar(16) NOT NULL COMMENT '业务编码，如 ING10000',
  `name` varchar(32) NOT NULL COMMENT '食材名称',
  `category_id` tinyint unsigned NOT NULL COMMENT '所属分类ID',
  `status` tinyint unsigned NOT NULL DEFAULT '1' COMMENT '0禁用 1启用',
  `source` tinyint unsigned NOT NULL DEFAULT '1' COMMENT '来源：1官方手动创建 2从用户输入采纳',
  `hit_count` int unsigned NOT NULL DEFAULT '0' COMMENT '被用户选择/调用的总次数',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  UNIQUE KEY `uk_name` (`name`),
  KEY `idx_category_status` (`category_id`,`status`),
  KEY `idx_hit_count` (`hit_count` DESC)
) ENGINE=InnoDB AUTO_INCREMENT=10091 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='官方食材库'

CREATE TABLE `t_ingredient_category` (
  `id` tinyint unsigned NOT NULL AUTO_INCREMENT,
  `name` varchar(16) NOT NULL COMMENT '分类名称：谷物、豆类、蔬菜、肉类、海鲜、蛋奶、水果、调料干货、其他',
  `sort_order` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '排序权重，越小越靠前',
  `is_show` tinyint unsigned NOT NULL DEFAULT '1' COMMENT '0隐藏 1显示',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`),
  KEY `idx_sort_show` (`sort_order`,`is_show`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='食材分类表'

CREATE TABLE `t_message` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `conversation_id` bigint unsigned NOT NULL,
  `client_msg_id` varchar(64) NOT NULL DEFAULT '',
  `sender_id` bigint unsigned NOT NULL,
  `receiver_id` bigint unsigned NOT NULL,
  `content` text NOT NULL,
  `type` tinyint unsigned NOT NULL DEFAULT '1',
  `status` tinyint unsigned NOT NULL DEFAULT '1',
  `read_status` tinyint unsigned NOT NULL DEFAULT '0',
  `deleted_by_sender` tinyint(1) NOT NULL DEFAULT '0',
  `deleted_by_receiver` tinyint(1) NOT NULL DEFAULT '0',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sender_client_msg` (`sender_id`,`client_msg_id`),
  KEY `idx_msg_conv_id` (`conversation_id`,`id`),
  KEY `idx_msg_receiver_read` (`receiver_id`,`read_status`,`id`),
  CONSTRAINT `fk_msg_conv` FOREIGN KEY (`conversation_id`) REFERENCES `t_conversation` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb3

CREATE TABLE `t_notification` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `receiver_id` bigint unsigned NOT NULL COMMENT '接收者用户ID（即当前登录用户）',
  `sender_id` bigint unsigned NOT NULL COMMENT '触发者用户ID（谁点的赞/评的论/关注的我）',
  `type` enum('LIKE_BLOG','LIKE_COMMENT','COMMENT_BLOG','REPLY_COMMENT','MENTION','FOLLOW','SYSTEM') NOT NULL,
  `target_type` enum('BLOG','COMMENT','USER','SYSTEM') NOT NULL,
  `target_id` bigint unsigned NOT NULL COMMENT '目标ID（博客ID/评论ID/用户ID/系统通知填0）',
  `sub_target_id` bigint unsigned DEFAULT NULL COMMENT '二级目标ID。如评论所在博客ID，用于跳转',
  `biz_key` varchar(128) NOT NULL COMMENT '业务幂等键（例：LIKE_BLOG:blogId:senderId:likeId）',
  `content` varchar(255) DEFAULT NULL COMMENT '内容摘要，前端列表直接展示',
  `is_read` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '0未读 1已读',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `read_at` datetime(3) DEFAULT NULL COMMENT '首次阅读时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notif_biz_key` (`biz_key`),
  KEY `idx_notif_receiver_time_id` (`receiver_id`,`created_at` DESC,`id` DESC),
  KEY `idx_notif_receiver_read_time_id` (`receiver_id`,`is_read`,`created_at` DESC,`id` DESC)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户消息通知表'

CREATE TABLE `t_recipe` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `author_id` bigint unsigned NOT NULL,
  `name` varchar(128) NOT NULL,
  `summary` varchar(255) DEFAULT NULL,
  `cover_url` varchar(255) DEFAULT NULL,
  `cook_time` int unsigned DEFAULT NULL COMMENT '烹饪时间（分钟）',
  `category_id` tinyint unsigned NOT NULL DEFAULT '1' COMMENT '食谱分类ID',
  `calories` int unsigned DEFAULT NULL COMMENT '热量（千卡）',
  `nutrition_json` json DEFAULT NULL COMMENT '营养成分详情JSON',
  `ingredients_json` json NOT NULL,
  `steps_json` json NOT NULL,
  `tags_json` json DEFAULT NULL,
  `status` tinyint unsigned NOT NULL DEFAULT '0',
  `status_reason` varchar(255) DEFAULT NULL,
  `favorite_count` int unsigned NOT NULL DEFAULT '0',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_recipe_author_status_time` (`author_id`,`status`,`created_at`),
  KEY `idx_recipe_status_time` (`status`,`created_at`),
  KEY `idx_recipe_category` (`category_id`),
  KEY `idx_recipe_status_created` (`status`,`created_at`),
  CONSTRAINT `fk_recipe_category` FOREIGN KEY (`category_id`) REFERENCES `t_recipe_category` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=141 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci

CREATE TABLE `t_recipe_category` (
  `id` tinyint unsigned NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  `name` varchar(16) NOT NULL COMMENT '分类名称（早餐、午餐、晚餐等）',
  `icon` varchar(64) DEFAULT NULL COMMENT '图标URL',
  `sort_order` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '排序权重',
  `is_show` tinyint unsigned NOT NULL DEFAULT '1' COMMENT '是否显示：0隐藏 1显示',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_name` (`name`),
  KEY `idx_sort_show` (`sort_order`,`is_show`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='食谱分类表'

CREATE TABLE `t_recipe_favorite` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `recipe_id` bigint unsigned NOT NULL,
  `user_id` bigint unsigned NOT NULL,
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_recipe_fav` (`recipe_id`,`user_id`),
  KEY `idx_recipe_fav_user` (`user_id`,`created_at`),
  KEY `idx_recipe_fav_recipe` (`recipe_id`,`created_at`),
  CONSTRAINT `fk_favorite_recipe` FOREIGN KEY (`recipe_id`) REFERENCES `t_recipe` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=99 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci

CREATE TABLE `t_report` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `reporter_id` bigint unsigned NOT NULL,
  `target_type` varchar(16) NOT NULL,
  `target_id` bigint unsigned NOT NULL,
  `reason_type` varchar(32) NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  `evidence_json` json DEFAULT NULL,
  `status` tinyint unsigned NOT NULL DEFAULT '0',
  `handled_by` bigint unsigned DEFAULT NULL,
  `handle_note` varchar(255) DEFAULT NULL,
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `handled_at` datetime(3) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_report_status_time` (`status`,`created_at`),
  KEY `idx_report_target` (`target_type`,`target_id`),
  KEY `idx_report_reporter_time` (`reporter_id`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=516 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci

CREATE TABLE `t_search_log` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned DEFAULT NULL COMMENT '用户ID，未登录可为空',
  `keyword` varchar(64) NOT NULL COMMENT '搜索关键词',
  `source` tinyint unsigned NOT NULL DEFAULT '1' COMMENT '来源：1小程序 2后台',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_keyword_time` (`keyword`,`created_at`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=30 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='搜索日志表'

CREATE TABLE `t_user` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `openid` varchar(64) NOT NULL,
  `nickname` varchar(64) DEFAULT NULL,
  `avatar_url` varchar(255) DEFAULT NULL,
  `bio` varchar(255) DEFAULT NULL,
  `role` tinyint unsigned NOT NULL DEFAULT '0',
  `follower_count` int unsigned NOT NULL DEFAULT '0',
  `following_count` int unsigned NOT NULL DEFAULT '0',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `status` tinyint unsigned NOT NULL DEFAULT '1' COMMENT '账号状态：0=封禁 1=正常',
  `ban_reason` varchar(255) DEFAULT NULL COMMENT '封禁原因（解禁时清空）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_openid` (`openid`),
  KEY `idx_user_role` (`role`),
  KEY `idx_user_created_at` (`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci

CREATE TABLE `t_user_ingredient_input` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned NOT NULL COMMENT '输入者用户ID',
  `input_text` varchar(32) NOT NULL COMMENT '用户输入的原始文本（如"西红杮"）',
  `normalized_text` varchar(32) NOT NULL COMMENT '归一化文本（去空格、去重、如"西红柿"）',
  `frequency` int unsigned NOT NULL DEFAULT '1' COMMENT '该词被不同用户输入的累计次数',
  `status` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '0待审核 1已采纳 2已忽略',
  `adopted_ingredient_id` bigint unsigned DEFAULT NULL COMMENT '采纳后关联的食材库ID',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_normalized` (`normalized_text`),
  KEY `idx_status_freq` (`status`,`frequency` DESC),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户自发输入食材收集表'

