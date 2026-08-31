package code;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import wxdgaming.game.server.bean.goods.ItemCfg;
import wxdgaming.game.server.bean.goods.ItemCfgList;

import java.util.List;

/**
 * ItemCfgList 测试
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-31 11:14
 **/
public class ItemCfgListTest {

    private static ItemCfg newItemCfg(int cfgId, long num, boolean bind, long expirationTime) {
        return ItemCfg.builder()
                .cfgId(cfgId)
                .num(num)
                .bind(bind)
                .expirationTime(expirationTime)
                .build();
    }

    private static ItemCfgList newList() {
        return new ItemCfgList();
    }

    /** 输出容器内数据集 */
    private static void printList(ItemCfgList list) {
        StringBuilder sb = new StringBuilder("itemCfgList=[");
        for (int i = 0; i < list.getItemCfgList().size(); i++) {
            ItemCfg itemCfg = list.getItemCfgList().get(i);
            if (i > 0) sb.append(", \n");
            sb.append("{cfgId=").append(itemCfg.getCfgId())
                    .append(", num=").append(itemCfg.getNum())
                    .append(", bind=").append(itemCfg.isBind())
                    .append(", expirationTime=").append(itemCfg.getExpirationTime())
                    .append("}");
        }
        sb.append("]");
        System.out.println(sb);
    }

    @Test
    public void add_ItemCfg() {
        ItemCfgList list = newList();
        list.add(newItemCfg(1001, 10, false, 0));
        Assertions.assertEquals(1, list.getItemCfgList().size());
        Assertions.assertEquals(1001, list.getItemCfgList().get(0).getCfgId());
        Assertions.assertEquals(10, list.getItemCfgList().get(0).getNum());
        printList(list);
    }

    @Test
    public void add_ItemCfgList() {
        ItemCfgList list = newList();
        list.add(newItemCfg(1001, 10, false, 0));
        ItemCfgList other = newList();
        other.add(newItemCfg(1002, 20, true, 0));
        list.add(other);
        Assertions.assertEquals(2, list.getItemCfgList().size());
        Assertions.assertEquals(1001, list.getItemCfgList().get(0).getCfgId());
        Assertions.assertEquals(1002, list.getItemCfgList().get(1).getCfgId());
        printList(list);
    }

    @Test
    public void addAll() {
        ItemCfgList list = newList();
        list.addAll(List.of(
                newItemCfg(1001, 10, false, 0),
                newItemCfg(1002, 20, true, 0)
        ));
        Assertions.assertEquals(2, list.getItemCfgList().size());
        printList(list);
    }

    @Test
    public void merge_ItemCfg_叠加相同配置() {
        ItemCfgList list = newList();
        list.add(newItemCfg(1001, 10, false, 0));
        list.merge(newItemCfg(1001, 5, false, 0));
        Assertions.assertEquals(1, list.getItemCfgList().size());
        Assertions.assertEquals(15, list.getItemCfgList().get(0).getNum());
        printList(list);
    }

    @Test
    public void merge_ItemCfg_绑定状态不同不叠加() {
        ItemCfgList list = newList();
        list.add(newItemCfg(1001, 10, false, 0));
        list.merge(newItemCfg(1001, 5, true, 0));
        Assertions.assertEquals(2, list.getItemCfgList().size());
        printList(list);
    }

    @Test
    public void merge_ItemCfg_过期时间不同不叠加() {
        ItemCfgList list = newList();
        list.add(newItemCfg(1001, 10, false, 0));
        list.merge(newItemCfg(1001, 5, false, 1000));
        Assertions.assertEquals(2, list.getItemCfgList().size());
        printList(list);
    }

    @Test
    public void merge_ItemCfg_数量小于1忽略() {
        ItemCfgList list = newList();
        list.add(newItemCfg(1001, 10, false, 0));
        list.merge(newItemCfg(1001, 0, false, 0));
        Assertions.assertEquals(1, list.getItemCfgList().size());
        Assertions.assertEquals(10, list.getItemCfgList().get(0).getNum());
        printList(list);
    }

    @Test
    public void merge_ItemCfgList() {
        ItemCfgList list = newList();
        list.add(newItemCfg(1001, 10, false, 0));
        list.add(newItemCfg(1002, 20, true, 0));
        ItemCfgList other = newList();
        other.add(newItemCfg(1001, 5, false, 0));
        other.add(newItemCfg(1003, 30, false, 0));
        list.merge(other);
        Assertions.assertEquals(3, list.getItemCfgList().size());
        Assertions.assertEquals(15, list.getItemCfgList().get(0).getNum());
        printList(list);
    }

    @Test
    public void merge_List() {
        ItemCfgList list = newList();
        list.add(newItemCfg(1001, 10, false, 0));
        list.merge(List.of(
                newItemCfg(1001, 5, false, 0),
                newItemCfg(1002, 20, true, 0)
        ));
        Assertions.assertEquals(2, list.getItemCfgList().size());
        Assertions.assertEquals(15, list.getItemCfgList().get(0).getNum());
        printList(list);
    }

    @Test
    public void merge_无参_合并可叠加项() {
        ItemCfgList list = newList();
        list.add(newItemCfg(1001, 10, false, 0));
        list.add(newItemCfg(1001, 5, false, 0));
        list.add(newItemCfg(1002, 20, true, 0));
        list.add(newItemCfg(1002, 30, true, 0));
        list.add(newItemCfg(1001, 7, true, 0));
        printList(list);
        list.merge();
        List<ItemCfg> result = list.getItemCfgList();
        Assertions.assertEquals(3, result.size());
        Assertions.assertEquals(15, result.get(0).getNum());
        Assertions.assertEquals(50, result.get(1).getNum());
        Assertions.assertEquals(7, result.get(2).getNum());
        printList(list);
    }

    @Test
    public void merge_无参_无重叠不变() {
        ItemCfgList list = newList();
        list.add(newItemCfg(1001, 10, false, 0));
        list.add(newItemCfg(1002, 20, true, 0));
        list.merge();
        Assertions.assertEquals(2, list.getItemCfgList().size());
        Assertions.assertEquals(10, list.getItemCfgList().get(0).getNum());
        Assertions.assertEquals(20, list.getItemCfgList().get(1).getNum());
        printList(list);
    }

    @Test
    public void merge_无参_空列表() {
        ItemCfgList list = newList();
        list.merge();
        Assertions.assertTrue(list.getItemCfgList().isEmpty());
        printList(list);
    }

    @Test
    public void of_构造() {
        ItemCfgList list = ItemCfgList.of(List.of(
                newItemCfg(1001, 10, false, 0)
        ));
        Assertions.assertEquals(1, list.getItemCfgList().size());
        printList(list);
    }

}
