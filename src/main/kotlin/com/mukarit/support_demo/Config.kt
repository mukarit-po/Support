package com.mukarit.support_demo

import org.springframework.context.MessageSource
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.support.ReloadableResourceBundleMessageSource

@Configuration
class I18nConfig {

    @Bean
    fun messageSource(): MessageSource {
        val ms = ReloadableResourceBundleMessageSource()
        ms.setBasename("classpath:chat")
        ms.setDefaultEncoding("UTF-8")
        ms.setFallbackToSystemLocale(false)
        return ms
    }
}