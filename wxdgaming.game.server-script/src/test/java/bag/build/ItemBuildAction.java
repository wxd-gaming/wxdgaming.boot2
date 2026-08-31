package bag.build;

import lombok.extern.slf4j.Slf4j;
import wxdgaming.boot2.starter.excel.store.DataRepository;
import wxdgaming.game.cfg.QItemTable;
import wxdgaming.game.cfg.bean.QItem;
import wxdgaming.game.server.bean.goods.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * 道具构建
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-31 11:09
 **/
@Slf4j
public class ItemBuildAction extends ItemCfgList {

    private static class Lazy {

        /** 测试环境模拟 uid 生成器 */
        private static final AtomicLong UID = new AtomicLong(1);

        /** 道具工厂注册表：按 itemType 注册对应的道具实例创建器 */
        private static final Map<Integer, Supplier<Item>> ITEM_FACTORY = new HashMap<>();

        static {
            ITEM_FACTORY.put(ItemTypeConst.Currency.getType(), Item::new);
            ITEM_FACTORY.put(ItemTypeConst.EquipType.getType(), Equipment::new);
            ITEM_FACTORY.put(ItemTypeConst.ConsumeType.getType(), Item::new);
        }
    }

    public ItemBuildAction(ItemCfg itemCfg) {
        this(List.of(itemCfg));
    }

    public ItemBuildAction(List<ItemCfg> itemCfgList) {
        super(itemCfgList);
    }

    public List<Item> newItems() {
        List<Item> ret = new ArrayList<>();
        for (ItemCfg itemCfg : itemCfgList) {
            long count = itemCfg.getNum();
            if (count < 1) continue;
            QItem qItem = DataRepository.getIns().dataTable(QItemTable.class, itemCfg.getCfgId());
            if (qItem == null) {
                log.error("道具配置不存在, cfgId:{}", itemCfg.getCfgId());
                continue;
            }
            /* 货币不拆分，整数量生成，添加时累加到货币表 */
            if (qItem.getItemType() == ItemTypeConst.Currency.getType()) {
                Item item = newItem(qItem);
                /*货币不需要唯一id*/
                item.setUid(qItem.getId());
                item.setCfgId(itemCfg.getCfgId());
                item.setBind(itemCfg.isBind());
                if (itemCfg.getExpirationTime() > 0) {
                    item.setExpireTime(System.currentTimeMillis() + itemCfg.getExpirationTime());
                }
                item.setCount(count);
                ret.add(item);
                continue;
            }
            int maxCount = qItem.getMaxCount();
            /* 按叠加上限拆分道具 */
            do {
                Item item = newItem(qItem);
                item.setUid(Lazy.UID.getAndIncrement());
                item.setCfgId(itemCfg.getCfgId());
                item.setBind(itemCfg.isBind());
                if (itemCfg.getExpirationTime() > 0) {
                    item.setExpireTime(System.currentTimeMillis() + itemCfg.getExpirationTime());
                }
                if (maxCount > 0 && count > maxCount) {
                    item.setCount(maxCount);
                    count -= maxCount;
                } else {
                    item.setCount(count);
                    count = 0;
                }
                ret.add(item);
            } while (count > 0);
        }
        return ret;
    }

    /**
     * 根据配置创建道具实例
     * <p> 未知类型不允许创建，必须抛异常，避免策划新增类型后程序带病运行
     */
    private Item newItem(QItem qItem) {
        Supplier<Item> supplier = Lazy.ITEM_FACTORY.get(qItem.getItemType());
        if (supplier == null) {
            throw new IllegalArgumentException(
                    "未知的道具类型, itemType: %s, cfgId: %s(%s), 请检查 BagService.ITEM_FACTORY 注册表"
                            .formatted(qItem.getItemType(), qItem.getId(), qItem.getName()));
        }
        return supplier.get();
    }

}
