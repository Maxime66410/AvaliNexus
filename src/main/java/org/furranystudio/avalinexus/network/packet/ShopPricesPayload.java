/**
 * File: ShopPricesPayload.java
 * Author: Maxime66410
 * Created: 2026-12-23
 * Last Modified: 2026-12-23
 */
package org.furranystudio.avalinexus.network.packet;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.furranystudio.avalinexus.AvaliNexus;

import java.util.List;

public record ShopPricesPayload(int entityId, List<Integer> prices) implements CustomPacketPayload {

    public static final Type<ShopPricesPayload> TYPE = new Type<>(AvaliNexus.id("shop_prices"));
    public static final StreamCodec<ByteBuf, ShopPricesPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, ShopPricesPayload::entityId,
        ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), ShopPricesPayload::prices,
        ShopPricesPayload::new);

    @Override
    public Type<ShopPricesPayload> type() {
        return TYPE;
    }
}
