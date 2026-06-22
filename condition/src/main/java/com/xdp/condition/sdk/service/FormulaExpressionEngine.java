package com.xdp.condition.sdk.service;

import com.xdp.calculator.EvaluationException;
import com.xdp.calculator.Expression;
import com.xdp.calculator.parser.ParseException;
import com.xdp.condition.sdk.dto.FormulaEvalResult;
import com.xdp.condition.sdk.dto.RunFormulaTestRequest.VariableSpec;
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

    private static final Pattern DOUBLE_BRACE_PATTERN = Pattern.compile("\\{\\{(\\w+)\\}\\}");
    private static final Pattern VAR_PATTERN = Pattern.compile("\\{(\\w+)\\}");
    private static final Pattern FUNC_PATTERN = Pattern.compile("([A-Za-z_]\\w*)\\s*\\(");
    // Bare identifier: chữ cái KHÔNG đứng sau '{' và KHÔNG đứng trước '(' — tức là không phải biến cũng không phải hàm
    private static final Pattern BARE_IDENT_PATTERN = Pattern.compile("(?<!\\{)\\b([A-Za-z_]\\w*)\\b(?!\\s*[\\(\\}])");
    // Hai token liền kề không có toán tử: }{  }(  )\{  số{ hoặc }số
    private static final Pattern ADJACENT_TOKEN_PATTERN = Pattern.compile("\\}\\s*\\{|\\}\\s*\\(|\\)\\s*\\{|\\d\\s*\\{|\\}\\s*\\d");
    // Ký tự chữ (hoặc '_') đứng liền ngay sau ký tự số — số không hợp lệ như 100fsd, 5x
    private static final Pattern NUMBER_LETTER_PATTERN = Pattern.compile("\\d[A-Za-z_]");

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

    /** Chuẩn hóa {{varCode}} → {varCode} (double braces do FE gửi nhầm). */
    private static String normalizeDoubleBraces(String expr) {
        return DOUBLE_BRACE_PATTERN.matcher(expr).replaceAll("{$1}");
    }

    /**
     * Trích xuất danh sách biến {@code {varCode}} xuất hiện trong expression — dedupe, giữ thứ tự xuất hiện đầu tiên.
     * Dùng bởi luồng tính FORMULA để biết biến nào thực sự được dùng (chỉ fetch dữ liệu cho các biến này).
     */
    public List<String> detectVariableCodes(String expression) {
        if (expression == null) {
            return List.of();
        }
        // Chuẩn hóa giống evaluate() để khớp cùng tập biến
        return new ArrayList<>(extractTokenPositions(normalizeDoubleBraces(expression.trim())).keySet());
    }

    /**
     * Orchestrator: chuẩn hóa → phát hiện lỗi tĩnh → phân giải biến → parse → tính toán.
     * Mỗi bước được tách thành hàm riêng để đảm bảo Single Responsibility.
     */
    public FormulaEvalResult evaluate(
            String expression,
            List<VariableSpec> variables,
            Map<String, BigDecimal> inputValues
    ) {
        FormulaEvalResult result = new FormulaEvalResult();

        // Bước 1: Cắt khoảng trắng + kiểm tra rỗng
        String trimmed = (expression == null) ? "" : expression.trim();
        if (trimmed.isBlank()) {
            return invalid(result, List.of(new FormulaError(
                    "EXPRESSION_EMPTY", "Công thức không được để trống", null)));
        }

        // Bước 2: Chuẩn hóa {{var}}→{var} + chuyển AND/OR prefix → infix &&/||
        trimmed = normalizeDoubleBraces(trimmed);
        result.setExpression(trimmed);
        String preprocessed = preprocessLogicalFunctions(trimmed);

        // Bước 3: Trích token biến (kèm vị trí) + bảng tra cứu spec
        Map<String, int[]> tokenPositions = extractTokenPositions(preprocessed);
        List<String> detectedVariables = new ArrayList<>(tokenPositions.keySet());
        Map<String, VariableSpec> specMap = buildSpecMap(variables);

        // Bước 4: Lỗi tĩnh (unknown variable / unsupported function / missing operator / unknown token)
        List<FormulaError> staticErrors = collectStaticErrors(trimmed, preprocessed, detectedVariables, tokenPositions, specMap);
        if (!staticErrors.isEmpty()) {
            result.setDetectedVariables(detectedVariables);
            return invalid(result, staticErrors);
        }

        // Bước 5: Phân giải giá trị từng biến (null inputValues = chỉ kiểm tra cú pháp)
        boolean hasSampleValues = inputValues != null;
        ResolutionResult resolution = resolveVariables(detectedVariables, specMap, inputValues, hasSampleValues, preprocessed);
        if (!resolution.errors().isEmpty()) {
            result.setDetectedVariables(detectedVariables);
            return invalid(result, resolution.errors());
        }

        result.setDetectedVariables(detectedVariables);
        result.setExpressionNormalized(resolution.normalizedExpr());

        // Bước 6: Parse / kiểm tra cú pháp
        FormulaError parseError = validateSyntax(resolution.normalizedExpr());
        if (parseError != null) {
            return invalid(result, List.of(parseError));
        }

        // Bước 7: Luồng chỉ kiểm tra cú pháp — không có giá trị mẫu
        if (!hasSampleValues) {
            result.setValid(true);
            return result;
        }

        // Bước 8: Tính toán
        computeResult(result, resolution.normalizedExpr(), resolution.resolvedValues());
        return result;
    }

    // ─────────────────────────────────────────────────────
    // Helpers — mỗi hàm một trách nhiệm
    // ─────────────────────────────────────────────────────

    /** Trích {varCode} → [start, end] của lần xuất hiện đầu tiên, giữ thứ tự, dedupe. */
    private static Map<String, int[]> extractTokenPositions(String text) {
        Map<String, int[]> positions = new LinkedHashMap<>();
        Matcher matcher = VAR_PATTERN.matcher(text);
        while (matcher.find()) {
            positions.putIfAbsent(matcher.group(1), new int[]{matcher.start(), matcher.end()});
        }
        return positions;
    }

    /** Bảng tra cứu variableCode → spec. */
    private static Map<String, VariableSpec> buildSpecMap(List<VariableSpec> variables) {
        Map<String, VariableSpec> specMap = new LinkedHashMap<>();
        if (variables != null) {
            for (VariableSpec spec : variables) {
                if (spec.getVariableCode() != null) {
                    specMap.put(spec.getVariableCode(), spec);
                }
            }
        }
        return specMap;
    }

    /** Gom toàn bộ lỗi tĩnh theo đúng thứ tự: unknown variable → unsupported function → missing operator → unknown token. */
    private static List<FormulaError> collectStaticErrors(
            String trimmed, String preprocessed, List<String> detectedVariables,
            Map<String, int[]> tokenPositions, Map<String, VariableSpec> specMap) {
        List<FormulaError> errors = new ArrayList<>();
        errors.addAll(collectUnknownVariableErrors(detectedVariables, specMap, tokenPositions));
        errors.addAll(collectUnsupportedFunctionErrors(preprocessed));
        errors.addAll(collectMissingOperatorErrors(trimmed));
        errors.addAll(collectInvalidNumberErrors(trimmed));
        errors.addAll(collectUnknownTokenErrors(preprocessed));
        return errors;
    }

    private static List<FormulaError> collectInvalidNumberErrors(String trimmed) {
        List<FormulaError> errors = new ArrayList<>();
        String masked = maskVariableTokens(trimmed);
        Matcher matcher = NUMBER_LETTER_PATTERN.matcher(masked);
        while (matcher.find()) {
            errors.add(new FormulaError(
                    "INVALID_NUMBER",
                    "Số không hợp lệ tại vị trí " + matcher.start() + ": không cho phép ký tự chữ liền sau ký tự số",
                    trimmed.substring(matcher.start(), matcher.end()), matcher.start(), matcher.end()));
        }
        return errors;
    }

    /** Thay nội dung mỗi token {varCode} bằng khoảng trắng cùng độ dài để giữ nguyên vị trí. */
    private static String maskVariableTokens(String text) {
        return VAR_PATTERN.matcher(text).replaceAll(m -> " ".repeat(m.group().length()));
    }

    /** Biến {varCode} không có trong danh sách biến của công thức. */
    private static List<FormulaError> collectUnknownVariableErrors(
            List<String> detectedVariables, Map<String, VariableSpec> specMap, Map<String, int[]> tokenPositions) {
        List<FormulaError> errors = new ArrayList<>();
        for (String varCode : detectedVariables) {
            if (!specMap.containsKey(varCode)) {
                int[] pos = tokenPositions.get(varCode);
                errors.add(new FormulaError(
                        "UNKNOWN_VARIABLE",
                        "Biến '{" + varCode + "}' không tồn tại trong danh sách biến của công thức",
                        varCode, pos[0], pos[1]));
            }
        }
        return errors;
    }

    /**
     * Hàm IDENTIFIER( không nằm trong tập hỗ trợ.
     * Chạy trên preprocessed để AND/OR đã biến đổi thành &&/|| không bị flag nhầm.
     */
    private static List<FormulaError> collectUnsupportedFunctionErrors(String preprocessed) {
        List<FormulaError> errors = new ArrayList<>();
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
        return errors;
    }

    /** Hai token liền kề không có toán tử ở giữa. */
    private static List<FormulaError> collectMissingOperatorErrors(String trimmed) {
        List<FormulaError> errors = new ArrayList<>();
        Matcher adjMatcher = ADJACENT_TOKEN_PATTERN.matcher(trimmed);
        while (adjMatcher.find()) {
            errors.add(new FormulaError(
                    "MISSING_OPERATOR",
                    "Thiếu toán tử giữa các token tại vị trí " + adjMatcher.start(),
                    adjMatcher.group().trim(), adjMatcher.start(), adjMatcher.end()));
        }
        return errors;
    }

    /** Bare identifier không phải biến, không phải hàm. */
    private static List<FormulaError> collectUnknownTokenErrors(String preprocessed) {
        List<FormulaError> errors = new ArrayList<>();
        Matcher bareIdentMatcher = BARE_IDENT_PATTERN.matcher(preprocessed);
        while (bareIdentMatcher.find()) {
            String token = bareIdentMatcher.group(1);
            errors.add(new FormulaError(
                    "UNKNOWN_TOKEN",
                    "Token '" + token + "' không hợp lệ trong biểu thức. Biến phải dùng cú pháp {" + token + "}",
                    token, bareIdentMatcher.start(1), bareIdentMatcher.end(1)));
        }
        return errors;
    }

    /** Kết quả phân giải biến: giá trị đã resolve, biểu thức đã thế giá trị, và lỗi (nếu có). */
    private record ResolutionResult(
            Map<String, BigDecimal> resolvedValues, String normalizedExpr, List<FormulaError> errors) {
    }

    /** Phân giải giá trị tất cả biến + thay token {varCode} bằng giá trị plain trong biểu thức. */
    private static ResolutionResult resolveVariables(
            List<String> detectedVariables, Map<String, VariableSpec> specMap,
            Map<String, BigDecimal> inputValues, boolean hasSampleValues, String preprocessed) {
        Map<String, BigDecimal> resolvedValues = new LinkedHashMap<>();
        List<FormulaError> errors = new ArrayList<>();
        String normalizedExpr = preprocessed;

        for (String varCode : detectedVariables) {
            BigDecimal value = resolveVariableValue(varCode, specMap.get(varCode), inputValues, hasSampleValues, errors);
            if (value == null) {
                continue; // lỗi (nếu có) đã được thêm vào errors
            }
            resolvedValues.put(varCode, value);
            normalizedExpr = normalizedExpr.replaceAll(Pattern.quote("{" + varCode + "}"), value.toPlainString());
        }
        return new ResolutionResult(resolvedValues, normalizedExpr, errors);
    }

    /** Giá trị một biến: CONSTANT tự resolve; DATA_SOURCE dùng placeholder (syntax-check) hoặc giá trị mẫu. */
    private static BigDecimal resolveVariableValue(
            String varCode, VariableSpec spec, Map<String, BigDecimal> inputValues,
            boolean hasSampleValues, List<FormulaError> errors) {
        if (ConditionConstants.VariableType.CONSTANT.name().equals(spec.getVariableType())) {
            return resolveConstantValue(varCode, spec, errors);
        }
        if (!hasSampleValues) {
            // Chế độ kiểm tra cú pháp: DATA_SOURCE dùng giá trị giữ chỗ để engine có thể parse biểu thức
            return BigDecimal.ONE;
        }
        if (inputValues.containsKey(varCode)) {
            // DATA_SOURCE: dùng giá trị mẫu / giá trị thực do caller cung cấp
            return inputValues.get(varCode);
        }
        // DATA_SOURCE: thiếu giá trị → yêu cầu cung cấp
        errors.add(new FormulaError("VARIABLE_VALUE_MISSING",
                "Biến '{" + varCode + "}' yêu cầu nhập giá trị mẫu", varCode));
        return null;
    }

    /** Resolve giá trị của biến hằng từ constantValue. */
    private static BigDecimal resolveConstantValue(String varCode, VariableSpec spec, List<FormulaError> errors) {
        String constantVal = spec.getConstantValue();
        if (constantVal == null || constantVal.isBlank()) {
            errors.add(new FormulaError("INVALID_CONSTANT_VALUE",
                    "Biến hằng '{" + varCode + "}' chưa có giá trị", varCode));
            return null;
        }
        try {
            return new BigDecimal(constantVal.trim());
        } catch (NumberFormatException e) {
            errors.add(new FormulaError("INVALID_CONSTANT_VALUE",
                    "Giá trị hằng của biến '{" + varCode + "}' không hợp lệ: '" + constantVal + "'", varCode));
            return null;
        }
    }

    /** Validate cú pháp biểu thức đã thế giá trị; trả về lỗi nếu parse fail, null nếu hợp lệ. */
    private static FormulaError validateSyntax(String normalizedExpr) {
        try {
            new Expression(normalizedExpr).validate();
            return null;
        } catch (ParseException e) {
            return new FormulaError("FORMULA_PARSE_ERROR",
                    "Lỗi cú pháp: " + e.getMessage(),
                    e.getTokenString(), e.getStartPosition(), e.getEndPosition());
        }
    }

    /** Tính giá trị cuối; set result/resolvedValues khi thành công, set errors khi thất bại. */
    private static void computeResult(FormulaEvalResult result, String normalizedExpr, Map<String, BigDecimal> resolvedValues) {
        try {
            BigDecimal evalResult = new Expression(normalizedExpr).evaluate().getNumberValue();
            result.setValid(true);
            result.setResolvedValues(resolvedValues);
            result.setResult(evalResult);
        } catch (EvaluationException | ParseException e) {
            result.setValid(false);
            result.setErrors(List.of(new FormulaError(
                    "FORMULA_EVAL_ERROR", "Lỗi tính toán: " + e.getMessage(), null)));
        }
    }

    /** Đánh dấu kết quả là invalid kèm danh sách lỗi. */
    private static FormulaEvalResult invalid(FormulaEvalResult result, List<FormulaError> errors) {
        result.setValid(false);
        result.setErrors(errors);
        return result;
    }
}
