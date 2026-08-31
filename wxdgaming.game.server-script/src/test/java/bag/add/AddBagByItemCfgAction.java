package bag.add;

import bag.Reason;
import bag.build.ItemBuildAction;
import lombok.Getter;
import wxdgaming.game.server.bean.bag.ItemBag;
import wxdgaming.game.server.bean.goods.ItemCfg;
import wxdgaming.game.server.bean.role.Player;

import java.util.List;

/**
 * 根据道具表配置id添加道具处理器
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-27 16:09
 **/
@Getter
public class AddBagByItemCfgAction extends AddBagByItemAction {

    public AddBagByItemCfgAction(Player player, ItemBag itemBag, ItemCfg itemCfg, Reason reason) {
        this(player, itemBag, List.of(itemCfg), reason);
    }

    public AddBagByItemCfgAction(Player player, ItemBag itemBag, List<ItemCfg> itemCfgs, Reason reason) {
        this(player, itemBag, new ItemBuildAction(itemCfgs), reason);
    }

    public AddBagByItemCfgAction(Player player, ItemBag itemBag, ItemBuildAction itemBuildAction, Reason reason) {
        super(player, itemBag, itemBuildAction.newItems(), reason);
    }

}
