package bag.cost;

import bag.Reason;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import wxdgaming.boot2.starter.excel.store.DataRepository;
import wxdgaming.game.cfg.QItemTable;
import wxdgaming.game.cfg.bean.QItem;
import wxdgaming.game.server.bean.bag.ItemBag;
import wxdgaming.game.server.bean.goods.ItemCfg;
import wxdgaming.game.server.bean.role.Player;

import java.util.Collections;
import java.util.List;

/**
 * 根据道具表配置id扣除道具处理器
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-27 16:09
 **/
@Slf4j
@Getter
public class CostBagByItemCfgAction extends CostBagAction {

    private final List<ItemCfg> itemCfgs;

    public CostBagByItemCfgAction(Player player, ItemBag itemBag, ItemCfg itemCfg, Reason reason) {
        this(player, itemBag, List.of(itemCfg), reason);
    }

    public CostBagByItemCfgAction(Player player, ItemBag itemBag, List<ItemCfg> itemCfgs, Reason reason) {
        super(player, itemBag, reason);
        this.itemCfgs = itemCfgs;
    }

    @Override public void exe() {
        this.success = true;
        for (ItemCfg itemCfg : this.itemCfgs) {
            QItem qItem = DataRepository.getIns().dataTable(QItemTable.class, itemCfg.getCfgId());
            if (qItem == null) {
                log.error("道具配置不存在, cfgId:{}", itemCfg.getCfgId());
                this.success = false;
                return;
            }
            if (!costItem(qItem, itemCfg.getNum())) {
                this.success = false;
                return;
            }
        }
    }

    /**
     * 整单检查，所有配置道具的数量是否都满足需求
     * <p> 供外部调用，只读检查，不修改背包任何数据
     *
     * @return true: 全部满足；false: 存在不足
     */
    @Override public boolean checkCost() {
        for (ItemCfg itemCfg : this.itemCfgs) {
            QItem qItem = DataRepository.getIns().dataTable(QItemTable.class, itemCfg.getCfgId());
            if (qItem == null) {
                log.error("道具配置不存在, cfgId:{}", itemCfg.getCfgId());
                return false;
            }
            if (!super.checkCost(qItem, itemCfg.getNum())) {
                return false;
            }
        }
        return true;
    }

}
