package org.tiglor.content.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.tiglor.content.entity.HotSearch;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.time.LocalDate;

@Mapper
public interface HotSearchMapper extends BaseMapper<HotSearch> {

    /**
     * 按 {@code uk_keyword_date(keyword, rank_date)} 建或改一个上榜词。
     * <p>
     * 命中已有行时「不更新 {@code rank}」：排名是 {@code HotSearchService#rebuild} 按整榜热度
     * 算出来的相对位置，让单个词的写入去改它，会把别的词挤到重复的排名上。
     * 新行的 rank 先给 0，等重算时统一分配。
     * </p>
     * <p>
     * 方言按当前 JDBC 连接的 {@code _databaseId} 自动选择。
     * </p>
     */
    @Insert("""
            <script>
            <choose>
            <when test="_databaseId == 'mysql'">
            INSERT INTO content_hot_search (keyword, heat_score, hot_rank, search_count, status, rank_date)
            VALUES (#{keyword}, #{heatScore}, 0, #{searchCount}, #{status}, #{rankDate})
            ON DUPLICATE KEY UPDATE
                heat_score   = VALUES(heat_score),
                search_count = VALUES(search_count),
                status       = VALUES(status)
            </when>
            <otherwise>
            INSERT INTO content_hot_search (keyword, heat_score, hot_rank, search_count, status, rank_date)
            VALUES (#{keyword}, #{heatScore}, 0, #{searchCount}, #{status}, #{rankDate})
            ON CONFLICT (keyword, rank_date) DO UPDATE SET
                heat_score   = EXCLUDED.heat_score,
                search_count = EXCLUDED.search_count,
                status       = EXCLUDED.status
            </otherwise>
            </choose>
            </script>
            """)
    int upsert(@Param("keyword") String keyword,
               @Param("heatScore") int heatScore,
               @Param("searchCount") long searchCount,
               @Param("status") int status,
               @Param("rankDate") LocalDate rankDate);
}
