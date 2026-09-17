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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Objects;

public record PairingRequest(String pairingId, String origin, String code, Instant expiresAt) {

  public PairingRequest {
    Objects.requireNonNull(pairingId, "pairingId");
    Objects.requireNonNull(origin, "origin");
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(expiresAt, "expiresAt");
  }

  public boolean livesAt(Instant moment) {
    return moment.isBefore(this.expiresAt);
  }

  public boolean matches(String candidateCode) {
    if (candidateCode == null) {
      return false;
    }

    return MessageDigest.isEqual(
        this.code.getBytes(StandardCharsets.UTF_8), candidateCode.getBytes(StandardCharsets.UTF_8));
  }

  @Override
  public String toString() {
    return "PairingRequest[pairingId="
        + this.pairingId
        + ", origin="
        + this.origin
        + ", expiresAt="
        + this.expiresAt
        + ", code hidden]";
  }
}
