package bag.add;

import bag.Reason;
import lombok.Getter;
import wxdgaming.game.server.bean.bag.ItemBag;
import wxdgaming.game.server.bean.goods.Item;
import wxdgaming.game.server.bean.role.Player;

import java.util.List;

/**
 * 根据道具表配置id添加道具处理器
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-27 16:09
 **/
@Getter
public class AddBagByItemAction extends AddBagAction {

    private final List<Item> items;

    public AddBagByItemAction(Player player, ItemBag itemBag, Item item, Reason reason) {
        this(player, itemBag, List.of(item), reason);
    }

    public AddBagByItemAction(Player player, ItemBag itemBag, List<Item> items, Reason reason) {
        super(player, itemBag, reason);
        this.items = items;
    }

    @Override public void exe() {
        addItem(items);
    }

    /**
     * 整单检查，当前背包格子是否足够放置本次要添加的全部道具
     * <p> 供外部调用，只读检查，不修改背包任何数据
     *
     * @return true: 格子不足（背包放不下）；false: 格子足够
     */
    @Override public boolean checkFull() {
        return checkFull(items);
    }

}
