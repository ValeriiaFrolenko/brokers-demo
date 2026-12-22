package vfrolenko.stand.common.config;

public record ConnectionSettings(String host, Integer port, String username, String password) {

    public ConnectionSettings {
        host = Required.value(host, "stand.rabbitmq.connection.host");
        port = Required.value(port, "stand.rabbitmq.connection.port");
        username = Required.value(username, "stand.rabbitmq.connection.username");
        password = Required.value(password, "stand.rabbitmq.connection.password");
    }
}
