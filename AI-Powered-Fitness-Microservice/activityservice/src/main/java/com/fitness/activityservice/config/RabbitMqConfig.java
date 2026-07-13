package com.fitness.activityservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    // Read the values from your application.yml
    @Value("${rabbitmq.queue.name}")
    private String queueName;

    @Value("${rabbitmq.exchange.name}")
    private String exchangeName;

    @Value("${rabbitmq.routing.key}")
    private String routingKey;

    // 1. Define the Queue
    @Bean
    public Queue activityQueue(){
        return new Queue(queueName, true);
    }

    // 2. Define the Exchange
    @Bean
    public DirectExchange fitnessExchange() {
        return new DirectExchange(exchangeName);
    }

    // 3. Bind the Queue to the Exchange using the Routing Key
    @Bean
    public Binding binding() {
        return BindingBuilder
                .bind(activityQueue())
                .to(fitnessExchange())
                .with(routingKey);
    }

    // 4. Message Converter
//    @Bean
//    public MessageConverter jsonMessageConverter(){
//        return new JacksonJsonMessageConverter();
//    }
}