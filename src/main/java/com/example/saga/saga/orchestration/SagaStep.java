package com.example.saga.saga.orchestration;

/**
 * 사가의 각 단계를 나타내는 인터페이스
 *
 * Orchestration 패턴에서 각 스텝은:
 * 1. execute(): 정방향 트랜잭션 실행
 * 2. compensate(): 보상 트랜잭션 실행 (롤백)
 */
public interface SagaStep<T> {

    /**
     * 정방향 트랜잭션 실행
     * @param context 사가 컨텍스트 (데이터 공유용)
     */
    void execute(T context);

    /**
     * 보상 트랜잭션 실행 (롤백)
     * @param context 사가 컨텍스트
     */
    void compensate(T context);

    /**
     * 스텝 이름 반환 (로깅용)
     */
    String getName();
}