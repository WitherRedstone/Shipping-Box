package com.chinaex123.shipping_box.network;

import com.chinaex123.shipping_box.ShippingBox;
import com.chinaex123.shipping_box.web.WebEditorLocalServer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import java.awt.*;
import java.net.URI;

/**
 * 启动本地 Web 编辑器数据包（服务端→客户端）。
 * <p>
 * 当玩家执行 {@code /shipping_box web} 命令时，服务端发送此数据包
 * 通知客户端在本地启动 Web 编辑器 HTTP 服务器。
 * 客户端收到后会在本地绑定端口并打开默认浏览器访问编辑器界面。
 * 使用安全令牌验证请求，防止未授权访问。
 */
public record PacketStartLocalWebEditor(String token) implements CustomPacketPayload {

    /** 网络包类型标识 */
    public static final Type<PacketStartLocalWebEditor> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(ShippingBox.MOD_ID, "start_local_web_editor")
    );

    /** 网络包编解码器，仅携带访问令牌字段 */
    public static final StreamCodec<FriendlyByteBuf, PacketStartLocalWebEditor> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, PacketStartLocalWebEditor::token,
            PacketStartLocalWebEditor::new
    );

    /**
     * 获取网络包类型。
     *
     * @return 网络包类型标识
     */
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Web 编辑器允许的端口范围 */
    private static final int PORT_MIN = 38888;
    private static final int PORT_MAX = 38950;

    /**
     * 处理启动本地 Web 编辑器请求。
     * <p>
     * 在主线程中使用访问令牌启动本地 Web 编辑器服务；
     * 启动失败时向玩家显示错误消息，成功后向玩家发送访问链接，
     * 并根据操作系统调用系统命令以默认浏览器打开该链接。
     *
     * @param packet  数据包
     * @param context 上下文
     */
    public static void handle(PacketStartLocalWebEditor packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            // token 非空校验：拒绝空 token 数据包
            String token = packet.token();
            if (token == null || token.isBlank()) {
                return;
            }

            String url;
            try {
                url = WebEditorLocalServer.start(token);
            } catch (Throwable e) {
                context.player().sendSystemMessage(
                        Component.translatable(
                                "message.shipping_box.web_editor.start_failed",
                                e.getMessage() == null ? "" : e.getMessage()
                        )
                );
                return;
            }

            // 安全校验通过后，生成可点击链接；未通过则降级为纯文本
            MutableComponent link;
            if (isSafeLocalhostUrl(url)) {
                link = Component.literal(url)
                        .withStyle(Style.EMPTY
                                .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url))
                                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                        Component.translatable("command.shipping_box.web.started")
                                ))
                        );
            } else {
                link = Component.literal(url);
            }

            context.player().sendSystemMessage(
                    Component.translatable("message.shipping_box.web_editor.url_prefix")
                            .append(link)
            );
        }).exceptionally(e -> null);
    }

    /**
     * 严格校验 URL 是否指向本地安全目标。
     * 白名单：仅 http 协议 + localhost 主机 + 指定端口范围 + 根路径。
     * 防止恶意服务器注入 file://、javascript:、外部域名、命令行参数等攻击。
     */
    private static boolean isSafeLocalhostUrl(String url) {
        try {
            URI uri = URI.create(url);

            // 协议白名单：只允许 http
            String scheme = uri.getScheme();
            if (scheme == null || !scheme.equalsIgnoreCase("http")) {
                return false;
            }

            // Host 白名单：只允许 localhost / 127.0.0.1
            String host = uri.getHost();
            if (host == null) {
                return false;
            }
            String lowerHost = host.toLowerCase();
            if (!lowerHost.equals("localhost") && !host.equals("127.0.0.1")) {
                return false;
            }

            // 端口白名单：只允许 Web 编辑器端口范围
            int port = uri.getPort();
            if (port < PORT_MIN || port > PORT_MAX) {
                return false;
            }

            // 路径白名单：只允许根路径或空路径（防止路径遍历）
            String path = uri.getPath();
            return path == null || path.isEmpty() || path.equals("/");
        } catch (IllegalArgumentException | NullPointerException e) {
            return false;
        }
    }
}