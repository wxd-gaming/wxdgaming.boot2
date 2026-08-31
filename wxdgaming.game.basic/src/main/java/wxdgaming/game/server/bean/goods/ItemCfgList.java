package wxdgaming.game.server.bean.goods;

import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

/**
 * 道具容器
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-31 11:14
 **/
@Getter
public class ItemCfgList {

    public static ItemCfgList of(List<ItemCfg> itemCfgList) {
        return new ItemCfgList(itemCfgList);
    }

    protected final List<ItemCfg> itemCfgList;

    public ItemCfgList() {
        this.itemCfgList = new ArrayList<>();
    }

    public ItemCfgList(List<ItemCfg> itemCfgList) {
        this.itemCfgList = new ArrayList<>(itemCfgList);
    }

    public void add(ItemCfgList itemCfgList) {
        this.itemCfgList.addAll(itemCfgList.getItemCfgList());
    }

    public void add(ItemCfg itemCfg) {
        itemCfgList.add(itemCfg);
    }

    public void addAll(List<ItemCfg> itemCfgList) {
        this.itemCfgList.addAll(itemCfgList);
    }

    public void merge(ItemCfgList itemCfgList) {
        for (ItemCfg itemCfg : itemCfgList.getItemCfgList()) {
            merge(itemCfg);
        }
    }

    /**
     * 把 itemCfg 叠加到当前列表
     * <p>相同 cfgId、bind、expirationTime 的配置累加 num，否则追加新配置
     */
    public void merge(ItemCfg itemCfg) {
        if (itemCfg.getNum() < 1) return;
        for (int i = 0; i < itemCfgList.size(); i++) {
            ItemCfg target = itemCfgList.get(i);
            if (target.getCfgId() == itemCfg.getCfgId()
                    && target.isBind() == itemCfg.isBind()
                    && target.getExpirationTime() == itemCfg.getExpirationTime()) {
                itemCfgList.set(i, target.toBuilder()
                        .num(Math.addExact(target.getNum(), itemCfg.getNum()))
                        .build());
                return;
            }
        }
        itemCfgList.add(itemCfg);
    }

    public void merge(List<ItemCfg> itemCfgList) {
        for (ItemCfg itemCfg : itemCfgList) {
            merge(itemCfg);
        }
    }

    /**
     * 把当前列表内可叠加的道具叠加在一起
     * <p>相同 cfgId、bind、expirationTime 的配置累加 num，合并后移除多余配置
     */
    public void merge() {
        if (itemCfgList.size() < 2) return;
        for (int i = 0; i < itemCfgList.size(); i++) {
            ItemCfg target = itemCfgList.get(i);
            for (int j = i + 1; j < itemCfgList.size(); ) {
                ItemCfg next = itemCfgList.get(j);
                if (target.getCfgId() == next.getCfgId()
                        && target.isBind() == next.isBind()
                        && target.getExpirationTime() == next.getExpirationTime()) {
                    target = target.toBuilder()
                            .num(Math.addExact(target.getNum(), next.getNum()))
                            .build();
                    itemCfgList.set(i, target);
                    itemCfgList.remove(j);
                } else {
                    j++;
                }
            }
        }
    }

}
