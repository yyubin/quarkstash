# Quarkstash Implementation Roadmap

## Goal

이 문서는 Quarkstash를 "작은 Logstash" 수준의 MVP부터 운영 가능한 초기 버전까지 단계적으로 구현하기 위한 실행 계획이다.

핵심 목표는 아래 세 가지다.

- `Input -> Filter -> Output` 파이프라인 엔진을 먼저 완성한다.
- 설정 기반으로 파이프라인을 조립할 수 있게 만든다.
- Elasticsearch 적재, 재시도, 관측성을 포함해 실제로 돌릴 수 있는 형태까지 가져간다.

비목표는 아래와 같다.

- Logstash의 모든 플러그인 생태계를 복제하지 않는다.
- 분산 실행, 클러스터링, 멀티노드 스케줄링은 초기 범위에서 제외한다.
- 고급 DSL, hot reload, persistent queue는 후순위로 둔다.

## Product Direction

초기 제품 형태는 "단일 프로세스 기반 이벤트 파이프라인 엔진"으로 정의한다.

구성은 다음 네 축으로 나눈다.

1. `Data Plane`
   - Event 처리
   - Filter chain 실행
   - Output 전송
2. `Control Plane`
   - Pipeline 등록/시작/중지
   - 상태 조회
   - 설정 로딩
3. `Plugin System`
   - Input / Filter / Output 확장
4. `Observability`
   - Metrics
   - Health
   - Logging
   - DLQ

## Recommended Build Order

구현은 아래 순서를 유지하는 것이 좋다.

1. 도메인 모델과 인터페이스를 먼저 고정한다.
2. 단일 파이프라인 실행기를 만든다.
3. 가장 단순한 input/output으로 end-to-end를 통과시킨다.
4. 설정 기반 파이프라인 조립을 붙인다.
5. 필터와 Elasticsearch output을 확장한다.
6. 실패 처리, 재시도, 메트릭을 붙인다.
7. 마지막으로 운영 API와 문서를 보강한다.

이 순서를 추천하는 이유는 파이프라인 코어가 안정되기 전에는 플러그인을 늘리는 것이 오히려 재작업을 크게 만들기 때문이다.

## Phase Plan

### Phase 0. Baseline 정리

목표:
- 현재 Quarkus 프로젝트를 Quarkstash 구조로 전환할 준비를 끝낸다.

해야 할 일:
- 샘플 `Greeting*` 코드 제거 또는 격리
- 패키지 구조 정리
- `application.yml` 기본 설정 정리
- 로깅, 기본 프로파일(local/test) 정리

권장 패키지 구조:

```text
io.yyubin.quarkstash
  .api
  .config
  .event
  .pipeline
  .plugin
  .plugin.input
  .plugin.filter
  .plugin.output
  .runtime
  .metrics
  .support
```

산출물:
- 기본 패키지 구조
- 샘플 코드 제거된 컴파일 가능한 상태

완료 기준:
- `./mvnw test` 통과
- 더 이상 Greeting 예제가 메인 흐름에 남아 있지 않음

### Phase 1. Core Domain 고정

목표:
- Event 모델과 플러그인 인터페이스를 고정한다.

해야 할 일:
- `Event` 모델 정의
- `InputPlugin`, `FilterPlugin`, `OutputPlugin` 정의
- pipeline 상태 모델 정의
- plugin factory / registry의 최소 인터페이스 정의

권장 모델:

```java
public record Event(
    String id,
    Instant timestamp,
    Map<String, Object> fields,
    Map<String, Object> metadata,
    List<String> tags
) {}
```

인터페이스 초안:

```java
public interface InputPlugin {
    Multi<Event> stream();
}

public interface FilterPlugin {
    List<Event> apply(Event event);
}

public interface OutputPlugin {
    Uni<Void> write(Event event);
}
```

설계 원칙:
- Input은 Event를 만들기만 한다.
- Filter는 Event를 수정, 분기, drop 한다.
- Output은 전달과 실패 처리를 맡는다.
- 이벤트 내부 필드와 운영용 메타데이터를 분리한다.

산출물:
- 코어 인터페이스
- 도메인 단위 테스트

완료 기준:
- 코어 타입이 더 이상 자주 바뀌지 않는 수준까지 정리됨

### Phase 2. Single Pipeline Runner 구현

목표:
- 메모리 상에서 하나의 파이프라인을 실행할 수 있게 만든다.

해야 할 일:
- `PipelineDefinition` 모델 정의
- `Pipeline` 또는 `PipelineRunner` 구현
- filter chain 순차 실행
- output fan-out 처리
- 기본 에러 처리 정책 정의

권장 실행 흐름:

1. Input이 `Event` 발행
2. 각 Filter가 순서대로 실행
3. 결과 Event 목록을 다음 Filter로 넘김
4. 최종 Event를 모든 Output으로 전달

핵심 구현 포인트:
- drop은 빈 리스트 반환으로 처리
- split은 다건 반환으로 처리
- output은 비동기 인터페이스를 유지
- pipeline lifecycle 상태를 유지

산출물:
- `InMemoryPipelineRunner`
- 단일 파이프라인 실행 테스트

완료 기준:
- mock input/filter/output으로 end-to-end 테스트 가능

### Phase 3. 첫 번째 End-to-End 경로 구축

목표:
- 실제 요청을 받아 처리하는 최소 동작 경로를 만든다.

우선 구현할 플러그인:
- `HttpInput`
- `StdoutOutput`
- `PassThroughFilter`
- `DropFilter`

해야 할 일:
- HTTP endpoint로 이벤트 수신
- request body를 Event로 변환
- 단일 파이프라인에 주입
- stdout 또는 애플리케이션 로그로 결과 출력

추천 이유:
- 디버깅이 쉽다
- 외부 인프라 의존성이 거의 없다
- pipeline 코어 검증에 가장 빠르다

산출물:
- `/ingest/{pipelineId}` 형태의 수집 API
- manual smoke test 시나리오

완료 기준:
- HTTP 요청 하나를 보내서 output까지 확인 가능

### Phase 4. 설정 기반 Pipeline 조립

목표:
- 코드 수정 없이 YAML로 파이프라인을 정의할 수 있게 만든다.

해야 할 일:
- `pipelines.yml` 또는 `application.yml` 하위에 pipeline 설정 추가
- 설정 DTO 정의
- plugin registry 구현
- `type` 기반 plugin 생성 로직 구현

예시 구조:

```yaml
quarkstash:
  pipelines:
    - id: access-log
      inputs:
        - type: http
          path: /ingest/access
      filters:
        - type: json
          source: message
      outputs:
        - type: stdout
```

설계 포인트:
- 설정 검증 실패는 startup fail로 처리
- 잘못된 plugin type은 즉시 예외 처리
- 플러그인별 설정은 최소 DTO 또는 `Map<String, Object>` 중 하나로 시작

권장 선택:
- 초반에는 `Map<String, Object>` 기반으로 빠르게 간다.
- 특정 플러그인이 안정화되면 강타입 설정 클래스로 바꾼다.

산출물:
- YAML 기반 pipeline bootstrap
- startup 시 pipeline 생성 로직

완료 기준:
- 새 파이프라인 추가 시 Java 코드 수정이 필요 없음

### Phase 5. 유의미한 Filter 추가

목표:
- Logstash 느낌이 나는 실용적인 필터들을 확보한다.

우선순위:
1. `JsonParseFilter`
2. `MutateFilter`
3. `DateParseFilter`
4. `RegexExtractFilter`
5. `DropFilter`

각 필터가 지원하면 좋은 기능:

`JsonParseFilter`
- source field 지정
- target field 지정
- parse 실패 시 tag 추가

`MutateFilter`
- rename
- remove
- copy
- convert
- addField

`DateParseFilter`
- 입력 필드 지정
- 포맷 지정
- 타임존 지정
- 실패 시 tag 추가

`RegexExtractFilter`
- source field 지정
- pattern 지정
- capture group을 필드에 매핑

산출물:
- 필터 구현체와 단위 테스트

완료 기준:
- JSON 로그 1종류 이상을 파싱하고 필드 정규화 가능

### Phase 6. Elasticsearch Output 고도화

목표:
- 실제 적재 가능한 output을 구현한다.

해야 할 일:
- `ElasticsearchOutput` 구현
- index 이름 템플릿 지원
- bulk flush 지원
- flush interval / batch size 설정 지원
- 실패 재시도 정책 추가

초기엔 꼭 필요한 기능만 넣는다.

필수:
- document index
- batch flush
- 실패 로깅
- retry with backoff

후순위:
- upsert
- scripted update
- ILM 연동
- dynamic template 제어

내부 구조 권장:

```text
OutputPlugin.write(event)
  -> Buffer enqueue
  -> Batch builder
  -> Bulk request flush
  -> Partial failure retry
```

산출물:
- Elasticsearch 적재 output
- 로컬 ES 대상으로 한 통합 테스트 또는 수동 검증 절차

완료 기준:
- 이벤트가 지정 인덱스로 batch 적재됨

### Phase 7. Failure Handling / DLQ / Retry

목표:
- 운영 중 데이터 유실을 줄이는 구조를 넣는다.

해야 할 일:
- filter 실패 tag 정책 정의
- output 실패 retry 정책 정의
- DLQ 저장소 구현
- retry 횟수와 실패 사유 metadata 저장

권장 정책:
- filter 실패: event drop 대신 tag 추가를 기본값으로 둔다
- output 실패: 재시도 후 DLQ로 이동
- DLQ는 초기에 파일 또는 별도 Elasticsearch index로 구현

metadata 예시:

```json
{
  "pipelineId": "access-log",
  "retryCount": 3,
  "failureStage": "output.elasticsearch",
  "failureReason": "mapper_parsing_exception"
}
```

산출물:
- DLQ writer
- retry/backoff policy
- 실패 이벤트 추적 정보

완료 기준:
- output 실패 상황에서 이벤트 손실 없이 기록 경로가 존재함

### Phase 8. 운영 API와 관측성

목표:
- 실제 운영자가 상태를 파악할 수 있게 만든다.

필수 메트릭:
- input 수신 건수
- filter 실패 건수
- output 성공/실패 건수
- pipeline별 throughput
- pipeline별 processing latency
- retry 횟수
- DLQ 적재 건수

필수 API:
- `GET /pipelines`
- `GET /pipelines/{id}`
- `POST /pipelines/{id}/start`
- `POST /pipelines/{id}/stop`
- `GET /pipelines/{id}/metrics`

추가 고려:
- Quarkus health check 연동
- pipeline 상태별 health 반영

산출물:
- 운영용 REST API
- Micrometer metrics export

완료 기준:
- 파이프라인 상태와 실패 현황을 외부에서 조회 가능

### Phase 9. 안정화와 문서화

목표:
- 이후 기능 추가가 쉬운 상태로 정리한다.

해야 할 일:
- plugin 개발 가이드 작성
- pipeline 설정 예시 정리
- 로컬 개발 실행 문서 작성
- 장애 대응 가이드 초안 작성
- 테스트 전략 문서화

산출물:
- README 보강
- 운영/개발 문서

완료 기준:
- 다른 개발자가 새 플러그인을 추가할 수 있는 수준의 문서가 있음

## Directory and Class Suggestions

추천 클래스 구성은 아래와 같다.

```text
event/
  Event.java
  EventFactory.java

pipeline/
  PipelineDefinition.java
  PipelineState.java
  PipelineRunner.java
  DefaultPipelineRunner.java

plugin/
  PluginFactory.java
  PluginRegistry.java

plugin/input/
  InputPlugin.java
  HttpInputPlugin.java

plugin/filter/
  FilterPlugin.java
  JsonParseFilterPlugin.java
  MutateFilterPlugin.java
  DropFilterPlugin.java

plugin/output/
  OutputPlugin.java
  StdoutOutputPlugin.java
  ElasticsearchOutputPlugin.java

runtime/
  PipelineManager.java
  PipelineBootstrap.java

api/
  IngestResource.java
  PipelineAdminResource.java
```

## Testing Strategy

테스트는 아래 순서로 쌓는 것이 좋다.

1. 단위 테스트
   - Event 변환
   - 각 Filter 동작
   - Plugin config validation
2. 통합 테스트
   - pipeline runner end-to-end
   - YAML bootstrap
   - REST ingest -> output 흐름
3. 운영 검증
   - Elasticsearch bulk flush
   - retry / DLQ 동작

초기 테스트 우선순위:
- filter의 입력/출력 보장
- pipeline에서 drop/split이 깨지지 않는지
- output 실패 시 전체 pipeline이 비정상 종료되지 않는지

## Suggested Milestones

### Milestone 1

범위:
- Phase 0 ~ Phase 3

결과:
- HTTP로 이벤트를 받아 stdout까지 흘릴 수 있음

### Milestone 2

범위:
- Phase 4 ~ Phase 5

결과:
- YAML로 파이프라인 정의 가능
- JSON 로그 파싱 및 필드 가공 가능

### Milestone 3

범위:
- Phase 6 ~ Phase 8

결과:
- Elasticsearch 적재
- retry / DLQ
- metrics / admin API

## Risks and Countermeasures

리스크 1. Filter 인터페이스가 너무 빨리 복잡해질 수 있음
- 대응: 초반엔 `List<Event>` 반환 하나로 통일하고, 고급 컨텍스트 객체는 나중에 추가

리스크 2. Elasticsearch output이 코어를 오염시킬 수 있음
- 대응: batch/retry는 output 구현 내부로 숨기고, core 인터페이스는 단순하게 유지

리스크 3. 설정 구조가 과도하게 동적이면 검증이 어려움
- 대응: 초반엔 빠르게 `Map` 기반으로 가되, 안정화되는 플러그인부터 강타입 설정으로 전환

리스크 4. 운영 실패 처리 없이 개발을 진행하면 나중에 구조 변경이 커짐
- 대응: retry count, failure stage, tags, DLQ 개념은 초반부터 Event metadata에 반영

## Immediate Next Actions

바로 시작한다면 아래 순서가 가장 좋다.

1. Greeting 예제 제거
2. `event`, `pipeline`, `plugin` 패키지 생성
3. `Event`, `InputPlugin`, `FilterPlugin`, `OutputPlugin` 인터페이스 추가
4. `DefaultPipelineRunner` 초안 작성
5. `HttpInput + StdoutOutput + DropFilter`로 첫 end-to-end 구현
6. 해당 흐름을 검증하는 테스트 작성

## Definition of Done for MVP

아래 조건을 만족하면 MVP로 본다.

- YAML 설정으로 pipeline 정의 가능
- HTTP input으로 이벤트 수집 가능
- 최소 3개 이상의 filter 사용 가능
- stdout / Elasticsearch output 지원
- 실패 retry 및 DLQ 존재
- pipeline 상태 조회 API 존재
- 기본 메트릭 노출 가능
- 로컬 개발자가 문서만 보고 실행 가능
