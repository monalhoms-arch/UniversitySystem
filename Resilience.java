@Bean
public ConnectionFactory connectionFactory() {
    ActiveMQConnectionFactory factory = new ActiveMQConnectionFactory();
    factory.setBrokerURL("failover:(tcp://primary:61616,tcp://backup:61616)");
    factory.setUseAsyncSend(true);
    factory.setAlwaysSyncSend(false);
    return factory;
}