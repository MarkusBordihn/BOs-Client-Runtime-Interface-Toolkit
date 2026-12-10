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

public final class CoopProtocol {

  public static final int VERSION = 6;
  public static final String CHANNEL_PATH = "coop";

  // Forge NetworkRegistry drops the whole connection on a mismatch, so only VERSION is raised.
  public static final String NETWORK_VERSION = "1";

  // Stays below the 32767 bytes of a vanilla serverbound custom payload packet.
  public static final int MAX_PAYLOAD_BYTES = 30 * 1024;
  public static final int MAX_STRING_BYTES = 256;
  public static final int MAX_NBT_BYTES = 16 * 1024;
  public static final int MAX_CAPABILITIES = 16;
  public static final int MAX_REQUESTS_PER_SECOND = 10;
  public static final long REQUEST_TIMEOUT_MILLIS = 5000L;

  // The block limit of the vanilla /fill command.
  public static final int MAX_BLOCKS_PER_REQUEST = 32768;
  public static final int MAX_LOADED_CHUNKS_PER_REQUEST = 16;

  private CoopProtocol() {}
}
