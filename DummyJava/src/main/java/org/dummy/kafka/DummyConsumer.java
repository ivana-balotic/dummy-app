package org.dummy.kafka;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.dummy.process.LauncherAntaresProcess;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import static org.dummy.kafka.KafkaConstants.*;

public class DummyConsumer {

    private static final Logger logger = LoggerFactory.getLogger(DummyConsumer.class);

    public void start(){
        LauncherAntaresProcess lap = new LauncherAntaresProcess();

        Properties properties = new Properties();
        properties.setProperty(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, BROKER_ADDRESS);
        properties.setProperty(ConsumerConfig.GROUP_ID_CONFIG, GROUP_ID);
        properties.setProperty(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        properties.setProperty(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());

        //The try-with-resources statement in Java is a special syntax that automatically
        // closes the resource when the block finishes, even if an exception is thrown
        try (KafkaConsumer<String, String> kafkaConsumer = new KafkaConsumer<>(properties)) {
            List<String> topics = new ArrayList<>();
            topics.add(TOPIC_NAME);

            kafkaConsumer.subscribe(topics);

            while (!Thread.currentThread().isInterrupted()){ // as long as not interrupted
                // wait up to 100 milliseconds for messages
                try {
                    ConsumerRecords<String, String> consumerRecords = kafkaConsumer.poll(Duration.ofMillis(100));

                    //ConsumerRecords is a collection that can contain multiple messages at once
                    for(ConsumerRecord<String, String> consumerRecord : consumerRecords){
                        String topic = consumerRecord.topic(); // which topic the message came from
                        String value = consumerRecord.value(); // the actual message content
                        long offset = consumerRecord.offset(); // the position of this message in the topic

                        logger.info("Topic: {}, value: {}, offset: {}", topic, value, offset);

                        lap.compute();
                    }

                }
                catch (Exception e) {
                    logger.error("Error while polling Kafka: ", e);
                    Thread.currentThread().interrupt();
                }
            }

            //checking and clearing the interrupt flag here before shutdown
            boolean wasInterrupted = Thread.interrupted();
            if (wasInterrupted) {
                logger.info("Consumer interrupted, shutting down cleanly...");
            }
        }
    }
}