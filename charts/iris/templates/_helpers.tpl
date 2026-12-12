{{/* Chart name. */}}
{{- define "iris.name" -}}
{{- default .Chart.Name .Values.nameOverride | trunc 63 | trimSuffix "-" }}
{{- end }}

{{/* Full name: release-chart, truncated to the 63 characters Kubernetes allows in names. */}}
{{- define "iris.fullname" -}}
{{- if .Values.fullnameOverride }}
{{- .Values.fullnameOverride | trunc 63 | trimSuffix "-" }}
{{- else }}
{{- $name := default .Chart.Name .Values.nameOverride }}
{{- if contains $name .Release.Name }}
{{- .Release.Name | trunc 63 | trimSuffix "-" }}
{{- else }}
{{- printf "%s-%s" .Release.Name $name | trunc 63 | trimSuffix "-" }}
{{- end }}
{{- end }}
{{- end }}

{{- define "iris.chart" -}}
{{- printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" | trunc 63 | trimSuffix "-" }}
{{- end }}

{{- define "iris.labels" -}}
helm.sh/chart: {{ include "iris.chart" . }}
{{ include "iris.selectorLabels" . }}
app.kubernetes.io/version: {{ include "iris.imageTag" . | trunc 63 | quote }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
app.kubernetes.io/component: server
{{- with .Values.commonLabels }}
{{ toYaml . }}
{{- end }}
{{- end }}

{{- define "iris.selectorLabels" -}}
app.kubernetes.io/name: {{ include "iris.name" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end }}

{{- define "iris.serviceAccountName" -}}
{{- if .Values.serviceAccount.create }}
{{- default (include "iris.fullname" .) .Values.serviceAccount.name }}
{{- else }}
{{- default "default" .Values.serviceAccount.name }}
{{- end }}
{{- end }}

{{- define "iris.imageTag" -}}
{{- default .Chart.AppVersion .Values.image.tag }}
{{- end }}

{{- define "iris.image" -}}
{{- if .Values.image.digest }}
{{- printf "%s@%s" .Values.image.repository .Values.image.digest }}
{{- else }}
{{- printf "%s:%s" .Values.image.repository (include "iris.imageTag" .) }}
{{- end }}
{{- end }}

{{/*
Database engine as the server knows it: sqlite | h2 | postgresql. Accepts pgsql and postgres for postgresql.
*/}}
{{- define "iris.db.engine" -}}
{{- $engine := .Values.database.engine | toString | lower | trim }}
{{- if has $engine (list "pgsql" "postgres" "postgresql") }}
{{- "postgresql" }}
{{- else if has $engine (list "sqlite" "h2") }}
{{- $engine }}
{{- else }}
{{- fail (printf "database.engine must be one of sqlite, h2, postgresql (or pgsql / postgres); got %q" .Values.database.engine) }}
{{- end }}
{{- end }}

{{/* "true" when the database lives in the data volume (sqlite, or h2 in file mode). */}}
{{- define "iris.db.fileBased" -}}
{{- $engine := include "iris.db.engine" . }}
{{- if or (eq $engine "sqlite") (and (eq $engine "h2") (ne .Values.database.h2.mode "mem")) }}true{{ end }}
{{- end }}

{{/* "true" when the chart creates a PVC for the data volume. */}}
{{- define "iris.persistence.createClaim" -}}
{{- if and (include "iris.db.fileBased" .) .Values.persistence.enabled (not .Values.persistence.existingClaim) }}true{{ end }}
{{- end }}

{{/* Appends a dict as k=v pairs joined by sep, after prefix (only when there is at least one pair). */}}
{{- define "iris.db.params" -}}
{{- $pairs := list }}
{{- range $k, $v := .params }}
{{- $pairs = append $pairs (printf "%s=%v" $k $v) }}
{{- end }}
{{- if $pairs }}{{ .prefix }}{{ join .sep $pairs }}{{ end }}
{{- end }}

{{/* JDBC URL from database.url, or built from the engine's settings. */}}
{{- define "iris.db.url" -}}
{{- $db := .Values.database }}
{{- $engine := include "iris.db.engine" . }}
{{- if $db.url }}
{{- $db.url }}
{{- else if eq $engine "sqlite" }}
{{- printf "jdbc:sqlite:%s/%s" (trimSuffix "/" $db.dataDir) $db.sqlite.fileName }}
{{- include "iris.db.params" (dict "params" $db.sqlite.params "prefix" "?" "sep" "&") }}
{{- else if eq $engine "h2" }}
{{- if eq $db.h2.mode "mem" }}
{{- printf "jdbc:h2:mem:%s;DB_CLOSE_DELAY=-1" $db.h2.name }}
{{- else }}
{{- printf "jdbc:h2:file:%s/%s" (trimSuffix "/" $db.dataDir) $db.h2.name }}
{{- end }}
{{- include "iris.db.params" (dict "params" $db.h2.params "prefix" ";" "sep" ";") }}
{{- else }}
{{- $pg := $db.postgresql }}
{{- $params := deepCopy (default dict $pg.params) }}
{{- if $pg.sslMode }}{{ $_ := set $params "sslmode" $pg.sslMode }}{{ end }}
{{- if $pg.schema }}{{ $_ := set $params "currentSchema" $pg.schema }}{{ end }}
{{- printf "jdbc:postgresql://%s:%v/%s" $pg.host $pg.port $pg.database }}
{{- include "iris.db.params" (dict "params" $params "prefix" "?" "sep" "&") }}
{{- end }}
{{- end }}

{{/* Name of the Secret holding the database credentials. */}}
{{- define "iris.db.secretName" -}}
{{- default (printf "%s-db" (include "iris.fullname" .)) .Values.database.auth.existingSecret }}
{{- end }}

{{/* "true" when the chart creates the credentials Secret. */}}
{{- define "iris.db.createSecret" -}}
{{- $auth := .Values.database.auth }}
{{- if and (not $auth.existingSecret) (or $auth.username $auth.password) }}true{{ end }}
{{- end }}

{{/* Fails the render on settings that cannot work together. */}}
{{- define "iris.validate" -}}
{{- $engine := include "iris.db.engine" . }}
{{- if and (eq $engine "postgresql") (not .Values.database.url) (not .Values.database.postgresql.host) }}
{{- fail "database.engine=postgresql needs database.postgresql.host (or a full database.url)" }}
{{- end }}
{{- if and (eq $engine "h2") (not (has .Values.database.h2.mode (list "file" "mem"))) }}
{{- fail (printf "database.h2.mode must be file or mem; got %q" .Values.database.h2.mode) }}
{{- end }}
{{- if and (ne $engine "postgresql") (or .Values.autoscaling.enabled (gt (int .Values.replicaCount) 1)) }}
{{- fail (printf "database.engine=%s keeps its data inside a single pod, so replicaCount must be 1 and autoscaling.enabled false. Use database.engine=postgresql to scale out." $engine) }}
{{- end }}
{{- if and .Values.autoscaling.enabled (gt (int .Values.autoscaling.minReplicas) (int .Values.autoscaling.maxReplicas)) }}
{{- fail "autoscaling.minReplicas must not be greater than autoscaling.maxReplicas" }}
{{- end }}
{{- if and .Values.podDisruptionBudget.enabled (not (kindIs "invalid" .Values.podDisruptionBudget.minAvailable)) (ne (toString .Values.podDisruptionBudget.minAvailable) "") (ne (toString .Values.podDisruptionBudget.maxUnavailable) "") }}
{{- fail "podDisruptionBudget: set only one of minAvailable and maxUnavailable" }}
{{- end }}
{{- if and .Values.database.auth.existingSecret (not .Values.database.auth.passwordKey) }}
{{- fail "database.auth.passwordKey is required with database.auth.existingSecret" }}
{{- end }}
{{- end }}
