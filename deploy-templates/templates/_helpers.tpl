{{- define "bpms.certificate.kafkaSecretName" -}}
{{- printf "%s-client-tls-kafka" (include "bpms.name" .) | trunc 63 | trimSuffix "-" -}}
{{- end }}
{{- define "bpms.certificate.postgresSecretName" -}}
{{- printf "%s-client-tls-postgres" (include "bpms.name" .) | trunc 63 | trimSuffix "-" -}}
{{- end }}
{{- define "bpms.name" }}
{{- default .Chart.Name .Values.nameOverride | trunc 63 | trimSuffix "-" }}
{{- end }}

{{- define "bpms.chart" }}
{{- printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" | trunc 63 | trimSuffix "-" }}
{{- end }}

{{- define "bpms.labels" }}
helm.sh/chart: {{ include "bpms.chart" . }}
{{ include "bpms.selectorLabels" . }}
{{- if .Chart.AppVersion }}
app.kubernetes.io/version: {{ .Chart.AppVersion | quote }}
{{- end }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
{{- end }}

{{- define "bpms.selectorLabels" }}
app.kubernetes.io/name: {{ include "bpms.name" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end }}

{{- define "bpms.serviceAccountName" }}
{{- if .Values.serviceAccount.create }}
{{- default (include "bpms.name" .) .Values.serviceAccount.name }}
{{- else }}
{{- default "default" .Values.serviceAccount.name }}
{{- end }}
{{- end }}

{{- define "keycloak.admin-target-realm" -}}
{{- printf "%s-%s" .Release.Namespace .Values.keycloak.realms.admin }}
{{- end -}}

{{- define "keycloak.mygov-biz-target-realm" -}}
{{- printf "%s-%s" .Release.Namespace (index .Values "keycloak" "mygov-biz-client" "realm") }}
{{- end -}}

{{- define "keycloak.officerTargetRealm" -}}
{{- printf "%s-%s" .Release.Namespace .Values.keycloak.officerClient.realm }}
{{- end -}}

{{- define "keycloak.urlPrefix" -}}
{{- printf "%s%s%s" .Values.keycloak.url "/realms/" .Release.Namespace -}}
{{- end -}}

{{- define "issuer.mygov-biz" -}}
{{- printf "%s-%s" (include "keycloak.urlPrefix" .) (index .Values "keycloak" "mygov-biz-client" "realm") -}}
{{- end -}}

{{- define "issuer.admin" -}}
{{- printf "%s-%s" (include "keycloak.urlPrefix" .) .Values.keycloak.realms.admin -}}
{{- end -}}

{{- define "issuer.officer-portal" -}}
{{- printf "%s-%s" (include "keycloak.urlPrefix" .) .Values.keycloak.realms.officerPortal -}}
{{- end }}

{{- define "jwksUri.mygov-biz" -}}
{{- printf "%s-%s%s" (include "keycloak.urlPrefix" .) (index .Values "keycloak" "mygov-biz-client" "realm") .Values.keycloak.certificatesEndpoint -}}
{{- end -}}

{{- define "jwksUri.admin" -}}
{{- printf "%s-%s%s" (include "keycloak.urlPrefix" .) .Values.keycloak.realms.admin .Values.keycloak.certificatesEndpoint -}}
{{- end -}}

{{- define "jwksUri.officer-portal" -}}
{{- printf "%s-%s%s" (include "keycloak.urlPrefix" .) .Values.keycloak.realms.officerPortal .Values.keycloak.certificatesEndpoint -}}
{{- end }}

{{- define "traffic.excludeOutboundPorts" }}
{{- $ports := list }}
{{- if .Values.postgres.port }}
{{- $ports = append $ports .Values.postgres.port }}
{{- end }}
{{- if .Values.extraTrafficExcludeOutboundPorts }}
{{- $ports = append $ports .Values.extraTrafficExcludeOutboundPorts }}
{{- end }}
{{- if $ports }}
{{- join "," $ports }}
{{- end }}
{{- end }}

{{- define "bpms.istioResources" -}}
{{- if .Values.istio.sidecar.resources.limits.cpu }}
sidecar.istio.io/proxyCPULimit: {{ .Values.istio.sidecar.resources.limits.cpu | quote }}
{{- end }}
{{- if .Values.istio.sidecar.resources.limits.memory }}
sidecar.istio.io/proxyMemoryLimit: {{ .Values.istio.sidecar.resources.limits.memory | quote }}
{{- end }}
{{- if .Values.istio.sidecar.resources.requests.cpu }}
sidecar.istio.io/proxyCPU: {{ .Values.istio.sidecar.resources.requests.cpu | quote }}
{{- end }}
{{- if .Values.istio.sidecar.resources.requests.memory }}
sidecar.istio.io/proxyMemory: {{ .Values.istio.sidecar.resources.requests.memory | quote }}
{{- end }}
{{- end -}}

{{- define "s3.bucketName" }}
{{- $clusterName := .clusterName }}
{{- $namespace := .namespace }}
{{- $bucketName := .bucketName }}
{{- printf "%s-%s-%s" $clusterName $namespace $bucketName }}
{{- end }}

{{- define "database.name" -}}
{{- if .Values.postgres.databaseOverwrite -}}
{{- .Values.postgres.databaseOverwrite -}}
{{- else -}}
{{- $clusterName := .Values.clusterName | replace "-" "_" -}}
{{- $releaseNameSpace := .Release.Namespace | replace "-" "_" -}}
{{- printf "%s_%s_%s" $clusterName $releaseNameSpace .Values.postgres.database -}}
{{- end -}}
{{- end -}}
{{- define "bpms.certificate.rabbitmqSecretName" -}}
{{- printf "%s-client-tls-rabbitmq" (include "bpms.name" .) | trunc 63 | trimSuffix "-" -}}
{{- end }}
