package com.llqa.config;

import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import javax.sql.DataSource;

@Configuration
@MapperScan(basePackages = "com.llqa.mapper.excel", sqlSessionFactoryRef = "excelSqlSessionFactory")
public class ExcelDataSourceConfig {

    @Bean("excelDataSource")
    @ConfigurationProperties(prefix = "excel.datasource")
    public DataSource excelDataSource() {
        return DataSourceBuilder.create().build();
    }

    @Bean("excelSchemaInitializer")
    @DependsOn("excelDataSource")
    public Object excelSchemaInitializer(@Qualifier("excelDataSource") DataSource excelDataSource) {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.addScript(new ClassPathResource("schema-excel.sql"));
        populator.setContinueOnError(true);
        populator.execute(excelDataSource);
        return new Object();
    }

    @Bean("excelSqlSessionFactory")
    @DependsOn("excelSchemaInitializer")
    public SqlSessionFactory excelSqlSessionFactory(@Qualifier("excelDataSource") DataSource excelDataSource) throws Exception {
        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(excelDataSource);
        factory.setMapperLocations(new PathMatchingResourcePatternResolver()
                .getResources("classpath:mapper/excel/*.xml"));
        factory.getObject().getConfiguration().setMapUnderscoreToCamelCase(true);
        return factory.getObject();
    }
}
