package bag.cost;

import bag.Reason;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import wxdgaming.game.server.bean.bag.ItemBag;
import wxdgaming.game.server.bean.goods.ItemGrid;
import wxdgaming.game.server.bean.role.Player;

import java.util.Map;

/**
 * 根据道具唯一id扣除道具处理器
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-27 16:09
 **/
@Slf4j
@Getter
public class CostBagByItemAction extends CostBagAction {

    /** 道具唯一uid -> 扣除数量 */
    private final Map<Long, Long> costMap;

    public CostBagByItemAction(Player player, ItemBag itemBag, long uid, long count, Reason reason) {
        this(player, itemBag, Map.of(uid, count), reason);
    }

    public CostBagByItemAction(Player player, ItemBag itemBag, Map<Long, Long> costMap, Reason reason) {
        super(player, itemBag, reason);
        this.costMap = costMap;
    }

    @Override public void exe() {
        this.success = true;
        for (Map.Entry<Long, Long> entry : this.costMap.entrySet()) {
            long uid = entry.getKey();
            long count = entry.getValue();
            ItemGrid itemGrid = itemBag.itemGridById(uid);
            if (itemGrid == null) {
                log.error("道具不存在, uid:{}", uid);
                this.success = false;
                return;
            }
            if (!costItemGrid(itemGrid, count)) {
                this.success = false;
                return;
            }
        }
    }

    /**
     * 整单检查，所有指定格子的道具数量是否都满足需求
     * <p> 供外部调用，只读检查，不修改背包任何数据
     *
     * @return true: 全部满足；false: 存在不足
     */
    @Override public boolean checkCost() {
        for (Map.Entry<Long, Long> entry : this.costMap.entrySet()) {
            long uid = entry.getKey();
            long count = entry.getValue();
            ItemGrid itemGrid = itemBag.itemGridById(uid);
            if (itemGrid == null) {
                log.error("道具不存在, uid:{}", uid);
                return false;
            }
            if (!super.checkCost(itemGrid, count)) {
                return false;
            }
        }
        return true;
    }

}
