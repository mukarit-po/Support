package com.mukarit.support_demo

import com.mukarit.support_demo.repository.BaseRepositoryImpl
import com.mukarit.support_demo.telegram.service.TelegramBot
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean
import org.springframework.data.jpa.repository.config.EnableJpaRepositories
import org.springframework.scheduling.annotation.EnableScheduling
import org.telegram.telegrambots.meta.TelegramBotsApi
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession

@SpringBootApplication
@EnableScheduling
@EnableJpaRepositories(repositoryBaseClass = BaseRepositoryImpl::class)
open class SupportDemoApplication {

    @Bean
    open fun telegramBotsApi(telegramBot: TelegramBot): TelegramBotsApi {
        val botsApi = TelegramBotsApi(DefaultBotSession::class.java)
        botsApi.registerBot(telegramBot)
        return botsApi
    }
}

fun main(args: Array<String>) {
    runApplication<SupportDemoApplication>(*args)
}
