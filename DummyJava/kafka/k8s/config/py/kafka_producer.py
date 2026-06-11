from kafka import KafkaProducer

kafka_config = {
    "bootstrap_servers" : ["192.168.49.2:30002"],

    "value_serializer": lambda v: v.encode('utf-8')
}

producer = KafkaProducer(**kafka_config)

producer.send(
    topic = "dummy-topic",
    value = "Python"
)

producer.flush()