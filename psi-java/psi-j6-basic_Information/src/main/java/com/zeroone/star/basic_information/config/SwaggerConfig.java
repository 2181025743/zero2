package com.zeroone.star.basic_information.config;

import com.zeroone.star.project.config.swagger.SwaggerCore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import springfox.documentation.spring.web.plugins.Docket;
import springfox.documentation.swagger2.annotations.EnableSwagger2WebMvc;

/**
 * <p>
 * 描述：Swagger配置类
 * </p>
 * <p>
 * 版权：
 * <p>
 * <p>
 * &co
 * py;01星球
 *
 *
 * <p>
 * </p
 * >
 *
 *
 * <p>
 * 地址：01星球总部
 * </p>
 *
 * @author 杨潇, nick8311370879
 * @version 1.0.0
 */
@Configuration
@EnableSwagger2WebMvc
public class SwaggerConfig {

    /**
     * 商品管理接口文档
     */
    @Bean
    Docket goodsApi() {
        return SwaggerCore.defaultDocketBuilder("商品管理接口",
                "com.zeroone.star.basic_information.controller", "goods");
    }
}
