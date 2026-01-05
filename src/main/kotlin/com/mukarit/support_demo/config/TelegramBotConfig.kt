package com.mukarit.support_demo.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Configuration

@Configuration
@ConfigurationProperties(prefix = "telegram.bot")
open class TelegramBotConfig(
    var token: String = "",
    var username: String = ""
)