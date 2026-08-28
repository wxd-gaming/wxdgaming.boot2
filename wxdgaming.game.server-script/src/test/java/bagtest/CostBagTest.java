package bagtest;

import bag.Reason;
import bag.add.AddBagByItemAction;
import bag.add.AddBagByItemCfgAction;
import bag.cost.CostBagByItemAction;
import bag.cost.CostBagByItemCfgAction;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import wxdgaming.boot2.starter.excel.store.DataRepository;
import wxdgaming.boot2.starter.excel.store.DataRepositoryProperties;
import wxdgaming.game.cfg.QItemTable;
import wxdgaming.game.cfg.bean.QItem;
import wxdgaming.game.message.bag.BagType;
import wxdgaming.game.server.bean.bag.ItemBag;
import wxdgaming.game.server.bean.goods.Item;
import wxdgaming.game.server.bean.goods.ItemCfg;
import wxdgaming.game.server.bean.goods.ItemGrid;
import wxdgaming.game.server.bean.role.Player;

import java.util.List;
import java.util.Map;

/**
 * 扣除背包流程测试
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-27
 **/
@Slf4j
public class CostBagTest {

    /** 强化石: 可叠加, maxCount=99 */
    private static final int STRENGTH_STONE = 100001;
    /** 武器: 不可叠加, maxCount=1 */
    private static final int WEAPON = 10001;

    /** 测试操作原因 */
    private static final Reason REASON = Reason.of("测试原因");

    Player player;
    ItemBag itemBag;

    @BeforeAll
    public static void beforeAll() {
        /* 初始化配置数据仓库, 加载 cfg_json 目录下的配置 */
        if (DataRepository.getIns() == null) {
            DataRepositoryProperties properties = new DataRepositoryProperties();
            properties.setPath("../cfg_json");
            properties.setScan("wxdgaming.game.cfg");
            new DataRepository(properties);
        }
        QItem qItem = DataRepository.getIns().dataTable(QItemTable.class, STRENGTH_STONE);
        Assertions.assertNotNull(qItem, "强化石配置加载失败, 请检查 cfg_json 路径");
        log.info("配置加载完成, 强化石:{}, maxCount:{}", qItem.getName(), qItem.getMaxCount());
    }

    @BeforeEach
    public void setUp() {
        player = new Player();
        player.setUid(1);
        itemBag = new ItemBag(20).resetGrid();
        player.getBagPack().getBagMap().put(BagType.Bag, itemBag);
    }

    /** 先添加后按配置扣除 */
    @Test
    public void costByCfg() {
        new AddBagByItemCfgAction(player, itemBag, List.of(ItemCfg.builder().cfgId(STRENGTH_STONE).num(100).build()), REASON).exe();
        Assertions.assertEquals(100, itemBag.itemCountByCfgId(STRENGTH_STONE));

        CostBagByItemCfgAction action = new CostBagByItemCfgAction(player, itemBag, List.of(ItemCfg.builder().cfgId(STRENGTH_STONE).num(30).build()), REASON);
        Assertions.assertTrue(action.checkCost(), "数量足够, 应检查通过");
        action.exe();
        Assertions.assertTrue(action.isSuccess(), "扣除应成功");
        Assertions.assertEquals(70, itemBag.itemCountByCfgId(STRENGTH_STONE));
        log.info("扣除完成, 剩余强化石:{}", itemBag.itemCountByCfgId(STRENGTH_STONE));
    }

    /** 跨格子扣除: 99+1 两个格子, 一次性扣 100 */
    @Test
    public void costAcrossGrids() {
        new AddBagByItemCfgAction(player, itemBag, List.of(ItemCfg.builder().cfgId(STRENGTH_STONE).num(100).build()), REASON).exe();
        List<ItemGrid> grids = itemBag.itemGridListByCfgId(STRENGTH_STONE);
        Assertions.assertEquals(2, grids.size(), "100 个强化石应占 2 格(99+1)");

        CostBagByItemCfgAction action = new CostBagByItemCfgAction(player, itemBag, List.of(ItemCfg.builder().cfgId(STRENGTH_STONE).num(100).build()), REASON);
        Assertions.assertTrue(action.checkCost());
        action.exe();
        Assertions.assertTrue(action.isSuccess(), "扣除应成功");
        Assertions.assertEquals(0, itemBag.itemCountByCfgId(STRENGTH_STONE));
        Assertions.assertEquals(2, action.getDelItemGrids().size(), "两个格子(99+1)都应被整格移除");
        Assertions.assertTrue(action.getChangeItemGrids().isEmpty(), "整格扣完, 不应有部分扣除的格子");
        log.info("跨格子扣除完成, 剩余:{}", itemBag.itemCountByCfgId(STRENGTH_STONE));
    }

    /** 数量不足时 checkCost 拦截, 扣除失败且数量不变 */
    @Test
    public void costNotEnough() {
        new AddBagByItemCfgAction(player, itemBag, List.of(ItemCfg.builder().cfgId(STRENGTH_STONE).num(50).build()), REASON).exe();
        Assertions.assertEquals(50, itemBag.itemCountByCfgId(STRENGTH_STONE));

        CostBagByItemCfgAction action = new CostBagByItemCfgAction(player, itemBag, List.of(ItemCfg.builder().cfgId(STRENGTH_STONE).num(80).build()), REASON);
        Assertions.assertFalse(action.checkCost(), "剩余 50 不足 80, 应检查失败");
        /* checkCost 失败时业务层应拦截, 不执行扣除 */
        if (action.checkCost()) {
            action.exe();
        }
        Assertions.assertEquals(50, itemBag.itemCountByCfgId(STRENGTH_STONE), "checkCost 失败时数量不应发生变化");
        log.info("checkCost 拦截扣除, 数量保持不变:{}", itemBag.itemCountByCfgId(STRENGTH_STONE));
    }

    /** 按指定格子 uid 整格扣除 */
    @Test
    public void costByUid() {
        new AddBagByItemCfgAction(player, itemBag, List.of(ItemCfg.builder().cfgId(WEAPON).num(3).build()), REASON).exe();
        Assertions.assertEquals(3, itemBag.itemCountByCfgId(WEAPON));

        ItemGrid firstGrid = itemBag.itemGridListByCfgId(WEAPON).get(0);
        long uid = firstGrid.getItem().getUid();

        CostBagByItemAction action = new CostBagByItemAction(player, itemBag, Map.of(uid, 1L), REASON);
        Assertions.assertTrue(action.checkCost(), "指定格子数量足够, 应检查通过");
        action.exe();
        Assertions.assertTrue(action.isSuccess(), "扣除应成功");
        Assertions.assertEquals(2, itemBag.itemCountByCfgId(WEAPON));
        Assertions.assertNull(itemBag.itemGridById(uid), "整格扣除后格子应移除");
        log.info("按 uid 扣除完成, uid:{}, 剩余武器:{}", uid, itemBag.itemCountByCfgId(WEAPON));
    }

    /** 指定格子数量不足时, 扣除失败且该格子不变 */
    @Test
    public void costByUidNotEnough() {
        Item item = new Item();
        item.setUid(200);
        item.setCfgId(WEAPON);
        item.setBind(false);
        item.setCount(1);
        new AddBagByItemAction(player, itemBag, List.of(item), REASON).exe();

        CostBagByItemAction action = new CostBagByItemAction(player, itemBag, Map.of(200L, 2L), REASON);
        Assertions.assertFalse(action.checkCost(), "格子只有 1 个, 扣 2 个应检查失败");
        long before = itemBag.itemCountByCfgId(WEAPON);
        action.exe();
        Assertions.assertFalse(action.isSuccess(), "扣除应失败");
        Assertions.assertEquals(before, itemBag.itemCountByCfgId(WEAPON), "失败时数量不应发生变化");
        Assertions.assertNotNull(itemBag.itemGridById(200), "失败时格子不应被移除");
        log.info("指定格子扣除失败, 数量保持不变:{}", itemBag.itemCountByCfgId(WEAPON));
    }

}
