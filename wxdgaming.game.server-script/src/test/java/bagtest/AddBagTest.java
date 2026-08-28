package bagtest;

import bag.Reason;
import bag.add.AddBagByItemAction;
import bag.add.AddBagByItemCfgAction;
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

/**
 * 添加背包流程测试
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-27
 **/
@Slf4j
public class AddBagTest {

    /** 强化石: 可叠加, maxCount=99 */
    private static final int STRENGTH_STONE = 100001;
    /** 武器: 不可叠加, maxCount=1 */
    private static final int WEAPON = 10001;
    /** 钻石: 货币, itemType=1 */
    private static final int DIAMOND = 1;
    /** 金币: 货币, itemType=1 */
    private static final int GOLD = 3;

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

    /** 按配置添加道具 */
    @Test
    public void addByCfg() {
        List<ItemCfg> itemCfgs = List.of(
                ItemCfg.builder().cfgId(STRENGTH_STONE).num(50).build(),
                ItemCfg.builder().cfgId(WEAPON).num(1).build()
        );
        AddBagByItemCfgAction action = new AddBagByItemCfgAction(player, itemBag, itemCfgs, REASON);
        Assertions.assertFalse(action.checkFull(), "背包格子应足够");
        action.exe();
        Assertions.assertTrue(action.getErrorItems().isEmpty(), "不应有失败道具");
        Assertions.assertEquals(50, itemBag.itemCountByCfgId(STRENGTH_STONE));
        Assertions.assertEquals(1, itemBag.itemCountByCfgId(WEAPON));
        Assertions.assertEquals(2, action.getSuccessItemGrids().size());
        log.info(
                "添加完成, 强化石:{}, 武器:{}, 成功格子:{}",
                itemBag.itemCountByCfgId(STRENGTH_STONE), itemBag.itemCountByCfgId(WEAPON), action.getSuccessItemGrids().size()
        );
    }

    /** 相同配置道具叠加到同一格子 */
    @Test
    public void addStack() {
        new AddBagByItemCfgAction(player, itemBag, List.of(ItemCfg.builder().cfgId(STRENGTH_STONE).num(50).build()), REASON).exe();
        new AddBagByItemCfgAction(player, itemBag, List.of(ItemCfg.builder().cfgId(STRENGTH_STONE).num(30).build()), REASON).exe();
        Assertions.assertEquals(80, itemBag.itemCountByCfgId(STRENGTH_STONE));
        List<ItemGrid> grids = itemBag.itemGridListByCfgId(STRENGTH_STONE);
        Assertions.assertEquals(1, grids.size(), "应叠加到同一格子");
        Assertions.assertEquals(80, grids.get(0).getItem().getCount());
        log.info("叠加结果: 格子:{}, 数量:{}", grids.get(0).getGrid(), grids.get(0).getItem().getCount());
    }

    /** 超过叠加上限自动拆分格子 */
    @Test
    public void addStackSplit() {
        new AddBagByItemCfgAction(player, itemBag, List.of(ItemCfg.builder().cfgId(STRENGTH_STONE).num(200).build()), REASON).exe();
        Assertions.assertEquals(200, itemBag.itemCountByCfgId(STRENGTH_STONE));
        List<ItemGrid> grids = itemBag.itemGridListByCfgId(STRENGTH_STONE);
        Assertions.assertEquals(3, grids.size(), "200 个强化石应拆分为 3 格(99+99+2)");
        log.info("拆分结果: {}", grids.stream().map(grid -> grid.getItem().getCount()).toList());
    }

    /** 背包格子不足时 checkFull 判定, 不允许操作 */
    @Test
    public void checkFull() {
        ItemBag smallBag = new ItemBag(2).resetGrid();
        player.getBagPack().getBagMap().put(BagType.Bag, smallBag);

        AddBagByItemCfgAction before = new AddBagByItemCfgAction(player, smallBag, List.of(ItemCfg.builder().cfgId(WEAPON).num(1).build()), REASON);
        Assertions.assertFalse(before.checkFull(), "空背包放 1 把武器应足够");
        before.exe();

        AddBagByItemCfgAction action = new AddBagByItemCfgAction(player, smallBag, List.of(ItemCfg.builder().cfgId(WEAPON).num(1).build()), REASON);
        Assertions.assertFalse(action.checkFull(), "还有 1 个空格子, 应足够");
        action.exe();

        AddBagByItemCfgAction full = new AddBagByItemCfgAction(player, smallBag, List.of(ItemCfg.builder().cfgId(WEAPON).num(1).build()), REASON);
        Assertions.assertTrue(full.checkFull(), "背包已满, 应判定格子不足");
        log.info("背包已满, 剩余格子:{}", smallBag.freeGrid());
    }

    /** 背包满时, 放不下的道具进入 errorItems */
    @Test
    public void addFullErrorItems() {
        ItemBag smallBag = new ItemBag(2).resetGrid();
        player.getBagPack().getBagMap().put(BagType.Bag, smallBag);
        List<ItemCfg> itemCfgs = List.of(
                ItemCfg.builder().cfgId(WEAPON).num(1).build(),
                ItemCfg.builder().cfgId(WEAPON).num(1).build(),
                ItemCfg.builder().cfgId(WEAPON).num(1).build()
        );
        AddBagByItemCfgAction action = new AddBagByItemCfgAction(player, smallBag, itemCfgs, REASON);
        action.exe();
        Assertions.assertEquals(1, action.getErrorItems().size(), "第 3 把武器应进入失败列表");
        Assertions.assertEquals(2, smallBag.itemCountByCfgId(WEAPON));
        Assertions.assertEquals(0, smallBag.freeGrid());
        log.info("添加结果: 背包武器:{}, 失败道具:{}", smallBag.itemCountByCfgId(WEAPON), action.getErrorItems().size());
    }

    /** 直接通过道具对象添加 */
    @Test
    public void addByItem() {
        Item item = new Item();
        item.setUid(100);
        item.setCfgId(WEAPON);
        item.setBind(false);
        item.setCount(1);
        AddBagByItemAction action = new AddBagByItemAction(player, itemBag, List.of(item), REASON);
        Assertions.assertFalse(action.checkFull(), "背包格子应足够");
        action.exe();
        Assertions.assertTrue(action.getErrorItems().isEmpty());
        Assertions.assertEquals(1, itemBag.itemCountByCfgId(WEAPON));
        log.info("添加完成, 武器数量:{}", itemBag.itemCountByCfgId(WEAPON));
    }

    /** 添加货币: 不占格子, 累加到 currencyMap */
    @Test
    public void addCurrency() {
        List<ItemCfg> itemCfgs = List.of(
                ItemCfg.builder().cfgId(DIAMOND).num(500).build(),
                ItemCfg.builder().cfgId(GOLD).num(1000).build()
        );
        AddBagByItemCfgAction action = new AddBagByItemCfgAction(player, itemBag, itemCfgs, REASON);
        Assertions.assertFalse(action.checkFull(), "货币不占格子, 应判定格子足够");
        action.exe();
        Assertions.assertTrue(action.getErrorItems().isEmpty(), "不应有失败道具");
        Assertions.assertTrue(action.getSuccessItemGrids().isEmpty(), "货币不应占用背包格子");
        Assertions.assertEquals(500, itemBag.itemCountByCfgId(DIAMOND));
        Assertions.assertEquals(1000, itemBag.itemCountByCfgId(GOLD));
        Assertions.assertEquals(500, action.getSuccessCurrencies().get(DIAMOND));
        Assertions.assertEquals(1000, action.getSuccessCurrencies().get(GOLD));
        Assertions.assertEquals(20, itemBag.freeGrid(), "货币不占格子, 空格数量不变");
        log.info(
                "货币添加完成, 钻石:{}, 金币:{}, 成功格子:{}",
                itemBag.itemCountByCfgId(DIAMOND), itemBag.itemCountByCfgId(GOLD), action.getSuccessItemGrids().size()
        );
    }

    /** 货币叠加: 多次添加累加到同一货币 */
    @Test
    public void addCurrencyStack() {
        new AddBagByItemCfgAction(player, itemBag, List.of(ItemCfg.builder().cfgId(GOLD).num(300).build()), REASON).exe();
        new AddBagByItemCfgAction(player, itemBag, List.of(ItemCfg.builder().cfgId(GOLD).num(700).build()), REASON).exe();
        Assertions.assertEquals(1000, itemBag.itemCountByCfgId(GOLD));
        Assertions.assertEquals(20, itemBag.freeGrid(), "货币不占格子");
        log.info("货币叠加结果, 金币:{}", itemBag.itemCountByCfgId(GOLD));
    }

    /** 背包满时货币照常入账, 不进 errorItems */
    @Test
    public void addCurrencyFullBag() {
        ItemBag smallBag = new ItemBag(2).resetGrid();
        player.getBagPack().getBagMap().put(BagType.Bag, smallBag);
        new AddBagByItemCfgAction(player, smallBag, List.of(ItemCfg.builder().cfgId(WEAPON).num(2).build()), REASON).exe();

        AddBagByItemCfgAction action = new AddBagByItemCfgAction(player, smallBag, List.of(ItemCfg.builder().cfgId(GOLD).num(1000).build()), REASON);
        action.exe();
        Assertions.assertTrue(action.getErrorItems().isEmpty(), "背包满时货币也应正常入账");
        Assertions.assertEquals(1000, smallBag.itemCountByCfgId(GOLD));
        Assertions.assertEquals(0, smallBag.freeGrid());
        log.info("背包满时货币入账, 金币:{}", smallBag.itemCountByCfgId(GOLD));
    }

    /** 混合添加: 一次操作同时添加道具和货币, 各走各的通道 */
    @Test
    public void addMixed() {
        List<ItemCfg> itemCfgs = List.of(
                ItemCfg.builder().cfgId(STRENGTH_STONE).num(100).build(),
                ItemCfg.builder().cfgId(WEAPON).num(1).build(),
                ItemCfg.builder().cfgId(DIAMOND).num(500).build(),
                ItemCfg.builder().cfgId(GOLD).num(1000).build()
        );
        AddBagByItemCfgAction action = new AddBagByItemCfgAction(player, itemBag, itemCfgs, REASON);
        Assertions.assertFalse(action.checkFull(), "格子应足够");
        action.exe();
        Assertions.assertTrue(action.getErrorItems().isEmpty(), "不应有失败道具");
        /* 道具走格子: 强化石 100 拆 2 格(99+1), 武器 1 格, 共 3 格 */
        Assertions.assertEquals(100, itemBag.itemCountByCfgId(STRENGTH_STONE));
        Assertions.assertEquals(1, itemBag.itemCountByCfgId(WEAPON));
        Assertions.assertEquals(3, action.getSuccessItemGrids().size(), "强化石 2 格 + 武器 1 格");
        /* 货币走 currencyMap */
        Assertions.assertEquals(500, itemBag.itemCountByCfgId(DIAMOND));
        Assertions.assertEquals(1000, itemBag.itemCountByCfgId(GOLD));
        Assertions.assertEquals(500, action.getSuccessCurrencies().get(DIAMOND));
        Assertions.assertEquals(1000, action.getSuccessCurrencies().get(GOLD));
        Assertions.assertEquals(17, itemBag.freeGrid(), "20 格 - 3 格 = 17");
        log.info(
                "混合添加完成, 强化石:{}, 武器:{}, 钻石:{}, 金币:{}, 空格:{}",
                itemBag.itemCountByCfgId(STRENGTH_STONE), itemBag.itemCountByCfgId(WEAPON),
                itemBag.itemCountByCfgId(DIAMOND), itemBag.itemCountByCfgId(GOLD), itemBag.freeGrid()
        );
    }

}
