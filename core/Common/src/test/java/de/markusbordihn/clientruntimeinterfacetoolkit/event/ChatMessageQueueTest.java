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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ChatMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ChatMessageQueueTest {

  private final ChatMessageQueue chatMessageQueue = new ChatMessageQueue();

  @Test
  @DisplayName("Drained messages become chat events that read back as the same message")
  void drainedMessagesBecomeChatEvents() {
    this.chatMessageQueue.offer("<Dev> hello", false);
    this.chatMessageQueue.offer("Burning", true);

    List<ToolkitEvent> events = this.chatMessageQueue.drain(7L, 120L);

    Assertions.assertEquals(2, events.size());
    Assertions.assertEquals(EventName.CHAT_MESSAGE_RECEIVED, events.get(0).name());
    Assertions.assertEquals(7L, events.get(0).sequence());
    Assertions.assertEquals(120L, events.get(0).gameTick());
    Assertions.assertEquals(
        new ChatMessage("<Dev> hello", false), ChatMessageQueue.messageOf(events.get(0).data()));
    Assertions.assertEquals(
        new ChatMessage("Burning", true), ChatMessageQueue.messageOf(events.get(1).data()));
    Assertions.assertEquals(List.of(), this.chatMessageQueue.drain(8L, 121L));
  }

  @Test
  @DisplayName("A full queue drops new messages and long texts are cut")
  void fullQueueDropsMessagesAndLongTextsAreCut() {
    for (int i = 0; i < ChatMessageQueue.MAX_QUEUED_MESSAGES; i++) {
      Assertions.assertTrue(this.chatMessageQueue.offer("line " + i, false));
    }
    Assertions.assertFalse(this.chatMessageQueue.offer("dropped", false));
    this.chatMessageQueue.drain(1L, null);

    this.chatMessageQueue.offer("x".repeat(ChatMessageQueue.MAX_TEXT_LENGTH + 10), false);

    Assertions.assertEquals(
        ChatMessageQueue.MAX_TEXT_LENGTH,
        ChatMessageQueue.messageOf(this.chatMessageQueue.drain(2L, null).get(0).data())
            .text()
            .length());
  }
}
