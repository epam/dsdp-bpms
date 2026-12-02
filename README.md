# Business-process-management-service

This service is used for business-process management. It's a Spring Boot application
over [Camunda Platform 7](https://github.com/camunda/camunda-bpm-platform).

## Components

Business-process-management-service provides a set of components that extend Camunda API:

* [ddm-bpm](ddm-bpm) - central module with application configuration and main class
* [ddm-bpm-api](ddm-bpm-api) - main data-transfer objects that are used in ddm-bpm-client and
  ddm-bpm-rest.
* [ddm-bpm-client](ddm-bpm-client) - Feign clients for http cross-service integration.
* [ddm-bpm-data-accessor](ddm-bpm-data-accessor) - business-process variables management.
* [ddm-bpm-engine](ddm-bpm-engine) - extending business-processes parsing and processing.
* [ddm-bpm-extension](ddm-bpm-extension) - custom business-process extensions that implemented as
  ExecutionDelegates.
* [ddm-bpm-juel-function](ddm-bpm-juel-function) - custom JUEL functions available in BPMN
  expressions and conditions.
* [ddm-bpm-history-event-handler](ddm-bpm-history-event-handler) - sending Camunda history events to
  external database.
* [ddm-bpm-integration-tests](ddm-bpm-integration-tests) - integration testing of whole application.
* [ddm-bpm-observation-plugin](ddm-bpm-observation-plugin) - plugin that adds business-process
  execution
  metrics in Prometheus.
* [ddm-bpm-rest](ddm-bpm-rest) - extending Camunda REST API.
* [ddm-bpm-security](ddm-bpm-security) - managing camunda authentication and authorization for user.
* [ddm-bpm-storage](ddm-bpm-storage) - managing form and file data in the storage during process
  execution.

## Service Usage

As this service is designed to be used in Kubernetes in scope of a platform there described
instruction only for usage for local development.

### Installation

#### Prerequisites

1. Installed [Java OpenJDK 21](https://openjdk.org/install/), [Maven](https://maven.apache.org/)
   and [Docker](https://www.docker.com/) or [Minikube](https://minikube.sigs.k8s.io/docs/start/).
2. Maven is configured to use Nexus repository with all needed dependencies.

#### Configuring

* Configuration can be changed
  here [application-local.yml](ddm-bpm/src/main/resources/application-local.yml).
* Any jvm attributes can be added to JAVA_OPTS environment variable in
  business-process-management-service in [docker-compose.yml](docker-compose.yml).
* Wiremock stubs can be added in [docker-local](docker-local) folder with mounting
  in [docker-compose.yml](docker-compose.yml).
  E.g. [digital-signature-ops-mock](docker-local/digital-signature-ops-mock).
  Or stubs can be added in runtime by path ```__admin/webapp/mappings```
   * [digital-document-service-mock](http://localhost:8082/__admin/webapp/mappings)
   * [excerpt-service-api-mock](http://localhost:9999/__admin/webapp/mappings)
   * [digital-signature-ops-mock](http://localhost:8100/__admin/webapp/mappings)
   * [registry-rest-api-mock](http://localhost:8877/__admin/webapp/mappings)
   * [keycloak-mock](http://localhost:8200/__admin/webapp/mappings)

#### Quick installation

1. Build the service
    ```shell
    mvn package
    ```
2. Copy the application jar file to root project directory
    ```shell
    mkdir -p target && cp ddm-bpm/target/ddm-bpm-1.0.0-SNAPSHOT.jar target/
    ```
3. Create registry-network. All services in compose file are in this network. If you needed to use
   real service instead of a mock add it to this network instead:
    ```shell
    docker network create registry-network
    ```
4. Run Docker-compose
    ```shell
    docker-compose up -d
    ```
5. Access container logs:
   ```shell
   docker logs business-process-management-service -f
   ```
6. Go to http://localhost:8080/openapi to open services Swagger, or connect to localhost:5005 with
   remote debug.
7. In case if you need to rebuild the service you also need to remove service docker image:
   ```shell
   docker rmi bpms-business-process-management-service -f
   ```

### Installation in Minikube

#### Prerequisites

1. Installed [Java OpenJDK 21](https://openjdk.org/install/), [Maven](https://maven.apache.org/)
   and [Minikube](https://minikube.sigs.k8s.io/docs/).
2. Maven is configured to use Nexus repository with all needed dependencies.
3. On the running minikube cluster installed:
   1. [Kafka](#kafka-installation)
   2. [Keycloak](#keycloak-installation)
   3. [Postgres](#postgres-installation)
   4. [Istio](#istio-installation)
   5. [RabbitMQ](#rabbitmq-installation) (optional — required only when `rabbitmq.enabled: true`)
   6. [Stubs](#stub-installation)

##### Kafka installation

1. Deploy Strimzi:
   ```shell
   kubectl create namespace kafka
   kubectl create -f 'https://strimzi.io/install/latest?namespace=kafka' -n kafka
   kubectl apply -f https://strimzi.io/examples/latest/kafka/kafka-single-node.yaml -n kafka
   ```
   For more info see [instruction](https://strimzi.io/quickstarts/) on ```Minikube``` tab.
2. After kafka cluster is created you can install Kafka-ui (Optional):
   1. Install kafka-ui to ```kafka``` namespace:
      ```shell
      helm repo add kafka-ui https://provectus.github.io/kafka-ui-charts
      helm install kafka-ui kafka-ui/kafka-ui \
         --set envs.config.KAFKA_CLUSTERS_0_NAME=local \
         --set envs.config.KAFKA_CLUSTERS_0_BOOTSTRAPSERVERS=my-cluster-kafka-bootstrap:9092 \
         --namespace kafka
      ```
   2. Port forward to Kafka-UI pod:
      ```shell
      kubectl -n kafka port-forward svc/kafka-ui 8083:80
      ```
   3. Go to [Kafka-UI](http://localhost:8083)

##### Keycloak installation
1. Install keycloak operator and keycloak
   ```shell
   kubectl create namespace user-management
   helm repo add epamedp https://epam.github.io/edp-helm-charts/stable
   helm install keycloak-operator epamedp/keycloak-operator --version 1.30.0 --set name=keycloak-operator
   kubectl create -f https://raw.githubusercontent.com/keycloak/keycloak-quickstarts/refs/heads/main/kubernetes/keycloak.yaml -n user-management
   ```
2. Install keycloak custom resource and wait for it have status connected.
   ```shell
   kubectl apply -f ./minikube-local/keycloak.yml
   ```
3. Install the required realms and clients for bpms
   ```shell
   kubectl apply -f ./minikube-local/keycloak-config.yml
   ```
4. If you need access to keycloak from browser then port-forward it:
   ```shell
   kubectl -n user-management port-forward svc/keycloak 8090:8080
   ```
   And go to [Keycloak-UI](http://localhost:8090). Credentials are ```admin:admin```

##### Postgres installation
1. Install bpm-db service:
   ```shell
   kubectl apply -f ./minikube-local/bpm-db.yml
   ```

##### Istio installation
1. Install istio on cluster.
   ```shell
   helm repo add istio https://istio-release.storage.googleapis.com/charts
   helm repo update
   helm install istio-base istio/base -n istio-system --set defaultRevision=default --create-namespace
   ```
   For more info see [Istio Install with Helm](https://istio.io/latest/docs/setup/install/helm/).

##### RabbitMQ installation

RabbitMQ is optional. Install it when you need the external-task notification feature
(`rabbitmq.enabled: true` in `minikube-local/values.yaml`).

The [RabbitMQ Cluster Operator](https://www.rabbitmq.com/kubernetes/operator/install-operator)
is used — it is the official operator from the RabbitMQ team, requires no external Helm registry,
and uses the free official `rabbitmq` Docker Hub image.
No certificate generation is needed for local dev (`rabbitmq.ssl.enabled: false`).

1. Pull the required images inside Minikube (only needed once):
   ```shell
   minikube ssh -- docker pull ghcr.io/rabbitmq/cluster-operator:2.21.0
   minikube ssh -- docker pull rabbitmq:4-management
   ```
2. Install the RabbitMQ Cluster Operator into the cluster:
   ```shell
   kubectl apply -f "https://github.com/rabbitmq/cluster-operator/releases/latest/download/cluster-operator.yml"
   kubectl wait --for=condition=available deployment/rabbitmq-cluster-operator \
     -n rabbitmq-system --timeout=120s
   ```
3. Deploy the RabbitMQ cluster:
   ```shell
   kubectl apply -f ./minikube-local/rabbitmq.yml
   kubectl wait --for=condition=ready pod -l app.kubernetes.io/name=rabbitmq --timeout=180s
   ```
4. Create the `rabbitmq-bpms-secret` from the operator-generated credentials:
   ```shell
   kubectl create secret generic rabbitmq-bpms-secret \
     --from-literal=address="rabbitmq.default.svc.cluster.local" \
     --from-literal=port="5672" \
     --from-literal=username="$(kubectl get secret rabbitmq-default-user -o jsonpath='{.data.username}' | base64 -d)" \
     --from-literal=password="$(kubectl get secret rabbitmq-default-user -o jsonpath='{.data.password}' | base64 -d)"
   ```
5. Optional: access the management UI:
   ```shell
   kubectl port-forward svc/rabbitmq 15672:15672
   ```
   Go to [http://localhost:15672](http://localhost:15672).
   Retrieve credentials: `kubectl get secret rabbitmq-default-user -o jsonpath='{.data.username}' | base64 -d`

> **TLS for non-local environments:** set `rabbitmq.ssl.enabled: true` in your values and
> populate `cacert`, `cert`, and `key` fields in `rabbitmq-bpms-secret` with PEM content.
> Also change `port` to `5671` and configure the `RabbitmqCluster` CR with a TLS secret.

##### Stub installation
1. Install stub secrets and configmaps that are required for deployment:
   ```shell
   kubectl apply -f ./minikube-local/stubs.yml
   ```
   These stubs are empty secrets and configmaps that are using in production environment and do not need in minikube 
   local setup. 

#### Configuring

* Configuration can be changed in bpms config-map that is
  described [here](deploy-templates/templates/configmaps/application-config.yaml) or in runtime in minikube
  dashboard with pod restarting.
* Any jvm attributes can be added to minikube values in JAVA_OPTS env
  variable [here](minikube-local/values.yaml) or in runtime in minikube
  dashboard.

#### Bpms installing

1. Build the service
    ```shell
    mvn package
    ```
2. Copy the application jar file to root project directory
   ```shell
   mkdir -p target && cp ddm-bpm/target/ddm-bpm-1.0.0-SNAPSHOT.jar target/
   ```
3. Build Docker image:
   ```shell
   minikube image build -t bpms:latest .
   ```
   You can check if image is built and exists in Minikube by:
   ```shell
   minikube image ls --format=table
   ```
4. Install bpms using Helm:
   ```shell
   helm install bpms-local deploy-templates -f ./minikube-local/values.yaml
   ```
   Or if bpms-local already installed:
   ```shell
   helm upgrade bpms-local deploy-templates -f ./minikube-local/values.yaml
   ```
   In order to uninstall bpms-local use:
   ```shell
   helm uninstall bpms-local
   ```
   If bpms-local is installed and bpms image is rebuilt just delete bpms pod.
5. Deployment health and service logs can be found in Minikube Dashboard:
   ```shell
   minikube dashboard
   ```
   Managing cluster can also be performed here.
6. After service deploying run next:
   ```shell
   kubectl port-forward svc/bpms 8080:8080
   ```
   Go to [BPMS Swagger](http://localhost:8080/openapi)

### Usage

### Usage
1. Generate JWT token for the service (e.g. [here](https://jwt.io/)). The token **must** have
   _preferred_username_ claim. And use it in ```Authorize```
   in [Swagger](http://localhost:8080/openapi).
   > **_NOTE:_** by default service have no authorization in local profile. This is needed if
   business-process accesses user info or uses the token in integrations.
2. Deploy executable business-process using _POST /deployment/create_
   > **_NOTE:_** _tenant_id_ **must** be ```null``` so disable the checkbox ```Send empty value```
   if you're using Swagger. Also, file extension **must** be ```.bpmn```. In other case you won't
   see your process in the list of processes.
3. Start business-process using _POST /process-definition/key/{key}/start_ where ```key``` is
   business-process-definition key defined in bpmn file. If your business-process requires
   a start-form, provide the form data through the application external context and reference it
   via the ```start_form_ceph_key``` variable in the starting business-process request body.
4. Mock every request that will be needed for business-process using Wiremock UI by
   path ```__admin/webapp/mappings```.
5. Complete business-process tasks using _POST /extended/task/{id}/complete_ where ```id``` is a
   task id which can be retrieved by selecting task list (_/extended/task_ or
   _/extended/task/lightweight_).
   The corresponding task-form data is read from the application external context using the key
   ```bpm-form-submissions:process/{processInstanceId}/task/{taskDefinitionKey}```
   where ```processInstanceId``` is the id of the current process-instance
   and ```taskDefinitionKey``` is the key of the task defined in the bpmn file.

### Testing

1. Stop the docker-compose if it's running:
    ```shell
    docker-compose stop
    ```
2. Run verify on maven:
    ```shell
    mvn verify
    ```

## License

The ddm-bpm-parent is Open Source software released under
the [Apache 2.0 license](https://www.apache.org/licenses/LICENSE-2.0).