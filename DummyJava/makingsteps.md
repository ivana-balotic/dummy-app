# Local Kafka Cluster Setup on Minikube

## Prerequisites
Three tools required on Ubuntu:
- **Docker** — runs the containers
- **Minikube** — creates a local Kubernetes cluster on your laptop
- **kubectl** — command line tool to communicate with the cluster

Check if installed:
```
docker --version
minikube version
kubectl version --client
```

---

## Step 1 — Start Minikube
```
minikube start
minikube status
```
Expected output: `host`, `kubelet`, and `apiserver` all showing **Running**.

---

## Step 2 — Create configuration files
Create the following folder structure:
```
kafka/k8s/config/
├── configmap.yaml
├── kafka_pod.yaml
├── kafka_service.yaml
└── kustomization.yaml
```

### configmap.yaml
Stores broker connection values as key-value pairs.
- `broker.hostname` — Minikube IP address (get with `minikube ip`)
- `broker.port` — NodePort used to expose Kafka externally

### kafka_pod.yaml
Defines one Deployment with two containers inside one Pod:
- `wurstmeister/zookeeper:latest` — ZooKeeper container
- `wurstmeister/kafka:2.13-2.8.1` — Kafka container

Both run in the same Pod so Kafka connects to ZooKeeper via `localhost:2181`.
`KAFKA_ADVERTISED_HOST_NAME` and `KAFKA_ADVERTISED_PORT` are pulled from the ConfigMap.

### kafka_service.yaml
Defines one Service of type `NodePort`:
- Exposes Kafka externally on the chosen NodePort (e.g. `30002`)
- Routes traffic internally to container port `9092`
- Selector matches the label defined in `kafka_pod.yaml`

### kustomization.yaml
Ties all three files together. Resources must be listed in this order:
1. `configmap.yaml` — must exist before Pods try to read from it
2. `kafka_pod.yaml` — Pods come after config
3. `kafka_service.yaml` — Services come last

---

## Step 3 — Apply configuration to Minikube
Navigate to the `kafka/k8s/config/` folder and run:
```
kubectl apply -k .
```
Kubernetes reads the files, pulls the Docker images, and starts the Pod.

Verify the Pod is running:
```
kubectl get pods
```
Expected: one Pod with status `2/2 Running` (two containers — ZooKeeper and Kafka).

---

## Step 4 — Create the Kafka topic
Get inside the Kafka container:
```
kubectl exec -it <pod-name> -c kafka -- /bin/bash
```

Create the topic:
```
kafka-topics.sh --create --topic dummy-topic --zookeeper localhost:2181 --partitions 1 --replication-factor 1
```

Exit the container:
```
exit
```

---

## Step 5 — Connect Java and Python
- Java consumer (IntelliJ) subscribes to `dummy-topic`, polls every 100ms
- Python producer sends a message to `dummy-topic` 
- Message arrives in IntelliJ console showing topic, value, and offset

---

## After shutting down
```
minikube start
kubectl apply -k .
```
The topic persists inside the container — no need to recreate it unless the Pod is deleted.

---

## Key Concepts

| Term | Meaning |
|------|---------|
| Pod | Smallest Kubernetes unit — wraps one or more containers |
| Deployment | Manages Pods — keeps them alive and restarts them if they crash |
| Service | Stable network address for reaching a Pod |
| ConfigMap | Key-value store for configuration inside the cluster |
| NodePort | Port opened on the host machine to expose a Service externally |
| kubectl apply | Creates or updates resources to match the YAML description |
| Kustomization | Groups multiple YAML files so they can be applied together |