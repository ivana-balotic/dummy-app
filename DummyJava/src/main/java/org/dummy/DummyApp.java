package org.dummy;

import org.dummy.kafka.DummyConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DummyApp {

    private final static Logger logger = LoggerFactory.getLogger(DummyApp.class);

    public static void main(String[] args) {

        logger.info("Starting application...");
        DummyConsumer dummyConsumer = new DummyConsumer();
        dummyConsumer.start();

    }
}
