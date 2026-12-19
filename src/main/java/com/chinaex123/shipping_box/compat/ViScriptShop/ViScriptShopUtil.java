package com.chinaex123.shipping_box.compat.ViScriptShop;

import com.chinaex123.shipping_box.ShippingBox;
import net.minecraft.server.level.ServerPlayer;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * ViScriptShop 兼容工具类。
 * <p>
 * 通过反射机制与 ViScriptShop 模组进行交互，
 * 在不直接依赖该模组的情况下查询与增加玩家的虚拟货币。
 * 反射字段仅初始化一次，并通过标志位控制避免重复检测。
 */
public class ViScriptShopUtil {

    /** ViScriptShop 服务工具类引用，为 null 表示模组不可用 */
    private static Class<?> viScriptShopClass = null;
    /** 查询玩家余额的方法引用 */
    private static java.lang.reflect.Method getMoneyMethod = null;
    /** 给玩家添加货币的方法引用 */
    private static java.lang.reflect.Method addMoneyMethod = null;
    /** 是否已完成反射初始化检查 */
    private static boolean viScriptShopChecked = false;

    /**
     * 初始化 ViScriptShop 反射相关字段。
     * <p>
     * 通过反射获取 ViScriptShop 的类和方法引用，避免直接依赖。
     * 该方法只执行一次，通过 viScriptShopChecked 标志位控制。
     */
    private static void initViScriptShopReflection() {
        if (viScriptShopChecked) return;

        try {
            // 通过反射获取 ViScriptShop 服务工具类
            viScriptShopClass = Class.forName("com.viscriptshop.util.ViScriptShopServerUtil");
            // 获取查询玩家余额的方法
            getMoneyMethod = viScriptShopClass.getMethod("getMoney", ServerPlayer.class);
            // 获取给玩家添加货币的方法
            addMoneyMethod = viScriptShopClass.getMethod("addMoney", ServerPlayer.class, double.class);
        } catch (Exception e) {
            ShippingBox.LOGGER.warn("[ViScriptShopUtil] ViScriptShop 反射初始化失败: {}", e.getMessage());
            viScriptShopClass = null;
            // 初始化失败时不置位，允许后续调用重试
            return;
        }
        viScriptShopChecked = true;
    }

    /**
     * 给玩家添加虚拟货币。
     * <p>
     * 反射调用失败或模组不可用时返回 false。
     *
     * @param player 服务器玩家
     * @param amount 要添加的金额
     * @return 是否成功
     */
    public static boolean addMoney(ServerPlayer player, double amount) {
        initViScriptShopReflection();
        if (viScriptShopClass == null) return false;

        try {
            addMoneyMethod.invoke(null, player, amount);
            return true;
        } catch (Exception e) {
            ShippingBox.LOGGER.warn("[ViScriptShopUtil] addMoney 反射调用失败: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 获取玩家虚拟货币余额。
     * <p>
     * 反射调用失败或模组不可用时返回 0。
     *
     * @param player 服务器玩家
     * @return 余额
     */
    public static double getMoney(ServerPlayer player) {
        initViScriptShopReflection();
        if (viScriptShopClass == null) return 0;

        try {
            Object result = getMoneyMethod.invoke(null, player);
            return result instanceof Number number ? number.doubleValue() : 0;
        } catch (Exception e) {
            ShippingBox.LOGGER.warn("[ViScriptShopUtil] getMoney 反射调用失败: {}", e.getMessage(), e);
            return 0;
        }
    }

    /**
     * 将货币数值格式化为最多保留两位小数的字符串。
     * <p>
     * 按四舍五入保留到小数点后两位并去掉末尾的零：
     * {@code 100} 显示为 {@code 100}，{@code 12.5} 显示为 {@code 12.5}，
     * {@code 12.345} 显示为 {@code 12.35}。
     *
     * @param amount 货币数值
     * @return 格式化后的文本
     */
    public static String formatMoney(double amount) {
        if (!Double.isFinite(amount)) return "0";
        return formatDecimal(BigDecimal.valueOf(amount));
    }

    /**
     * 计算余额动画在指定步数时显示的余额文本。
     *
     * @param startBalance 动画开始时的余额
     * @param totalValue   本次增加的总金额
     * @param currentStep  当前动画步数
     * @param maxSteps     最大动画步数
     * @return 格式化后的当前余额文本
     */
    public static String formatAnimatedBalance(double startBalance, double totalValue, int currentStep, int maxSteps) {
        if (!Double.isFinite(startBalance) || !Double.isFinite(totalValue) || maxSteps <= 0) {
            return formatMoney(startBalance);
        }
        BigDecimal start = BigDecimal.valueOf(startBalance);
        BigDecimal total = BigDecimal.valueOf(totalValue);
        if (currentStep >= maxSteps) {
            return formatDecimal(start.add(total));
        }
        BigDecimal current = start.add(
                total.multiply(BigDecimal.valueOf(currentStep))
                        .divide(BigDecimal.valueOf(maxSteps), 6, RoundingMode.HALF_UP));
        return formatDecimal(current);
    }

    private static String formatDecimal(BigDecimal value) {
        if (value.signum() == 0) return "0";
        BigDecimal rounded = value.setScale(2, RoundingMode.HALF_UP);
        if (rounded.signum() == 0) return "0";
        return rounded.stripTrailingZeros().toPlainString();
    }

    /**
     * 检查 ViScriptShop 是否可用。
     *
     * @return 是否可用
     */
    public static boolean isAvailable() {
        initViScriptShopReflection();
        return viScriptShopClass != null;
    }
}