package bag.add;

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
 * 添加道具的处理基类
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-27 16:10
 **/
@Slf4j
@Getter
public abstract class AddBagAction {

    protected final Player player;
    protected final ItemBag itemBag;
    /** 操作原因 */
    protected final Reason reason;
    /** 成功放入格子的 */
    protected final List<ItemGrid> successItemGrids = new ArrayList<>();
    /** 成功累加的货币变化量 <cfgId, 变化量> */
    protected final Map<Integer, Long> successCurrencies = new LinkedHashMap<>();
    /** 由于背包满了无法放入背包的道具，应该通过邮件发放 */
    protected final List<Item> errorItems = new ArrayList<>();
    protected boolean success = false;

    public AddBagAction(Player player, ItemBag itemBag, Reason reason) {
        this.player = player;
        this.itemBag = itemBag;
        this.reason = reason;
    }

    public abstract void exe();

    /**
     * 整单检查，当前背包格子是否足够放置本次要添加的全部道具
     * <p> 供外部调用，只读检查，不修改背包任何数据
     * <p> 校验通过后再调用 exe() 执行添加
     * <p> 由各实现类实现各自的检查逻辑
     *
     * @return true: 格子不足（背包放不下）；false: 格子足够
     */
    public abstract boolean checkFull();

    // ==================== 对外提供的只读校验接口 ====================

    /**
     * 检查指定道具列表全部放入后，背包格子是否放得下
     * <p> 只读检查，不修改背包任何数据
     * <p> 叠加规则与 addItem 保持一致：cfgId 一致 && 绑定状态一致 && 过期时间一致，且格子未满
     *
     * @param itemList 待添加的道具列表
     * @return true: 格子不足（背包放不下）；false: 格子足够
     */
    protected boolean checkFull(List<Item> itemList) {
        int needGrid = calcNeedNewGrid(itemList);
        int freeGrid = this.itemBag.freeGrid();
        boolean full = freeGrid < needGrid;
        if (full) {
            log.error("背包变更 背包格子不足, 需要新增:{} 个格子, 当前剩余:{}, 原因:{}", needGrid, freeGrid, reason);
        }
        return full;
    }

    /**
     * 计算这批道具全部叠加后，需要占用的新增格子数
     * <p> 只读计算，不修改背包任何数据
     * <p> 叠加规则与 addItem 保持一致：cfgId 一致 && 绑定状态一致 && 过期时间一致，且格子未满
     *
     * @param itemList 待添加的道具列表
     * @return 需要的新增格子数
     */
    private int calcNeedNewGrid(List<Item> itemList) {
        int needGrid = 0;
        for (Item newItem : itemList) {
            QItem qItem = newItem.qItem();
            if (qItem == null) continue;
            if (qItem.getItemType() == ItemTypeConst.Currency.getType()) continue;/* 货币不占格子 */
            int maxCount = qItem.getMaxCount();
            long count = newItem.getCount();

            /* 1. 先模拟叠加到已有格子，计算可吸收的数量 */
            List<ItemGrid> itemGrids = this.itemBag.itemGridListByCfgId(newItem.getCfgId());
            for (ItemGrid itemGrid : itemGrids) {
                if (count < 1) break;
                Item value = itemGrid.getItem();
                if (value.isBind() != newItem.isBind()) continue;/* 绑定状态一致 */
                if (value.getExpireTime() != newItem.getExpireTime()) continue;/* 过期时间一致 */
                long oldCount = value.getCount();
                if (!(oldCount < maxCount || maxCount == 0)) continue;/* 有叠加空间 */
                if (maxCount == 0) {
                    /* 无叠加上限，全部吸收 */
                    count = 0;
                    break;
                }
                long canAdd = maxCount - oldCount;
                if (canAdd >= count) {
                    count = 0;
                    break;
                }
                count -= canAdd;
            }

            /* 2. 剩余部分按叠加上限拆分，计算需要的新增格子数 */
            if (count < 1) continue;
            if (maxCount > 0) {
                needGrid += (count + maxCount - 1) / maxCount;
            } else {
                /* 无叠加上限但此前未被吸收，按一个格子计算 */
                needGrid += 1;
            }
        }
        return needGrid;
    }

    protected void addItem(List<Item> itemList) {
        for (Item item : itemList) {
            addItem(item);
        }
    }

    /**
     * 添加道具到背包，处理道具叠加
     * <p> 叠加条件：cfgId 一致 && 绑定状态一致 && 过期时间一致，且格子未满
     * <p> 叠加不完的剩余部分放入新格子，背包已满则记录到 errorItems
     *
     * @param newItem 新道具
     */
    protected void addItem(Item newItem) {
        QItem qItem = newItem.qItem();
        if (qItem == null) {
            log.error("背包变更 道具配置不存在, cfgId:{}", newItem.getCfgId());
            this.errorItems.add(newItem);
            return;
        }
        /* 货币道具：不占背包格子，直接累加到货币表 */
        if (qItem.getItemType() == ItemTypeConst.Currency.getType()) {
            long oldCount = this.itemBag.getCurrencyMap().getOrDefault(newItem.getCfgId(), 0L);
            long newCount = Math.addExact(oldCount, newItem.getCount());
            this.itemBag.getCurrencyMap().put(newItem.getCfgId(), newCount);
            this.successCurrencies.merge(newItem.getCfgId(), newItem.getCount(), Math::addExact);
            log.info("背包变更 货币增加, cfgId:{}, {}+{}={}, 原因:{}", newItem.getCfgId(), oldCount, newItem.getCount(), newCount, reason);
            return;
        }
        int maxCount = qItem.getMaxCount();
        long count = newItem.getCount();

        /* 1. 先尝试叠加到已有格子 */
        List<ItemGrid> itemGrids = this.itemBag.itemGridListByCfgId(newItem.getCfgId());
        for (ItemGrid itemGrid : itemGrids) {
            if (count < 1) break;
            Item value = itemGrid.getItem();
            if (value.isBind() != newItem.isBind()) continue;/* 绑定状态一致 */
            if (value.getExpireTime() != newItem.getExpireTime()) continue;/* 过期时间一致 */
            long oldCount = value.getCount();
            if (!(oldCount < maxCount || maxCount == 0)) continue;/* 有叠加空间 */
            if (maxCount > 0 && oldCount + count > maxCount) {
                long addChange = maxCount - oldCount;
                count -= addChange;
                value.setCount(maxCount);
                log.info(
                        "背包变更 道具叠加, 格子:{}, {} {}+{}={}, 原因:{}",
                        itemGrid.getGrid(), value.toName(), oldCount, addChange, value.getCount(), reason
                );
            } else {
                value.setCount(oldCount + count);
                log.info(
                        "背包变更 道具叠加, 格子:{}, {} {}+{}={}, 原因:{}",
                        itemGrid.getGrid(), value.toName(), oldCount, count, value.getCount(), reason
                );
                count = 0;
            }
            /*成功有变化的格子*/
            this.successItemGrids.add(itemGrid);
        }

        /* 2. 叠加剩余的放入新格子 */
        newItem.setCount(count);
        if (count > 0) {
            ItemGrid itemGrid = this.itemBag.add(newItem);
            if (itemGrid == null) {
                log.error("背包变更 添加道具失败, 背包已满, 道具:{}, 数量:{}, 原因:{}", newItem.toName(), newItem.getCount(), reason);
                this.errorItems.add(newItem);
            } else {
                log.info("背包变更 道具添加, 新格子:{}, 道具:{}, 数量:{}, 原因:{}", itemGrid.getGrid(), newItem.toName(), newItem.getCount(), reason);
                this.successItemGrids.add(itemGrid);
            }
        }
    }

    @Override public String toString() {
        return "AddItemAction{" + player + '}';
    }
}
