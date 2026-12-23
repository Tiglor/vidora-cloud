package org.tiglor.search.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.tiglor.search.entity.SearchKeywordStat;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface SearchKeywordStatMapper extends BaseMapper<SearchKeywordStat> {

    /**
     * 记一次搜索并维护当天的平均结果数，命中 {@code uk_keyword_date}。
     * <p>
     * {@code ON CONFLICT DO UPDATE} 中右侧表达式看到的都是更新前的旧行值，
     * 所以 {@code result_count} 用旧 {@code search_count} 计算增量平均，
     * 不受 {@code search_count = search_count + 1} 的赋值顺序影响。
     * </p>
     * <p>
     * 增量平均 {@code (旧均值 × 旧次数 + 本次结果数) / (旧次数 + 1)}，
     * 这样不必把当天所有单次结果数都存下来。操作数都是 BIGINT，PostgreSQL 的 {@code /}
     * 即整数除法，直接截断小数。
     * </p>
     */
    @Update("""
            <script>
            <choose>
            <when test="_databaseId == 'mysql'">
            INSERT INTO search_keyword_stat (keyword, stat_date, search_count, result_count)
            VALUES (#{keyword}, #{statDate}, 1, #{resultCount})
            ON DUPLICATE KEY UPDATE
                result_count = (result_count * search_count + #{resultCount}) DIV (search_count + 1),
                search_count = search_count + 1
            </when>
            <otherwise>
            INSERT INTO search_keyword_stat (keyword, stat_date, search_count, result_count)
            VALUES (#{keyword}, #{statDate}, 1, #{resultCount})
            ON CONFLICT (keyword, stat_date) DO UPDATE SET
                result_count = (search_keyword_stat.result_count * search_keyword_stat.search_count + #{resultCount})
                               / (search_keyword_stat.search_count + 1),
                search_count = search_keyword_stat.search_count + 1
            </otherwise>
            </choose>
            </script>
            """)
    int upsertStat(@Param("keyword") String keyword,
                   @Param("statDate") LocalDate statDate,
                   @Param("resultCount") long resultCount);

    /**
     * 某天里「搜得够多、但还没被收录成建议词」的关键词，按热度倒序。
     * <p>
     * 用 {@code LEFT JOIN ... IS NULL} 而不是先查两张表再在 Java 里做差集：
     * 差集要在应用侧 holding 住一整天的统计行，而这里是纯 SQL 一步到位。
     * 两张表都在单库 {@code vidora_cloud} 里，连接比较和 {@code uk_keyword} 的唯一性判定
     * 都按 PostgreSQL 默认的精确大小写规则。
     * </p>
     */
    @Select("""
            SELECT s.*
            FROM search_keyword_stat s
            LEFT JOIN search_suggest g ON g.keyword = s.keyword
            WHERE s.stat_date = #{statDate}
              AND s.search_count >= #{minCount}
              AND g.id IS NULL
            ORDER BY s.search_count DESC, s.id ASC
            LIMIT #{limit}
            """)
    List<SearchKeywordStat> mineCandidates(@Param("statDate") LocalDate statDate,
                                           @Param("minCount") long minCount,
                                           @Param("limit") int limit);
}
