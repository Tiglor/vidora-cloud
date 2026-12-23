package org.tiglor.content.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.tiglor.content.entity.FeedConfig;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

@Mapper
public interface FeedConfigMapper extends BaseMapper<FeedConfig> {

    /**
     * 按 {@code uk_feed_key(feed_type, config_key)} 建或改一条配置。
     * <p>
     * 一条语句完成，不先查再决定：两个运营同时改同一个 key 时，先查后插的两条请求
     * 会双双撞到唯一键上，其中一条以 500 收场。
     * </p>
     * <p>
     * <b>返回值不是行数</b>：MySQL 与 PostgreSQL 的返回值语义不同，调用方不要拿它当行数。
     * 方言按当前 JDBC 连接的 {@code _databaseId} 自动选择。
     * </p>
     */
    @Insert("""
            <script>
            <choose>
            <when test="_databaseId == 'mysql'">
            INSERT INTO content_feed_config (feed_type, config_key, config_value, description)
            VALUES (#{feedType}, #{configKey}, #{configValue}, #{description})
            ON DUPLICATE KEY UPDATE
                config_value = VALUES(config_value),
                description  = VALUES(description)
            </when>
            <otherwise>
            INSERT INTO content_feed_config (feed_type, config_key, config_value, description)
            VALUES (#{feedType}, #{configKey}, #{configValue}, #{description})
            ON CONFLICT (feed_type, config_key) DO UPDATE SET
                config_value = EXCLUDED.config_value,
                description  = EXCLUDED.description
            </otherwise>
            </choose>
            </script>
            """)
    int upsert(@Param("feedType") String feedType,
               @Param("configKey") String configKey,
               @Param("configValue") String configValue,
               @Param("description") String description);
}
