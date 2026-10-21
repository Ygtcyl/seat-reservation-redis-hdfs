package com.swe307.project2;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/**
 * SWE 307 Big Data - Project 2 giriş noktası.
 *
 * @EnableCaching : @Cacheable / @CachePut / @CacheEvict anotasyonlarını aktif eder.
 *                  Spring, bu anotasyonlu metotların etrafına bir "proxy" sarar;
 *                  metot çağrılmadan önce Redis'e bakar (HIT ise metot hiç çalışmaz).
 */
@SpringBootApplication
@EnableCaching
public class Project2Application {
    public static void main(String[] args) {
        SpringApplication.run(Project2Application.class, args);
    }
}
