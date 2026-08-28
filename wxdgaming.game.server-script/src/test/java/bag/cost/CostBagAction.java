package bag.cost;

import bag.Reason;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import wxdgaming.game.cfg.bean.QItem;
import wxdgaming.game.server.bean.bag.ItemBag;
import wxdgaming.game.server.bean.goods.Item;
import wxdgaming.game.server.bean.goods.ItemGrid;
import wxdgaming.game.server.bean.goods.ItemTypeConst;
import wxdgaming.game.server.bean.role.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 扣除道具的处理基类
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-27 16:10
 **/
@Slf4j
@Getter
public abstract class CostBagAction {

    protected final Player player;
    protected final ItemBag itemBag;
    /** 操作原因 */
    protected final Reason reason;
    /** 扣除后数量有变化的格子 */
    protected final List<ItemGrid> changeItemGrids = new ArrayList<>();
    /** 整个格子被扣除移除的 */
    protected final List<ItemGrid> delItemGrids = new ArrayList<>();
    /** 扣除的货币变化量 <cfgId, 变化量> */
    protected final Map<Integer, Long> changeCurrencies = new LinkedHashMap<>();
    protected boolean success = false;

    public CostBagAction(Player player, ItemBag itemBag, Reason reason) {
        this.player = player;
        this.itemBag = itemBag;
        this.reason = reason;
    }

    public abstract void exe();

    /**
     * 整单检查，当前背包材料是否全部满足需求
     * <p> 供外部调用，只读检查，不修改背包任何数据
     * <p> 校验通过后再调用 exe() 执行扣除
     * <p> 由各实现类实现各自的检查逻辑
     *
     * @return true: 全部满足；false: 存在不足
     */
    public abstract boolean checkCost();

    // ==================== 对外提供的只读校验接口 ====================

    /**
     * 检查指定配置id的道具，当前背包数量是否满足需求
     * <p> 供外部调用，只读检查，不修改背包任何数据
     * <p> 校验通过后再调用 exe() 执行扣除
     *
     * @param qItem 道具配置
     * @param count 需要的数量
     * @return true: 数量满足；false: 数量不足
     */
    public boolean checkCost(QItem qItem, long count) {
        if (count < 1) return true;
        long hasCount;
        if (qItem.getItemType() == ItemTypeConst.Currency.getType()) {
            hasCount = itemBag.getCurrencyMap().getOrDefault(qItem.getId(), 0L);
        } else {
            hasCount = itemBag.itemCountByCfgId(qItem.getId());
        }
        boolean check = hasCount >= count;
        if (!check) {
            log.error("道具数量不足, cfgId:{}, 拥有:{}, 需要:{}, 原因:{}", qItem.getId(), hasCount, count, reason);
        }
        return check;
    }

    /**
     * 检查指定格子的道具数量是否满足需求
     * <p> 供外部调用，只读检查，不修改背包任何数据
     * <p> 校验通过后再调用 exe() 执行扣除
     *
     * @param itemGrid 指定格子
     * @param count    需要的数量
     * @return true: 数量满足；false: 数量不足
     */
    public boolean checkCost(ItemGrid itemGrid, long count) {
        if (count < 1) return true;
        Item item = itemGrid.getItem();
        long hasNum = item.getCount();
        boolean check = hasNum >= count;
        if (!check) {
            log.error("道具数量不足, 格子:{}, {} 拥有:{}, 需要:{}, 原因:{}", itemGrid.getGrid(), item.toName(), hasNum, count, reason);
        }
        return check;
    }

    // ==================== 原有扣除逻辑保持不变 ====================

    /**
     * 根据配置id扣除道具，数量不足时跨格子依次扣除
     * <p> 扣除顺序：限时道具(快过期的优先) > 绑定道具 > 非绑定道具 > uid 升序
     * <p> 调用前请先通过 checkCost 校验数量
     *
     * @param qItem 道具配置
     * @param count 扣除数量
     * @return 是否扣除成功（背包数量不足返回 false）
     */
    protected boolean costItem(QItem qItem, long count) {
        /* 货币：直接从货币表扣除，不占格子 */
        if (qItem.getItemType() == ItemTypeConst.Currency.getType()) {
            long hasNum = itemBag.getCurrencyMap().getOrDefault(qItem.getId(), 0L);
            if (hasNum < count) {
                log.error("货币数量不足, cfgId:{}, 拥有:{}, 需要:{}, 原因:{}", qItem.getId(), hasNum, count, reason);
                return false;
            }
            long newCount = hasNum - count;
            if (newCount == 0) {
                itemBag.getCurrencyMap().remove(qItem.getId());
            } else {
                itemBag.getCurrencyMap().put(qItem.getId(), newCount);
            }
            this.changeCurrencies.merge(qItem.getId(), count, Math::addExact);
            log.info("货币扣除, cfgId:{}, {}-{}={}, 原因:{}", qItem.getId(), hasNum, count, newCount, reason);
            return true;
        }
        List<ItemGrid> itemGridList = itemBag.itemGridListByCfgId(qItem.getId());
        itemGridList.sort((itemGrid1, itemGrid2) -> {
            Item o1 = itemGrid1.getItem();
            Item o2 = itemGrid2.getItem();
            /* 1. 先扣限时道具（有过期时间的） */
            boolean o1Expire = o1.getExpireTime() > 0;
            boolean o2Expire = o2.getExpireTime() > 0;
            if (o1Expire != o2Expire) {
                return Boolean.compare(o2Expire, o1Expire);
            }
            /* 2. 再扣绑定道具 */
            if (o1.isBind() != o2.isBind()) {
                return Boolean.compare(o2.isBind(), o1.isBind());
            }
            /* 3. 限时道具内部：快过期的优先 */
            if (o1.getExpireTime() != o2.getExpireTime()) {
                return Long.compare(o1.getExpireTime(), o2.getExpireTime());
            }
            /* 4. uid 升序兜底 */
            return Long.compare(o1.getUid(), o2.getUid());
        });

        for (ItemGrid itemGrid : itemGridList) {
            if (count < 1) break;
            Item item = itemGrid.getItem();
            long hasNum = item.getCount();
            if (hasNum <= count) {
                /* 整个格子扣完，从背包移除 */
                log.info("道具扣除, 格子:{}, {} 从背包移除, 原因:{}", itemGrid.getGrid(), item.toName(), reason);
                itemBag.remove(itemGrid);
                this.delItemGrids.add(itemGrid);
                count -= hasNum;
            } else {
                /* 格子内部分扣除 */
                item.setCount(hasNum - count);
                log.info("道具扣除, 格子:{}, {} {}-{}={}, 原因:{}", itemGrid.getGrid(), item.toName(), hasNum, count, item.getCount(), reason);
                this.changeItemGrids.add(itemGrid);
                count = 0;
            }
        }
        if (count > 0) {
            log.error("道具数量不足, cfgId:{}, 缺少:{}, 原因:{}", qItem.getId(), count, reason);
            return false;
        }
        return true;
    }

    /**
     * 扣除指定格子的道具
     * <p> 调用前请先通过 checkCost 校验数量
     *
     * @param itemGrid 指定格子
     * @param count    扣除数量
     * @return 是否扣除成功（数量不足返回 false）
     */
    protected boolean costItemGrid(ItemGrid itemGrid, long count) {
        Item item = itemGrid.getItem();
        long hasNum = item.getCount();
        if (count < 1 || hasNum < count) {
            log.error("道具数量不足, 格子:{}, {} 拥有:{}, 需要:{}, 原因:{}", itemGrid.getGrid(), item.toName(), hasNum, count, reason);
            return false;
        }
        if (hasNum == count) {
            log.info("道具扣除, 格子:{}, {} 从背包移除, 原因:{}", itemGrid.getGrid(), item.toName(), reason);
            itemBag.remove(itemGrid);
            this.delItemGrids.add(itemGrid);
        } else {
            item.setCount(hasNum - count);
            log.info("道具扣除, 格子:{}, {} {}-{}={}, 原因:{}", itemGrid.getGrid(), item.toName(), hasNum, count, item.getCount(), reason);
            this.changeItemGrids.add(itemGrid);
        }
        return true;
    }

    @Override public String toString() {
        return "CostBagAction{" + player + '}';
    }
}
