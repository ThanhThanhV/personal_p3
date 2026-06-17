package com.xdp.condition.sdk.service;

import com.xdp.calculator.EvaluationException;
import com.xdp.calculator.Expression;
import com.xdp.calculator.parser.ParseException;
import com.xdp.condition.sdk.dto.FormulaEvalResult;
import com.xdp.condition.sdk.dto.RunFormulaTestRequest;
import com.xdp.condition.sdk.dto.RunFormulaTestResponse.FormulaError;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class FormulaExpressionEngine {

    private static final Set<String> SUPPORTED_FUNCTIONS =
            Set.of("SUM", "AVG", "ROUND", "MAX", "MIN", "IF", "AND", "OR");

    private static final Pattern VAR_PATTERN = Pattern.compile("\\{(\\w+)\\}");
    private static final Pattern FUNC_PATTERN = Pattern.compile("([A-Za-z_]\\w*)\\s*\\(");

    public FormulaEvalResult evaluate(
            String expression,
            List<RunFormulaTestRequest.VariableSpec> variables,
            Map<String, BigDecimal> inputValues
    ) {
        FormulaEvalResult result = new FormulaEvalResult();
        List<FormulaError> errors = new ArrayList<>();

        // Bước 1: Cắt khoảng trắng + kiểm tra rỗng
        String trimmed = (expression == null) ? "" : expression.trim();
        if (trimmed.isBlank()) {
            result.setValid(false);
            result.setErrors(List.of(new FormulaError(
                    "EXPRESSION_EMPTY", "Công thức không được để trống", null)));
            return result;
        }

        // Bước 2: Trích xuất các token {varCode} — theo thứ tự xuất hiện đầu tiên, đã loại bỏ trùng lặp
        // Map varCode → {start, end} của lần xuất hiện đầu tiên để báo cáo vị trí lỗi
        Map<String, int[]> tokenPositions = new LinkedHashMap<>();
        Matcher varMatcher = VAR_PATTERN.matcher(trimmed);
        while (varMatcher.find()) {
            tokenPositions.putIfAbsent(varMatcher.group(1), new int[]{varMatcher.start(), varMatcher.end()});
        }
        List<String> detectedVariables = new ArrayList<>(tokenPositions.keySet());

        // Xây dựng bảng tra cứu thông tin biến (variable spec)
        Map<String, RunFormulaTestRequest.VariableSpec> specMap = new LinkedHashMap<>();
        if (variables != null) {
            for (RunFormulaTestRequest.VariableSpec spec : variables) {
                if (spec.getVariableCode() != null) {
                    specMap.put(spec.getVariableCode(), spec);
                }
            }
        }

        // Bước 3: Thu thập lỗi UNKNOWN_VARIABLE
        for (String varCode : detectedVariables) {
            if (!specMap.containsKey(varCode)) {
                int[] pos = tokenPositions.get(varCode);
                errors.add(new FormulaError(
                        "UNKNOWN_VARIABLE",
                        "Biến '{" + varCode + "}' không tồn tại trong danh sách biến của công thức",
                        varCode, pos[0], pos[1]));
            }
        }

        // Bước 4: Thu thập lỗi UNSUPPORTED_FUNCTION
        // VAR_PATTERN đã xử lý {varCode} — FUNC_PATTERN chỉ khớp với IDENTIFIER( thuần
        Matcher funcMatcher = FUNC_PATTERN.matcher(trimmed);
        while (funcMatcher.find()) {
            String funcName = funcMatcher.group(1);
            if (!SUPPORTED_FUNCTIONS.contains(funcName.toUpperCase(Locale.ROOT))) {
                errors.add(new FormulaError(
                        "UNSUPPORTED_FUNCTION",
                        "Hàm '" + funcName + "' không được hỗ trợ. Các hàm hỗ trợ: SUM, AVG, ROUND, MAX, MIN, IF, AND, OR",
                        funcName, funcMatcher.start(1), funcMatcher.end(1)));
            }
        }

        // Bước 5: Trả về tất cả lỗi tĩnh trước khi thực hiện phân giải (resolution)
        if (!errors.isEmpty()) {
            result.setValid(false);
            result.setDetectedVariables(detectedVariables);
            result.setErrors(errors);
            return result;
        }

        // Bước 6: null = người dùng không gửi sampleValues (chỉ kiểm tra cú pháp); {} = có gửi nhưng không có biến nào
        boolean hasSampleValues = inputValues != null;

        // Bước 7: Phân giải giá trị của từng biến
        Map<String, BigDecimal> resolvedValues = new LinkedHashMap<>();
        String normalizedExpr = trimmed;

        for (String varCode : detectedVariables) {
            BigDecimal value;

            if (!hasSampleValues) {
                // Chế độ kiểm tra cú pháp: dùng giá trị giữ chỗ để engine có thể parse biểu thức
                value = BigDecimal.ONE;
            } else if (inputValues.containsKey(varCode)) {
                value = inputValues.get(varCode);
            } else {
                RunFormulaTestRequest.VariableSpec spec = specMap.get(varCode);
                String strategy = spec.getMissingStrategy();

                if ("DEFAULT".equals(strategy)) {
                    String defaultVal = spec.getDefaultValue();
                    if (defaultVal == null) {
                        errors.add(new FormulaError("VARIABLE_VALUE_MISSING",
                                "Biến '{" + varCode + "}' yêu cầu nhập giá trị mẫu", varCode));
                        continue;
                    }
                    try {
                        value = new BigDecimal(defaultVal.trim());
                    } catch (NumberFormatException e) {
                        errors.add(new FormulaError("INVALID_DEFAULT_VALUE",
                                "Giá trị mặc định của biến '{" + varCode + "}' không hợp lệ: '" + defaultVal + "'",
                                varCode));
                        continue;
                    }
                } else if ("SKIP".equals(strategy)) {
                    value = BigDecimal.ZERO;
                } else {
                    // ERROR hoặc null → yêu cầu phải có giá trị mẫu
                    errors.add(new FormulaError("VARIABLE_VALUE_MISSING",
                            "Biến '{" + varCode + "}' yêu cầu nhập giá trị mẫu", varCode));
                    continue;
                }
            }

            resolvedValues.put(varCode, value);
            normalizedExpr = normalizedExpr.replaceAll(
                    Pattern.quote("{" + varCode + "}"), value.toPlainString());
        }

        // Bước 8: Trả về nếu có lỗi trong quá trình phân giải
        if (!errors.isEmpty()) {
            result.setValid(false);
            result.setDetectedVariables(detectedVariables);
            result.setErrors(errors);
            return result;
        }

        result.setDetectedVariables(detectedVariables);
        result.setExpressionNormalized(normalizedExpr);

        // Bước 10: Parse / kiểm tra cú pháp
        try {
            new Expression(normalizedExpr).validate();
        } catch (ParseException e) {
            result.setValid(false);
            result.setErrors(List.of(new FormulaError(
                    "FORMULA_PARSE_ERROR",
                    "Lỗi cú pháp: " + e.getMessage(),
                    e.getTokenString(), e.getStartPosition(), e.getEndPosition())));
            return result;
        }

        // Bước 11: Luồng chỉ kiểm tra cú pháp — không có giá trị mẫu được cung cấp
        if (!hasSampleValues) {
            result.setValid(true);
            return result;
        }

        // Bước 12: Tính toán (evaluate)
        try {
            BigDecimal evalResult = new Expression(normalizedExpr).evaluate().getNumberValue();
            result.setValid(true);
            result.setResolvedValues(resolvedValues);
            result.setResult(evalResult);
        } catch (EvaluationException | ParseException e) {
            result.setValid(false);
            result.setErrors(List.of(new FormulaError(
                    "FORMULA_EVAL_ERROR",
                    "Lỗi tính toán: " + e.getMessage(),
                    null)));
        }

        return result;
    }
}