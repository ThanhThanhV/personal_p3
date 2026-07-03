package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.RunFormulaTestRequest;
import com.xdp.condition.sdk.dto.RunFormulaTestResponse;
import com.xdp.condition.sdk.dto.FormulaEvalResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FormulaRunTestService {

    private final FormulaExpressionEngine engine;

    public RunFormulaTestResponse runTest(RunFormulaTestRequest request) {
        FormulaEvalResult eval = engine.evaluate(
                request.getExpression(),
                request.getVariables(),
                request.getSampleValues()
        );

        RunFormulaTestResponse response = new RunFormulaTestResponse();
        response.setValid(eval.isValid());
        response.setExpression(request.getExpression() == null ? "" : request.getExpression().trim());
        response.setDetectedVariables(eval.getDetectedVariables());
        response.setExpressionNormalized(eval.getExpressionNormalized());
        response.setResolvedValues(eval.getResolvedValues());
        response.setPreviewResult(eval.getResult());
        response.setErrors(eval.getErrors());
        return response;
    }
}
