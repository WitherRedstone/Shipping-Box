package com.chinaex123.shipping_box.compat.ViScriptShop;

import net.minecraft.server.level.ServerPlayer;

/**
 * 货币提供者接口。
 * <p>
 * 用于统一不同模组的虚拟货币系统，屏蔽底层实现差异。
 * 各兼容实现只需提供增减、查询与设置货币的方法，
 * 上层售货箱逻辑即可通过本接口统一调用。
 */
public interface ICurrencyProvider {

    /**
     * 给玩家增加货币。
     *
     * @param player 目标玩家
     * @param amount 增加的货币数量
     */
    void addMoney(ServerPlayer player, double amount);

    /**
     * 获取玩家当前货币数量。
     *
     * @param player 目标玩家
     * @return 玩家的货币数量
     */
    double getMoney(ServerPlayer player);

    /**
     * 设置玩家货币数量。
     *
     * @param player 目标玩家
     * @param amount 要设置的货币数量
     */
    void setMoney(ServerPlayer player, double amount);

    /**
     * 从玩家扣除货币。
     *
     * @param player 目标玩家
     * @param amount 要扣除的货币数量
     * @return 实际扣除的货币数量（可能小于请求的数量）
     */
    double removeMoney(ServerPlayer player, double amount);
}