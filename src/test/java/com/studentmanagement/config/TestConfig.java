package com.studentmanagement.config;

import com.studentmanagement.mapper.AddressMapperImpl;
import com.studentmanagement.mapper.StudentMapperImpl;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

@TestConfiguration(proxyBeanMethods = false)
@Import({StudentMapperImpl.class, AddressMapperImpl.class})
public class TestConfig {
}
