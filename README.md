# quarkstash

`quarkstash` is a Quarkus-based project for building a small Logstash-like event pipeline runtime.

Current status:

- Phase 0 complete: baseline project cleanup
- Phase 1 complete: core domain types and plugin interfaces
- Next target: single in-memory pipeline runner

Implemented so far:

- `Event` model
- pipeline state model
- input / filter / output plugin interfaces
- plugin factory and registry
- baseline system endpoint at `/api/v1/system`

## Architecture Sketch

```text
+---------+     +-------------------+     +-----------+     +----------+
|  Input  | --> |  Pipeline Runner  | --> |  Filters  | --> | Outputs  |
+---------+     +-------------------+     +-----------+     +----------+
      |                    |                      |                |
      |                    v                      v                v
      |              +-----------+         +-----------+    +-------------+
      +------------> |   Event   | <------ | Metadata  |    | Retry / DLQ |
                     +-----------+         +-----------+    +-------------+
```

Planned runtime flow:

```text
HTTP / Polling Input
        ->
Event Creation
        ->
Filter Chain
        ->
Output Fan-out
        ->
Elasticsearch / Stdout / DLQ
```

## Run

Start in dev mode:

```sh
./mvnw quarkus:dev
```

Check baseline status:

```sh
curl http://localhost:8080/api/v1/system
```

Run tests:

```sh
./mvnw test
```

## Packaging

```sh
./mvnw package
```

Run the packaged app:

```sh
java -jar target/quarkus-app/quarkus-run.jar
```
