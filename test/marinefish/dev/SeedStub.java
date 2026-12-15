package marinefish.dev;

import marinefish.client.FishClient;
import marinefish.model.Fish;

/** 向运行中的测试桩写入示例数据（若编号已存在则跳过）。 */
public class SeedStub {
    public static void main(String[] args) throws Exception {
        FishClient c = new FishClient("127.0.0.1", 63042);
        Fish[] fishes = {
                new Fish("F0001", "大黄鱼", "Larimichthys crocea", "石首鱼科", "近岸", 80.0, "近岸经济鱼类", "课堂参考资料"),
                new Fish("F0002", "真鲷", "Pagrus major", "鲷科", "礁区", 100.0, "体色鲜红", "课堂参考资料"),
                new Fish("F0003", "带鱼", "Trichiurus lepturus", "带鱼科", "外海", 120.0, "体形细长", "课堂参考资料"),
                new Fish("F0004", "小黄鱼", "Larimichthys polyactis", "石首鱼科", "近岸", 40.0, "与大黄鱼同科", "课堂参考资料")
        };
        for (Fish f : fishes) {
            try {
                String raw = c.add(FishClient.newRequestId(), f);
                System.out.println(f.getId() + " → " + raw);
            } catch (Exception e) {
                System.out.println(f.getId() + " 写入失败：" + e.getMessage());
            }
        }
    }
}
