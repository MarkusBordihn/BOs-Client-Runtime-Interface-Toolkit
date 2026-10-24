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

package de.markusbordihn.clientruntimeinterfacetoolkit.event;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ChatMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public final class ChatMessageQueue {

  public static final int MAX_QUEUED_MESSAGES = 64;
  public static final int MAX_TEXT_LENGTH = 1024;

  static final String FIELD_TEXT = "text";
  static final String FIELD_OVERLAY = "overlay";

  private final BlockingQueue<ChatMessage> queuedMessages =
      new ArrayBlockingQueue<>(MAX_QUEUED_MESSAGES);

  public static ChatMessage messageOf(JsonObject data) {
    return new ChatMessage(
        data.get(FIELD_TEXT).getAsString(), data.get(FIELD_OVERLAY).getAsBoolean());
  }

  private static JsonObject dataOf(ChatMessage message) {
    JsonObject data = new JsonObject();
    data.addProperty(FIELD_TEXT, message.text());
    data.addProperty(FIELD_OVERLAY, message.overlay());
    return data;
  }

  public boolean offer(String text, boolean overlay) {
    return this.queuedMessages.offer(
        new ChatMessage(text.substring(0, Math.min(text.length(), MAX_TEXT_LENGTH)), overlay));
  }

  public List<ToolkitEvent> drain(long sequence, Long gameTick) {
    if (this.queuedMessages.isEmpty()) {
      return List.of();
    }

    List<ChatMessage> drained = new ArrayList<>();
    this.queuedMessages.drainTo(drained);
    return drained.stream()
        .map(
            message ->
                new ToolkitEvent(
                    EventName.CHAT_MESSAGE_RECEIVED, sequence, gameTick, dataOf(message), false))
        .toList();
  }
}
