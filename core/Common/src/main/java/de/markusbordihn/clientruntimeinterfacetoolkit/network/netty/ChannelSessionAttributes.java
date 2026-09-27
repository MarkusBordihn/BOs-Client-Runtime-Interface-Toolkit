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

package de.markusbordihn.clientruntimeinterfacetoolkit.network.netty;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.OriginAdmission;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.Session;
import io.netty.util.AttributeKey;

public final class ChannelSessionAttributes {

  public static final AttributeKey<Session> SESSION =
      AttributeKey.valueOf(Constants.MOD_PREFIX + "session");
  public static final AttributeKey<Boolean> HEADER_AUTHENTICATED =
      AttributeKey.valueOf(Constants.MOD_PREFIX + "headerAuthenticated");
  public static final AttributeKey<String> ORIGIN =
      AttributeKey.valueOf(Constants.MOD_PREFIX + "origin");
  public static final AttributeKey<OriginAdmission> ORIGIN_ADMISSION =
      AttributeKey.valueOf(Constants.MOD_PREFIX + "originAdmission");

  private ChannelSessionAttributes() {}
}
