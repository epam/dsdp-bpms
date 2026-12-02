# ddm-bpm-observation-plugin

## Overview

* Camunda plugin that is used for collecting engine metrics and business-process tracing.

## Usage

This plugin using OpenTelemetry SDK for creating and exporting span data. Specify dependency of
plugin and OpenTelemetry exporter in your service:

```xml
<dependencies>
  ...
  <dependency>
    <groupId>com.epam.digital.data.platform</groupId>
    <artifactId>ddm-bpm-rest</artifactId>
    <version>...</version>
  </dependency>
  <!-- Use this exporter for Zipkin integration-->
  <dependency>
    <groupId>io.opentelemetry</groupId>
    <artifactId>opentelemetry-exporter-zipkin</artifactId>
  </dependency>
  <!-- OR use this exporter for OTLP integration-->
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-opentelemetry</artifactId>
  </dependency>
  ...
</dependencies>
```

### Enabling metric collecting

By default, Engine metrics are disabled. To enable engine metric collecting
define ```bpm.observation.metrics.enabled``` property as ```true```.
Also, it's needed to add ```prometheus``` endpoint
to ```management.endpoints.web.exposure.include```.

### Enabling business-process tracing

By default, business-process tracing is disabled. To enable business-process tracing
define ```bpm.observation.tracing.enabled``` property as ```true```.
Also, it's needed to have already configured tracing in service.
See [WebMvc Server Setup](https://spring.io/blog/2022/10/12/observability-with-spring-boot-3#webmvc-server-setup).

## Plugin configuration properties

| Name                                                     | Description                                                                       | Default Value                                   |
|----------------------------------------------------------|-----------------------------------------------------------------------------------|-------------------------------------------------|
| ```bpm.observation.enabled```                            | Whether to enable whole observation plugin.                                       | ```true```                                      |
| ```bpm.observation.metrics.enabled```                    | Whether to enable engine metrics collecting.                                      | ```false```                                     |
| ```bpm.observation.metrics.included```                   | List of metrics that are needed to be collected.                                  | All available metrics                           |
| ```bpm.observation.tracing.enabled```                    | Whether to enable tracing.                                                        | ```false```                                     |
| ```bpm.observation.tracing.service-name```               | Name of the synthetic service spans will be reported to                           | ```${spring.application.name:camunda-traces}``` |
| ```bpm.observation.tracing.flush-rate```                 | Flush rate of spans reported by this plugin in milliseconds.                      | ```30000```                                     |
| ```bpm.observation.tracing.engine.enabled```             | Whether to enable engine business-process tracing.                                | ```true```                                      |
| ```bpm.observation.tracing.engine.included-activities``` | List of activities that are needed to be added to current business-process trace. | All available activities                        |

## Test execution

* Tests could be run via maven command:
   * `mvn verify` OR using appropriate functions of your IDE.

## License

The ddm-bpm-rest is Open Source software released under
the [Apache 2.0 license](https://www.apache.org/licenses/LICENSE-2.0).