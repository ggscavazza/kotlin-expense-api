package dev.fuxi.expense

import dev.fuxi.expense.security.JwtProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(JwtProperties::class)
class ExpenseApiApplication

fun main(args: Array<String>) {
    runApplication<ExpenseApiApplication>(*args)
}
