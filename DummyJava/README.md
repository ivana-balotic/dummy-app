# DummyJava — Learning Project

A dummy Java application for learning application architecture.
Consumes Kafka messages and triggers the Antares Simulator as a background OS process,
with deliberate interruption handling to test reliability.

---

## Architecture

```
Python Producer
     ↓ sends message to
Kafka Topic (Minikube)
     ↓ consumed by
DummyConsumer (Java)
     ↓ triggers
LauncherAntaresProcess
     ↓ spawns OS process
Antares Simulator
     ↓ interruption simulated after 2 seconds via
interruption-simulator thread
     ↓ handled via
InterruptedException + AtomicBoolean
     ↓ consumer shuts down cleanly
exit code 0
```

---

## Project Structure

```
DummyJava/
├── src/
│   └── main/
│       ├── java/
│       │   └── org/dummy/
│       │       ├── DummyApp.java                    # entry point
│       │       ├── kafka/
│       │       │   ├── DummyConsumer.java            # Kafka consumer
│       │       │   └── KafkaConstants.java           # broker config constants
│       │       └── process/
│       │           └── LauncherAntaresProcess.java   # ProcessBuilder + interruption handling
│       └── resources/
│           └── logback.xml                          # logging configuration
├── kafka/
│   └── k8s/
│       └── config/
│           ├── configmap.yaml                       # broker hostname and port
│           ├── kafka_pod.yaml                       # ZooKeeper + Kafka containers
│           ├── kafka_service.yaml                   # NodePort Service
│           ├── kustomization.yaml                   # ties config files together
│           └── py/
│               └── kafka_producer.py                # Python Kafka producer
└── pom.xml
```

---

## Prerequisites

The following must be installed on Ubuntu:

- Docker
- Minikube
- kubectl
- Java 21
- Python 3
- kafka-python (`pip install kafka-python`)

Check if installed:
```bash
docker --version
minikube version
kubectl version --client
python3 --version
pip show kafka-python
```

---

## Step 1 — Start Minikube

```bash
minikube start
```

Verify it is running:

```bash
minikube status
```

Expected: `host`, `kubelet`, and `apiserver` all showing **Running**.

---

## Step 2 — Deploy Kafka to Minikube

Navigate to the Kubernetes config folder:

```bash
cd kafka/k8s/config
```

Apply all configuration files:

```bash
kubectl apply -k .
```

Verify the Pod is running:

```bash
kubectl get pods
```

Expected: one Pod with status `2/2 Running` (two containers — ZooKeeper and Kafka).

---

## Step 3 — Create the Kafka topic

Get inside the Kafka container (replace `<pod-name>` with the name from `kubectl get pods`):

```bash
kubectl exec -it <pod-name> -c kafka -- /bin/bash
```

Create the topic:

```bash
kafka-topics.sh --create --topic dummy-topic --zookeeper localhost:2181 --partitions 1 --replication-factor 1
```

If the topic already exists you will see:
```
Error: Topic 'dummy-topic' already exists.
```
This is fine — the topic persists across Pod restarts.

Exit the container:

```bash
exit
```

---

## Step 4 — Start the Java application

Open the project in IntelliJ and run `DummyApp`.

Expected console output:
```
INFO  org.dummy.DummyApp - Starting application...
```

The app will now poll Kafka every 100ms waiting for messages.

---

## Step 5 — Send a message with the Python producer

From inside the `kafka/k8s/config` folder:

```bash
python3 py/kafka_producer.py
```

Expected output in IntelliJ console:
```
INFO  org.dummy.kafka.DummyConsumer - Topic: dummy-topic, value: Python, offset: 0
INFO  o.d.process.LauncherAntaresProcess - Launching Antares Simulator...
INFO  o.d.process.LauncherAntaresProcess - Antares Simulator process finished
```

---

## Interruption Testing

`LauncherAntaresProcess` has a built-in deliberate interruption mechanism for reliability testing.

After the Antares process starts, a background thread (`interruption-simulator`) fires after **2 seconds** and interrupts the waiting thread. This simulates a real-world process interruption mid-execution.

Expected output when interruption fires:
```
ERROR org.dummy.kafka.DummyConsumer - Error while polling Kafka: ...
INFO  org.dummy.kafka.DummyConsumer - Consumer interrupted, shutting down cleanly...
Process finished with exit code 0
```

Exit code 0 confirms the consumer shut down cleanly despite the interruption.

---

## After a Laptop shut down

Minikube stops when the machine shuts down. To bring everything back:

```bash
minikube start
kubectl apply -k .
```

The Kafka topic persists inside the container — no need to recreate it unless the Pod was deleted.

---

## Key Concepts

| Term | Meaning |
|------|---------|
| Pod | Smallest Kubernetes unit — wraps one or more containers |
| Deployment | Manages Pods — keeps them alive and restarts on crash |
| Service | Stable network address for reaching a Pod |
| ConfigMap | Key-value configuration store inside the cluster |
| NodePort | Port on the host machine that exposes a Service externally |
| kubectl apply | Creates or updates resources to match YAML description |
| Kustomization | Groups YAML files to apply together in correct order |
| ProcessBuilder | Java API for spawning OS-level processes |
| AtomicBoolean | Thread-safe boolean for sharing state across threads |
| InterruptedException | Exception thrown when a waiting thread is interrupted |
| Thread.interrupted() | Checks AND clears the interrupt flag on the current thread |
| exit code 0 | Process finished successfully with no errors |