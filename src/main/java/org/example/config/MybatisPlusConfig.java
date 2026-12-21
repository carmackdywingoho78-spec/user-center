package org.example.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 分页插件。
 * 坑：不注册它，selectPage 不会报错，但会把符合条件的行【全部】查出来，total 也是 0。
 * 注册后，它会拦截 SQL：先自动发一条 count(*)，再在原 SQL 末尾拼 LIMIT offset, size。
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 填空 ①：往 interceptor 里加一个"分页内部拦截器"，数据库类型是 MySQL
        //   提示：interceptor.addInnerInterceptor(new ???(DbType.???));
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));

        return interceptor;
    }
}
