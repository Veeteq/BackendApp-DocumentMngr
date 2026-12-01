package com.veeteq.documentmngr.exception;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.NativeWebRequest;
import org.zalando.problem.Problem;
import org.zalando.problem.Status;
import org.zalando.problem.spring.web.advice.AdviceTrait;

public interface OptimisticLockingFailureAdviceTrait extends AdviceTrait {

    @ExceptionHandler(OptimisticLockingFailureException.class)
    default ResponseEntity<Problem> handleOptimisticLockingFailure(OptimisticLockingFailureException exception, NativeWebRequest request) {

        var problem = Problem.builder()
                .withTitle(Status.CONFLICT.getReasonPhrase())
                .withStatus(Status.CONFLICT)
                .withDetail("The entity was already modified in another session")
                .build();

        return create(exception, problem, request);
    }
}
