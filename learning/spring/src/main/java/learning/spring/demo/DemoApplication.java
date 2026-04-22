package learning.spring.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@SpringBootApplication // 声明这是一个Spring Boot应用
@RestController // 声明这是一个RESTful控制器 这个类用来写接口，给浏览器 / 前端访问
public class DemoApplication {
    public static void main(String[] args) {
      // 启动Spring Boot应用
        SpringApplication.run(DemoApplication.class, args);
    }

    @GetMapping("/hello") // 浏览器访问 /hello 就会执行这个方法
    // 接收 URL 上传过来的参数 默认值为 world
    public String hello(@RequestParam(value = "name", defaultValue = "world") String name) {
        // 返回 Hello name!
        return String.format("Hello %s!", name);
    }
}

/*
@SpringBootApplication → 标记这是 Spring Boot 项目
main + SpringApplication.run → 启动服务
@RestController → 我是接口
@GetMapping("/hello") → 浏览器访问地址
@RequestParam → 接收参数
return → 返回给浏览器看
 */
