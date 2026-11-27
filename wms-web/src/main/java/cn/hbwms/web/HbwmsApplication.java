package cn.hbwms.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.mybatis.spring.annotation.MapperScan;
@SpringBootApplication(scanBasePackages="cn.hbwms")
@MapperScan("cn.hbwms.core.account")
public class HbwmsApplication {
    public static void main(String[] args){
        SpringApplication.run(HbwmsApplication.class,args);
    }
}