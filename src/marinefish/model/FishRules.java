package marinefish.model;

/**
 * 字段规则集中管理（PPT 第 12、13 页）。
 * Fish 构造时调用本类校验；A 表单输入与 B 服务端二次校验共用同一套约束。
 */
public final class FishRules {

    /** 体长上限（cm），合同 §2 数据模型表：null 或 0～10000 */
    public static final int MAX_LENGTH_CM = 10000;

    private FishRules() {
    }

    /** 编号：必填且非空串，只能是纯数字，禁止分隔符与换行 */
    public static void validateId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("编号不能为空");
        }
        // 最简单的纯数字校验：逐个字符检查，新手一看就懂
        for (int i = 0; i < id.length(); i++) {
            char c = id.charAt(i);
            if (c < '0' || c > '9') {
                throw new IllegalArgumentException("编号只能输入数字，不能有文字或符号");
            }
        }
        validateNoDelimiter(id, "编号");
    }

    /** 必填字段（当前仅中文名） */
    public static void validateRequired(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + "不能为空");
        }
        validateNoDelimiter(value, label);
    }

    /** 可空字段：允许空串，但禁止分隔符与换行 */
    public static void validateOptional(String value, String label) {
        if (value != null) {
            validateNoDelimiter(value, label);
        }
    }

    /** 禁止字段内出现 | 与换行，否则 split 解析会错乱（合同 §2） */
    private static void validateNoDelimiter(String value, String label) {
        if (value == null) {
            return;
        }
        if (value.indexOf('|') >= 0) {
            throw new IllegalArgumentException(label + "不能包含竖线 |");
        }
        if (value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new IllegalArgumentException(label + "不能包含换行");
        }
    }

    /** 文本体长 → Double；空串表示未知(null) */
    public static Double parseMaxLengthCm(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        final double value;
        try {
            value = Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("体长必须是数字");
        }
        validateMaxLengthCm(value);
        return value;
    }

    /** 体长业务约束：允许 null；否则 0～10000 */
    public static void validateMaxLengthCm(Double value) {
        if (value == null) {
            return;
        }
        if (Double.isNaN(value) || Double.isInfinite(value)
                || value < 0 || value > MAX_LENGTH_CM) {
            throw new IllegalArgumentException("体长必须是 0 ～ " + MAX_LENGTH_CM + " 之间的数字");
        }
    }

    /** Double → 网络/文件文本；null 序列化为空串。示例：80.0 → "80.0" */
    public static String formatMaxLengthCm(Double value) {
        return value == null ? "" : Double.toString(value);
    }
}
