package marinefish.model;

import java.util.Arrays;
import java.util.Objects;

/**
 * 一条鱼类资料：八字段只读数据对象（合同 §2）。
 * 字段顺序永久固定：id|nameCn|latin|family|habitat|maxLengthCm|note|source
 * 构造后只读，修改时创建替代对象（PPT 第 13 页）。
 */
public final class Fish {

    private final String id;
    private final String nameCn;
    private final String latin;
    private final String family;
    private final String habitat;
    private final Double maxLengthCm;
    private final String note;
    private final String source;

    public Fish(String id, String nameCn, String latin, String family, String habitat,
                Double maxLengthCm, String note, String source) {
        FishRules.validateId(id);
        FishRules.validateRequired(nameCn, "中文名");
        FishRules.validateOptional(latin, "拉丁名");
        FishRules.validateOptional(family, "所属科");
        FishRules.validateOptional(habitat, "生境");
        FishRules.validateOptional(note, "备注");
        FishRules.validateOptional(source, "来源");
        FishRules.validateMaxLengthCm(maxLengthCm);

        this.id = id;
        this.nameCn = nameCn;
        this.latin = nullToEmpty(latin);
        this.family = nullToEmpty(family);
        this.habitat = nullToEmpty(habitat);
        this.maxLengthCm = maxLengthCm;
        this.note = nullToEmpty(note);
        this.source = nullToEmpty(source);
    }

    private static String nullToEmpty(String v) {
        return v == null ? "" : v;
    }

    public String getId() {
        return id;
    }

    public String getNameCn() {
        return nameCn;
    }

    public String getLatin() {
        return latin;
    }

    public String getFamily() {
        return family;
    }

    public String getHabitat() {
        return habitat;
    }

    public Double getMaxLengthCm() {
        return maxLengthCm;
    }

    public String getNote() {
        return note;
    }

    public String getSource() {
        return source;
    }

    /** 未知体长的界面显示文本 */
    public String getMaxLengthDisplay() {
        return maxLengthCm == null ? "未知" : FishRules.formatMaxLengthCm(maxLengthCm);
    }

    /** 序列化为固定顺序的八列数组 */
    public String[] toColumns() {
        return new String[]{
                id, nameCn, latin, family, habitat,
                FishRules.formatMaxLengthCm(maxLengthCm), note, source
        };
    }

    /** 序列化为竖线分隔文本 */
    public String toLine() {
        return String.join("|", toColumns());
    }

    /** 反序列化：必须恰好 8 列，否则 IllegalArgumentException；id 非空校验由构造器完成 */
    public static Fish fromColumns(String[] f) {
        if (f == null || f.length != 8) {
            throw new IllegalArgumentException("鱼类资料必须恰好 8 列，实际 "
                    + (f == null ? 0 : f.length) + " 列");
        }
        Double length = FishRules.parseMaxLengthCm(f[5]);
        return new Fish(f[0], f[1], f[2], f[3], f[4], length, f[6], f[7]);
    }

    /** 从一行竖线文本解析，-1 保留末尾空字段 */
    public static Fish fromLine(String line) {
        return fromColumns(line.split("\\|", -1));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Fish)) {
            return false;
        }
        Fish fish = (Fish) o;
        return Objects.equals(id, fish.id)
                && Objects.equals(nameCn, fish.nameCn)
                && Objects.equals(latin, fish.latin)
                && Objects.equals(family, fish.family)
                && Objects.equals(habitat, fish.habitat)
                && Objects.equals(maxLengthCm, fish.maxLengthCm)
                && Objects.equals(note, fish.note)
                && Objects.equals(source, fish.source);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, nameCn, latin, family, habitat, maxLengthCm, note, source);
    }

    @Override
    public String toString() {
        return toLine();
    }
}
