# bpms

![Version: 0.0.1](https://img.shields.io/badge/Version-0.0.1-informational?style=flat-square) ![Type: application](https://img.shields.io/badge/Type-application-informational?style=flat-square) ![AppVersion: 0.0.1](https://img.shields.io/badge/AppVersion-0.0.1-informational?style=flat-square)

Chart for deployng bpms with postgres database

**Homepage:** <https://github.com/epam/dsdp-bpms>

## Maintainers

| Name | Email | Url |
| ---- | ------ | --- |
| DEV Team |  |  |

## Source Code

* <https://github.com/epam/dsdp-bpms>

## Values

| Key | Type | Default | Description |
|-----|------|---------|-------------|
| bpms.scheduled.cleanProcess.batchSize | int | `150` |  |
| bpms.scheduled.cleanProcess.cron | string | `"0 0 23 * * *"` |  |
| bpms.scheduled.cleanProcess.timezone | string | `"UTC"` |  |
| bpms.scheduled.cleanProcess.ttl | string | `"30D"` |  |
| certificate.issuerName | string | `""` |  |
| certificate.kafka.enabled | bool | `false` |  |
| certificate.postgres.enabled | bool | `false` |  |
| certificate.rabbitmq.enabled | bool | `false` |  |
| clusterName | string | `""` |  |
| config.audit.kafka.schemaRegistryUrl | string | `""` |  |
| config.camunda.bpm.database.schemaUpdate | bool | `false` |  |
| config.camunda.bpm.databaseHistoryLevel | string | `"ACTIVITY"` |  |
| config.camunda.bpm.historyLevel | string | `"AUDIT"` |  |
| config.camunda.bpm.jobExecution.corePoolSize | int | `3` |  |
| config.camunda.bpm.jobExecution.deploymentAware | bool | `false` |  |
| config.camunda.bpm.jobExecution.maxJobsPerAcquisition | int | `3` |  |
| config.camunda.bpm.jobExecution.maxPoolSize | int | `10` |  |
| config.camunda.bpm.jobExecution.queueCapacity | int | `3` |  |
| config.cleanup.bp-end-listeners.file-cleaner.enabled | bool | `true` |  |
| config.cleanup.bp-end-listeners.form-data-cleaner.delay-seconds | int | `30` |  |
| config.cleanup.bp-end-listeners.form-data-cleaner.enabled | bool | `true` |  |
| config.cleanup.bp-end-listeners.thread-pool-size | int | `10` |  |
| config.dataFactory.enabled | bool | `false` |  |
| config.datasource.maxPoolSize | int | `10` |  |
| config.dds.url | string | `"http://digital-document-service:8080"` |  |
| config.digital-signature-service.url | string | `"http://digital-signature-ops:8080"` |  |
| config.digitalSignature.provider | string | `"nop"` |  |
| config.esa.url | string | `"http://excerpt-service-api:8080"` |  |
| config.observation.enabled | bool | `true` |  |
| config.observation.metrics.enabled | bool | `false` |  |
| config.observation.tracing.bp-service-name | string | `"ddm-bpm"` |  |
| config.observation.tracing.enabled | bool | `false` |  |
| config.observation.tracing.engine.enabled | bool | `true` |  |
| config.observation.tracing.flush-rate | int | `30000` |  |
| config.rabbitmq.enabled | bool | `false` |  |
| config.rabbitmq.exchangeName | string | `""` |  |
| config.rabbitmq.lockExpiryCheckPoolSize | int | `2` |  |
| config.rabbitmq.notificationRetryAttempts | int | `5` |  |
| config.rabbitmq.notificationRetryInitialIntervalMs | int | `1000` |  |
| config.rabbitmq.notificationRetryMaxIntervalMs | int | `30000` |  |
| config.rabbitmq.notificationRetryMultiplier | int | `2` |  |
| config.rabbitmq.recoveryPageSize | int | `100` |  |
| config.rabbitmq.secretName | string | `""` |  |
| config.rabbitmq.ssl.enabled | bool | `true` |  |
| config.rabbitmq.virtualHost | string | `"/"` |  |
| config.restTemplate.sslCheckingEnabled | bool | `false` |  |
| config.springOpenfeign.default.connectTimeout | int | `10000` |  |
| config.springOpenfeign.default.readTimeout | int | `60000` |  |
| config.springOpenfeign.okhttp.maxRequests | string | `"200"` |  |
| config.springOpenfeign.okhttp.maxRequestsPerHost | string | `"50"` |  |
| config.storage.applicationContext.type | string | `"external"` |  |
| config.storage.externalContext.service.baseUrl | string | `"http://application-external-context:8080/v1alpha/applications"` |  |
| config.tracing.enabled | bool | `false` |  |
| config.tracing.samplingProbability | float | `0.1` |  |
| container.extraEnvVars | string | `""` |  |
| container.extraVolumeMounts | string | `""` |  |
| container.extraVolumes | string | `""` |  |
| container.livenessProbe | string | `"httpGet:\n  path: /actuator/health/liveness\n  port: {{ .Values.container.port }}\n  httpHeaders:\n    - name: X-B3-Sampled\n      value: \"0\"\nfailureThreshold: 30\ninitialDelaySeconds: 55\nperiodSeconds: 10\nsuccessThreshold: 1\ntimeoutSeconds: 1\n"` |  |
| container.port | int | `8080` |  |
| container.readinessProbe | string | `"httpGet:\n  path: /actuator/health/readiness\n  port: {{ .Values.container.port }}\n  httpHeaders:\n    - name: X-B3-Sampled\n      value: \"0\"\nfailureThreshold: 10\ninitialDelaySeconds: 65\nperiodSeconds: 10\nsuccessThreshold: 1\ntimeoutSeconds: 5\n"` |  |
| container.resources.limits | object | `{}` |  |
| container.resources.requests | object | `{}` |  |
| container.securityContext.runAsGroup | int | `1001` |  |
| container.securityContext.runAsNonRoot | bool | `true` |  |
| container.securityContext.runAsUser | int | `1001` |  |
| dnsWildcard | string | `"example.com"` |  |
| externalTaskUserSetup.image.pullPolicy | string | `"IfNotPresent"` |  |
| externalTaskUserSetup.image.repository | string | `"busybox"` |  |
| externalTaskUserSetup.image.tag | float | `1.32` |  |
| externalTaskUserSetup.securityContext.allowPrivilegeEscalation | bool | `false` |  |
| externalTaskUserSetup.securityContext.runAsGroup | int | `1000` |  |
| externalTaskUserSetup.securityContext.runAsNonRoot | bool | `true` |  |
| externalTaskUserSetup.securityContext.runAsUser | int | `1000` |  |
| extraTrafficExcludeOutboundPorts | string | `""` |  |
| fileStorageBucket.name | string | `"lowcode-file-storage"` |  |
| global.deploymentMode | string | `nil` |  |
| global.deploymentStrategy | string | `"Recreate"` |  |
| global.drdp.enabled | bool | `false` |  |
| global.imagePullSecrets | list | `[]` |  |
| global.imageRegistry | string | `""` |  |
| global.language | string | `"en"` |  |
| global.region | string | `"global"` |  |
| global.supportedLanguages[0] | string | `"en"` |  |
| hpa.enabled | bool | `false` |  |
| hpa.maxReplicas | int | `3` |  |
| hpa.minReplicas | int | `1` |  |
| image.digest | string | `""` |  |
| image.pullPolicy | string | `"IfNotPresent"` |  |
| image.pullSecrets[0] | string | `"regcred"` |  |
| image.repository | string | `""` |  |
| image.tag | string | `""` |  |
| ingress.enabled | bool | `true` |  |
| ingress.ingressClassName | string | `""` |  |
| ingress.istioGatewayPort | int | `443` |  |
| initContainers.updateHistoryLevel.commandOverwrite | string | `""` |  |
| initContainers.updateHistoryLevel.extraEnvVars | string | `""` |  |
| initContainers.updateHistoryLevel.extraVolumeMounts | string | `""` |  |
| initContainers.updateHistoryLevel.image.pullPolicy | string | `"IfNotPresent"` |  |
| initContainers.updateHistoryLevel.image.repository | string | `"postgres"` |  |
| initContainers.updateHistoryLevel.image.tag | float | `18.4` |  |
| istio.sidecar.enabled | bool | `true` |  |
| istio.sidecar.requestsLimitsEnabled | bool | `true` |  |
| istio.sidecar.resources.limits | object | `{}` |  |
| istio.sidecar.resources.requests | object | `{}` |  |
| jaegerTracing.enabled | bool | `false` |  |
| kafka.bootstrapServers | string | `""` |  |
| kafka.clusterName | string | `"kafka-cluster"` |  |
| kafka.errorHandler.initialInterval | int | `1500` |  |
| kafka.errorHandler.maxElapsedTime | int | `6000` |  |
| kafka.errorHandler.multiplier | int | `2` |  |
| kafka.numPartitions | int | `15` |  |
| kafka.replicationFactor | int | `1` |  |
| kafka.schemaRegistrySecretName | string | `""` |  |
| kafka.secretName | string | `""` |  |
| kafka.ssl.certType | string | `"PEM"` |  |
| kafka.ssl.enabled | bool | `true` |  |
| keycloak.certificatesEndpoint | string | `"/protocol/openid-connect/certs"` |  |
| keycloak.cicdDeployer.clientName | string | `"cicd-deployer"` |  |
| keycloak.cicdDeployer.secretName | string | `"keycloak-client-cicd-deployer-realm-admin-secret"` |  |
| keycloak.externalTaskUserClient.clientName | string | `"external-task-user"` |  |
| keycloak.mygov-biz-client.clientName | string | `"realm-admin"` |  |
| keycloak.mygov-biz-client.realm | string | `"mygov-biz-portal"` |  |
| keycloak.mygov-biz-client.secretName | string | `"keycloak-client-realm-admin-realm-mygov-biz-secret"` |  |
| keycloak.officerClient.clientName | string | `"realm-admin"` |  |
| keycloak.officerClient.realm | string | `"officer-portal"` |  |
| keycloak.officerClient.secretName | string | `"keycloak-client-realm-admin-realm-officer-secret"` |  |
| keycloak.officerPortal.enable | bool | `false` |  |
| keycloak.officerSystemClient.clientName | string | `"user-attributes-management"` |  |
| keycloak.officerSystemClient.realm | string | `"officer-portal"` |  |
| keycloak.officerSystemClient.secretName | string | `"keycloak-client-user-attributes-management-realm-officer-secret"` |  |
| keycloak.realms.admin | string | `"admin"` |  |
| keycloak.realms.officerPortal | string | `"officer-portal"` |  |
| keycloak.systemUserClient.clientName | string | `"system-user"` |  |
| keycloak.systemUserClient.public | bool | `false` |  |
| keycloak.systemUserClient.secretName | string | `"keycloak-client-system-user-realm-mygov-biz-secret"` |  |
| keycloak.url | string | `""` |  |
| logLevel | string | `"info"` |  |
| networkPolicy.enabled | bool | `true` |  |
| networkPolicy.extraIngressFrom | list | `[]` |  |
| networkPolicy.ingressFrom[0].podSelector.matchLabels."app.kubernetes.io/name" | string | `"excerpt-service-api"` |  |
| networkPolicy.ingressFrom[1].podSelector.matchLabels."app.kubernetes.io/name" | string | `"digital-document-service"` |  |
| networkPolicy.ingressFrom[2].podSelector.matchLabels.app | string | `"tekton"` |  |
| networkPolicy.localDevelopmentIngressFrom[0].podSelector.matchLabels.istio | string | `"ingressgateway"` |  |
| nodeSelector | object | `{}` |  |
| otelExporter.endpoint | string | `"http://jaeger-collector.opentelemetry-operator:4318/v1/traces"` |  |
| otlpMetricsExporter.enabled | bool | `false` |  |
| otlpMetricsExporter.endpoint | string | `"http://opentelemetry-kube-stack-daemon-collector.opentelemetry-operator:4318/v1/metrics"` |  |
| podSecurityContext.fsGroup | int | `1001` |  |
| postgres.appSecretName | string | `"postgresql-app-secrets"` |  |
| postgres.database | string | `"camunda"` |  |
| postgres.databaseOverwrite | string | `""` |  |
| postgres.host | string | `""` |  |
| postgres.integrationSecretName | string | `"postgresql-connection-details"` |  |
| postgres.port | string | `""` |  |
| postgres.ssl.caFile | string | `"cacert"` |  |
| postgres.ssl.certFile | string | `"cert"` |  |
| postgres.ssl.defaultMode | int | `288` |  |
| postgres.ssl.enabled | bool | `false` |  |
| postgres.ssl.keyFile | string | `"key_der"` |  |
| postgres.ssl.mountPath | string | `"/etc/x509/pg"` |  |
| replicas | string | `""` |  |
| s3.certificateAuthority.private | bool | `false` |  |
| s3.certificateAuthority.secret.key | string | `"cacert"` |  |
| s3.certificateAuthority.secret.mountPath | string | `"/etc/x509/s3"` |  |
| s3.certificateAuthority.secret.name | string | `""` |  |
| s3.fileStorageBucket.secretName | string | `"lowcode-file-storage"` |  |
| s3.url | string | `""` |  |
| service.port | int | `8080` |  |
| serviceAccount.create | bool | `true` |  |
| serviceMonitor.enabled | bool | `false` |  |
| serviceMonitor.interval | string | `"15s"` |  |
| serviceMonitor.kiali.enabled | bool | `false` |  |
| serviceMonitor.kiali.interval | string | `"15s"` |  |
| serviceMonitor.kiali.port | int | `15090` |  |
| serviceMonitor.kiali.scrapePath | string | `"/stats/prometheus"` |  |
| serviceMonitor.scrapePath | string | `"/actuator/prometheus"` |  |