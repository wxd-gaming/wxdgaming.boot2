package bag;

import lombok.extern.slf4j.Slf4j;
import wxdgaming.boot2.starter.excel.store.DataRepository;
import wxdgaming.game.cfg.QItemTable;
import wxdgaming.game.cfg.bean.QItem;
import wxdgaming.game.server.bean.goods.Item;
import wxdgaming.game.server.bean.goods.ItemCfg;
import wxdgaming.game.server.bean.goods.ItemTypeConst;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 背包服务
 * <p> 根据配置生成道具实例
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-27 17:41
 **/
@Slf4j
public class BagService {

    /** 测试环境模拟 uid 生成器 */
    private static final AtomicLong UID = new AtomicLong(1);

    public List<Item> newItems(List<ItemCfg> itemCfgList) {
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
                Item item = new Item();
                item.setUid(UID.getAndIncrement());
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
                Item item = new Item();
                item.setUid(UID.getAndIncrement());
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

}
