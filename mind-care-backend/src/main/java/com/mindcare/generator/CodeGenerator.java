package com.mindcare.generator;

import com.baomidou.mybatisplus.generator.AutoGenerator;
import com.baomidou.mybatisplus.generator.config.DataSourceConfig;
import com.baomidou.mybatisplus.generator.config.GlobalConfig;
import com.baomidou.mybatisplus.generator.config.PackageConfig;
import com.baomidou.mybatisplus.generator.config.StrategyConfig;
import com.baomidou.mybatisplus.generator.config.rules.NamingStrategy;
import com.baomidou.mybatisplus.generator.engine.VelocityTemplateEngine;

/**
 * MyBatis-Plus 代码生成器（3.5.5 Builder API）。
 * 用法：先导入 sql/init.sql，再执行 main；生成的 Entity/Mapper/Service/Controller
 * 位于 src/main/java/com/mindcare 下。已手工定制的业务代码建议设置 fileOverride=false。
 */
public class CodeGenerator {

    private static final String DB_URL = "jdbc:mysql://localhost:3306/mind_care?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "root";
    private static final String[] TABLES = {
            "sys_user", "sys_role", "sys_permission", "sys_user_role", "sys_role_permission",
            "counselor_profile", "counselor_schedule", "appointment",
            "assessment_scale", "scale_question", "assessment_record", "assessment_answer", "assessment_report",
            "article_category", "article", "confession", "confession_reply", "sys_file"
    };

    public static void main(String[] args) {
        AutoGenerator generator = new AutoGenerator(
                new DataSourceConfig.Builder(DB_URL, DB_USER, DB_PASSWORD).build());

        String outputDir = System.getProperty("user.dir") + "/src/main/java";
        GlobalConfig global = new GlobalConfig.Builder()
                .outputDir(outputDir)
                .author("mindcare")
                .disableOpenDir()
                .enableSpringdoc()
                .build();
        generator.global(global);

        PackageConfig packages = new PackageConfig.Builder()
                .parent("com.mindcare")
                .entity("entity").mapper("mapper").service("service")
                .serviceImpl("service.impl").controller("controller")
                .build();
        generator.packageInfo(packages);

        StrategyConfig strategy = new StrategyConfig.Builder()
                .addInclude(TABLES)
                .entityBuilder()
                    .naming(NamingStrategy.underline_to_camel)
                    .columnNaming(NamingStrategy.underline_to_camel)
                    .enableLombok()
                    .logicDeleteColumnName("deleted")
                .controllerBuilder().enableRestStyle()
                .build();
        generator.strategy(strategy);

        generator.execute(new VelocityTemplateEngine());
        System.out.println("代码生成完成 -> " + outputDir + "/com/mindcare");
    }
}
