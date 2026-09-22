/*
 * Copyright 2026 Markus Bordihn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package de.markusbordihn.clientruntimeinterfacetoolkit.coop;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record CoopPayloadMessage(byte[] payload) implements CustomPacketPayload {

  public static final Type<CoopPayloadMessage> TYPE =
      new Type<>(
          ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, CoopProtocol.CHANNEL_PATH));

  public static final StreamCodec<FriendlyByteBuf, CoopPayloadMessage> STREAM_CODEC =
      StreamCodec.of(CoopPayloadMessage::encode, CoopPayloadMessage::decode);

  private static CoopPayloadMessage decode(FriendlyByteBuf buffer) {
    return new CoopPayloadMessage(buffer.readByteArray(CoopProtocol.MAX_PAYLOAD_BYTES));
  }

  private static void encode(FriendlyByteBuf buffer, CoopPayloadMessage message) {
    buffer.writeByteArray(message.payload());
  }

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }
}
