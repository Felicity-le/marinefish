package marinefish.service;

import marinefish.model.Fish;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 集合业务（PPT 第 14 页）：查询、排序、统计与增删改。
 * 查询与排序生成"视图列表"，不改动完整工作数据；统计始终基于完整数据。
 */
public class FishService {

    /** 完整工作数据 */
    private final List<Fish> all = new ArrayList<>();

    public List<Fish> getAll() {
        return new ArrayList<>(all);
    }

    public void setAll(List<Fish> fishes) {
        all.clear();
        if (fishes != null) {
            all.addAll(fishes);
        }
    }

    public int size() {
        return all.size();
    }

    /** id 唯一性检查 */
    public boolean containsId(String id) {
        return all.stream().anyMatch(f -> f.getId().equals(id));
    }

    public Fish getById(String id) {
        return all.stream().filter(f -> f.getId().equals(id)).findFirst().orElse(null);
    }

    /** 新增：编号重复返回 false */
    public boolean add(Fish fish) {
        if (containsId(fish.getId())) {
            return false;
        }
        return all.add(fish);
    }

    /** 修改：定位 id 不可变，用新对象替换旧对象 */
    public boolean update(String oldId, Fish replacement) {
        if (!replacement.getId().equals(oldId)) {
            throw new IllegalArgumentException("修改时编号不可变更");
        }
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId().equals(oldId)) {
                all.set(i, replacement);
                return true;
            }
        }
        return false;
    }

    /** 删除：按 id */
    public boolean delete(String id) {
        return all.removeIf(f -> f.getId().equals(id));
    }

    /**
     * 组合查询：关键词（编号/中文名/拉丁名/备注）+ 所属科 + 生境。
     * 空条件表示不筛选；关键词不区分大小写。
     */
    public List<Fish> query(String keyword, String family, String habitat) {
        final String kw = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        final String fam = family == null ? "" : family.trim();
        final String hab = habitat == null ? "" : habitat.trim();

        Predicate<Fish> p = f -> {
            if (!fam.isEmpty() && !fam.equals(f.getFamily())) {
                return false;
            }
            if (!hab.isEmpty() && !hab.equals(f.getHabitat())) {
                return false;
            }
            if (!kw.isEmpty()) {
                return containsIgnoreCase(f.getId(), kw)
                        || containsIgnoreCase(f.getNameCn(), kw)
                        || containsIgnoreCase(f.getLatin(), kw)
                        || containsIgnoreCase(f.getNote(), kw);
            }
            return true;
        };
        return all.stream().filter(p).collect(Collectors.toList());
    }

    private static boolean containsIgnoreCase(String source, String lowerKw) {
        return source != null && source.toLowerCase(Locale.ROOT).contains(lowerKw);
    }

    /** 按字段排序：id / nameCn / latin / family / habitat / maxLengthCm；未知体长(null)始终最后 */
    public List<Fish> sorted(List<Fish> source, String field, boolean ascending) {
        Comparator<Fish> cmp;
        if ("maxLengthCm".equals(field)) {
            cmp = Comparator.comparing(
                    (Fish f) -> f.getMaxLengthCm(),
                    Comparator.nullsLast(Double::compareTo)
            );
        } else {
            cmp = Comparator.comparing(f -> keyOf(f, field), String.CASE_INSENSITIVE_ORDER);
        }
        List<Fish> result = new ArrayList<>(source);
        result.sort(ascending ? cmp : cmp.reversed());
        return result;
    }

    private static String keyOf(Fish f, String field) {
        switch (field) {
            case "id": return f.getId();
            case "latin": return f.getLatin();
            case "family": return f.getFamily();
            case "habitat": return f.getHabitat();
            case "nameCn":
            default: return f.getNameCn();
        }
    }

    /** 按科统计（基于完整数据），返回按数量降序、键升序的有序 Map */
    public Map<String, Integer> countByFamily() {
        return countBy(f -> f.getFamily().isEmpty() ? "（未填）" : f.getFamily());
    }

    /** 按生境统计（基于完整数据） */
    public Map<String, Integer> countByHabitat() {
        return countBy(f -> f.getHabitat().isEmpty() ? "（未填）" : f.getHabitat());
    }

    private Map<String, Integer> countBy(java.util.function.Function<Fish, String> keyFn) {
        Map<String, Integer> raw = new TreeMap<>();
        for (Fish f : all) {
            String key = keyFn.apply(f);
            raw.merge(key, 1, Integer::sum);
        }
        return raw.entrySet().stream()
                .sorted((a, b) -> {
                    int c = Integer.compare(b.getValue(), a.getValue());
                    return c != 0 ? c : a.getKey().compareTo(b.getKey());
                })
                .collect(Collectors.toMap(
                        Map.Entry::getKey, Map.Entry::getValue,
                        (x, y) -> y, LinkedHashMap::new));
    }

    /** 供筛选框使用：所有出现过的科 */
    public Set<String> allFamilies() {
        return all.stream().map(Fish::getFamily).filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(TreeSet::new));
    }

    /** 供筛选框使用：所有出现过的生境 */
    public Set<String> allHabitats() {
        return all.stream().map(Fish::getHabitat).filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(TreeSet::new));
    }
}
