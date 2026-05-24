package com.example.auth.configs;


import com.example.auth.metrics.RabbitMetricsService;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    @Value("${spring.rabbitmq.host}")
    private String host;

    @Value("${spring.rabbitmq.port:5672}")
    private int port;

    @Value("${spring.rabbitmq.username}")
    private String username;

    @Value("${spring.rabbitmq.password}")
    private String password;

    @Bean
    public ConnectionFactory connectionFactory() {
        CachingConnectionFactory factory = new CachingConnectionFactory(host, port);
        factory.setUsername(username);
        factory.setPassword(password);
        return factory;
    }

    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }

    @Bean
    public Jackson2JsonMessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter());
        return factory;
    }


    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, RabbitMetricsService rabbitMetricsService) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        template.setBeforePublishPostProcessors(new MetricsMessagePostProcessor(rabbitMetricsService));
        return template;
    }

    private record MetricsMessagePostProcessor(RabbitMetricsService rabbitMetricsService) implements MessagePostProcessor {
        @Override
        public Message postProcessMessage(Message message) {
            rabbitMetricsService.increment();
            return message;
        }
    }

    // --- Exchanges ---
    @Bean
    public TopicExchange calendarEventExchange() {
        return new TopicExchange("auth.exchange", true, false);
    }

    // --- Queues ---
    @Bean
    public Queue calendarEventQueue() {
        return new Queue("auth.queue", true);
    }


    // --- Bindings ---
    @Bean
    public Binding bindingCalendarEvent(Queue calendarEventQueue, TopicExchange calendarEventExchange) {
        return BindingBuilder.bind(calendarEventQueue).to(calendarEventExchange).with("auth.#");
    }



}
