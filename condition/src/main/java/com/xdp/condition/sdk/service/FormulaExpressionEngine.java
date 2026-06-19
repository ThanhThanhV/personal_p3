package com.xdp.condition.sdk.service;

import com.xdp.calculator.EvaluationException;
import com.xdp.calculator.Expression;
import com.xdp.calculator.parser.ParseException;
import com.xdp.condition.sdk.dto.FormulaEvalResult;
import com.xdp.condition.sdk.dto.RunFormulaTestRequest;
import com.xdp.condition.sdk.dto.RunFormulaTestResponse.FormulaError;
import com.xdp.condition.sdk.utils.ConditionConstants;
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
    // Bare identifier: chữ cái KHÔNG đứng sau '{' và KHÔNG đứng trước '(' — tức là không phải biến cũng không phải hàm
    private static final Pattern BARE_IDENT_PATTERN = Pattern.compile("(?<!\\{)\\b([A-Za-z_]\\w*)\\b(?!\\s*[\\(\\}])");
    // Hai token liền kề không có toán tử: }{  }(  )\{  số{ hoặc }số
    private static final Pattern ADJACENT_TOKEN_PATTERN = Pattern.compile("\\}\\s*\\{|\\}\\s*\\(|\\)\\s*\\{|\\d\\s*\\{|\\}\\s*\\d");

    /**
     * Chuyển đổi các lời gọi dạng prefix AND(...)/OR(...) thành dạng infix &&/|| trước khi đưa vào calculator.
     * Xử lý được lồng nhau (nesting) ở bất kỳ độ sâu nào. Không phân biệt hoa thường đối với từ khóa AND/OR.
     */
    static String preprocessLogicalFunctions(String expr) {
        if (expr == null) return null;

        StringBuilder result = new StringBuilder();
        int i = 0;
        int len = expr.length();

        while (i < len) {
            // Thử khớp AND( hoặc OR( tại vị trí hiện tại (không phân biệt hoa thường)
            String operator = null;
            int keywordLen = 0;

            if (i + 4 <= len && expr.substring(i, i + 4).equalsIgnoreCase("AND(")) {
                operator = "&&";
                keywordLen = 4;
            } else if (i + 3 <= len && expr.substring(i, i + 3).equalsIgnoreCase("OR(")) {
                operator = "||";
                keywordLen = 3;
            }

            if (operator != null) {
                // Tìm dấu ')' đóng tương ứng, bắt đầu tính từ sau dấu '('
                int start = i + keywordLen; // vị trí ngay sau '('
                int depth = 1;
                int j = start;
                while (j < len && depth > 0) {
                    char c = expr.charAt(j);
                    if (c == '(') depth++;
                    else if (c == ')') depth--;
                    j++;
                }
                // j hiện đang trỏ tới ký tự ngay sau dấu ')' tương ứng
                String inner = expr.substring(start, j - 1);

                // Tách phần nội dung bên trong thành các tham số tại các dấu phẩy ở depth 0
                List<String> args = splitAtDepthZero(inner);

                // Đệ quy xử lý từng tham số
                result.append('(');
                for (int k = 0; k < args.size(); k++) {
                    if (k > 0) result.append(operator);
                    result.append('(').append(preprocessLogicalFunctions(args.get(k).trim())).append(')');
                }
                result.append(')');
                i = j;
            } else {
                result.append(expr.charAt(i));
                i++;
            }
        }

        return result.toString();
    }

    private static List<String> splitAtDepthZero(String s) {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        int start = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '(') depth++;
            else if (c == ')') depth--;
            else if (c == ',' && depth == 0) {
                parts.add(s.substring(start, i));
                start = i + 1;
            }
        }
        parts.add(s.substring(start));
        return parts;
    }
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
        // Bước 1a: Chuẩn hóa {{varCode}} → {varCode} (double braces do FE gửi nhầm)
        trimmed = trimmed.replaceAll("\\{\\{(\\w+)\\}\\}", "{$1}");
        result.setExpression(trimmed);

        // Bước 1b: Chuyển đổi AND(...)/OR(...) prefix → infix &&/|| trước khi xử lý tiếp
        String preprocessed = preprocessLogicalFunctions(trimmed);

        // Bước 2: Trích xuất các token {varCode} — theo thứ tự xuất hiện đầu tiên, đã loại bỏ trùng lặp
        // Map varCode → {start, end} của lần xuất hiện đầu tiên để báo cáo vị trí lỗi
        Map<String, int[]> tokenPositions = new LinkedHashMap<>();
        Matcher varMatcher = VAR_PATTERN.matcher(preprocessed);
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
        // Chạy trên preprocessed để AND/OR đã được biến đổi thành &&/|| không bị flag nhầm
        Matcher funcMatcher = FUNC_PATTERN.matcher(preprocessed);
        while (funcMatcher.find()) {
            String funcName = funcMatcher.group(1);
            if (!SUPPORTED_FUNCTIONS.contains(funcName.toUpperCase(Locale.ROOT))) {
                errors.add(new FormulaError(
                        "UNSUPPORTED_FUNCTION",
                        "Hàm '" + funcName + "' không được hỗ trợ. Các hàm hỗ trợ: SUM, AVG, ROUND, MAX, MIN, IF, AND, OR",
                        funcName, funcMatcher.start(1), funcMatcher.end(1)));
            }
        }

        // Bước 4a: Thu thập lỗi MISSING_OPERATOR — hai token liền kề không có toán tử giữa
        Matcher adjMatcher = ADJACENT_TOKEN_PATTERN.matcher(trimmed);
        while (adjMatcher.find()) {
            errors.add(new FormulaError(
                    "MISSING_OPERATOR",
                    "Thiếu toán tử giữa các token tại vị trí " + adjMatcher.start(),
                    adjMatcher.group().trim(), adjMatcher.start(), adjMatcher.end()));
        }

        // Bước 4b: Thu thập lỗi UNKNOWN_TOKEN — bare identifier không phải biến, không phải hàm
        Matcher bareIdentMatcher = BARE_IDENT_PATTERN.matcher(preprocessed);
        while (bareIdentMatcher.find()) {
            String token = bareIdentMatcher.group(1);
            errors.add(new FormulaError(
                    "UNKNOWN_TOKEN",
                    "Token '" + token + "' không hợp lệ trong biểu thức. Biến phải dùng cú pháp {" + token + "}",
                    token, bareIdentMatcher.start(1), bareIdentMatcher.end(1)));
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
        String normalizedExpr = preprocessed;

        for (String varCode : detectedVariables) {
            BigDecimal value;
            RunFormulaTestRequest.VariableSpec spec = specMap.get(varCode);

            if (ConditionConstants.VariableType.CONSTANT.name().equals(spec.getVariableType())) {
                // Biến hằng tự resolve từ constantValue — không phụ thuộc giá trị mẫu, áp dụng cả khi chỉ kiểm tra cú pháp
                String constantVal = spec.getConstantValue();
                if (constantVal == null || constantVal.isBlank()) {
                    errors.add(new FormulaError("INVALID_CONSTANT_VALUE",
                            "Biến hằng '{" + varCode + "}' chưa có giá trị", varCode));
                    continue;
                }
                try {
                    value = new BigDecimal(constantVal.trim());
                } catch (NumberFormatException e) {
                    errors.add(new FormulaError("INVALID_CONSTANT_VALUE",
                            "Giá trị hằng của biến '{" + varCode + "}' không hợp lệ: '" + constantVal + "'",
                            varCode));
                    continue;
                }
            } else if (!hasSampleValues) {
                // Chế độ kiểm tra cú pháp: DATA_SOURCE dùng giá trị giữ chỗ để engine có thể parse biểu thức
                value = BigDecimal.ONE;
            } else if (inputValues.containsKey(varCode)) {
                // DATA_SOURCE: dùng giá trị mẫu do người dùng cung cấp
                value = inputValues.get(varCode);
            } else {
                // DATA_SOURCE: không truy vấn nguồn dữ liệu khi test → yêu cầu giá trị mẫu
                errors.add(new FormulaError("VARIABLE_VALUE_MISSING",
                        "Biến '{" + varCode + "}' yêu cầu nhập giá trị mẫu", varCode));
                continue;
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