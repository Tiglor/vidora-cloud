package org.tiglor.system.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.tiglor.common.core.AutoFillHandler;
import org.apache.ibatis.mapping.DatabaseIdProvider;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Locale;

@Configuration
// common-log 的 OperLogMapper / LoginLogMapper 刻意不自我装配（不加 @MapperScan），
// 由唯一读写审计表的进程——本服务——在这里认领；其它服务引入 common-log 只用来上报。
@MapperScan({"org.tiglor.system.mapper", "org.tiglor.common.log.mapper"})
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 不指定 DbType：由 JdbcUtils 按当前 JDBC URL 在运行期自动识别方言（MySQL/PostgreSQL 等）
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return interceptor;
    }

    /** 按 JDBC 连接元数据自动识别数据库 ID（postgresql / mysql / ...），供 @Insert/@Update 的 <script> 按方言分支 */
    @Bean
    public DatabaseIdProvider databaseIdProvider() {
        return dataSource -> {
            try (Connection conn = dataSource.getConnection()) {
                return conn.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT);
            } catch (SQLException e) {
                throw new IllegalStateException("无法识别数据库类型", e);
            }
        };
    }

    @Bean
    public AutoFillHandler autoFillHandler() {
        return new AutoFillHandler();
    }
}
