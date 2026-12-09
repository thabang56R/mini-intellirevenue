package com.mini_intellirevenue;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import za.co.miniintellirevenue.Application;

@SpringBootTest(
    classes = Application.class,
    properties = {
        "spring.flyway.enabled=false",
        "app.seed.enabled=false"
    }
)
class MiniIntellirevenueApplicationTests {

    @Test
    void contextLoads() {
    }
}
