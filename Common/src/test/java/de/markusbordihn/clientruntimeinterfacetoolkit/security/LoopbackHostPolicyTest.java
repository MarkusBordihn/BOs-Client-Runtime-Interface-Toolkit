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

package de.markusbordihn.clientruntimeinterfacetoolkit.security;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LoopbackHostPolicyTest {

  private static final int PORT = 25599;

  private final LoopbackHostPolicy policy = new LoopbackHostPolicy(PORT);

  @Test
  @DisplayName("Loopback authorities carrying the bound port are accepted")
  void loopbackAuthoritiesCarryingTheBoundPortAreAccepted() {
    Assertions.assertTrue(this.policy.allowed("127.0.0.1:25599"));
    Assertions.assertTrue(this.policy.allowed("localhost:25599"));
    Assertions.assertTrue(this.policy.allowed("LocalHost:25599"));
    Assertions.assertTrue(this.policy.allowed("[::1]:25599"));
    Assertions.assertTrue(this.policy.allowed("  127.0.0.1:25599  "));
  }

  @Test
  @DisplayName("Loopback authorities without a port are accepted")
  void loopbackAuthoritiesWithoutAPortAreAccepted() {
    Assertions.assertTrue(this.policy.allowed("127.0.0.1"));
    Assertions.assertTrue(this.policy.allowed("localhost"));
    Assertions.assertTrue(this.policy.allowed("[::1]"));
  }

  @Test
  @DisplayName("A loopback name carrying a foreign port is refused")
  void loopbackNameCarryingAForeignPortIsRefused() {
    Assertions.assertFalse(this.policy.allowed("127.0.0.1:25600"));
    Assertions.assertFalse(this.policy.allowed("localhost:80"));
    Assertions.assertFalse(this.policy.allowed("[::1]:80"));
    Assertions.assertFalse(this.policy.allowed("127.0.0.1:025599"));
  }

  @Test
  @DisplayName("A name that only resolves to loopback is refused")
  void nameThatOnlyResolvesToLoopbackIsRefused() {
    Assertions.assertFalse(this.policy.allowed("evil.example:25599"));
    Assertions.assertFalse(this.policy.allowed("evil.example"));
    Assertions.assertFalse(this.policy.allowed("127.0.0.1.nip.io:25599"));
    Assertions.assertFalse(this.policy.allowed("localhost.evil.example:25599"));
  }

  @Test
  @DisplayName("A missing or blank host is refused")
  void missingOrBlankHostIsRefused() {
    Assertions.assertFalse(this.policy.allowed(null));
    Assertions.assertFalse(this.policy.allowed(""));
    Assertions.assertFalse(this.policy.allowed("   "));
  }

  @Test
  @DisplayName("A malformed authority is refused")
  void malformedAuthorityIsRefused() {
    Assertions.assertFalse(this.policy.allowed("127.0.0.1:"));
    Assertions.assertFalse(this.policy.allowed("127.0.0.1:abc"));
    Assertions.assertFalse(this.policy.allowed(":25599"));
    Assertions.assertFalse(this.policy.allowed("::1"));
    Assertions.assertFalse(this.policy.allowed("[::1"));
    Assertions.assertFalse(this.policy.allowed("[::1]extra"));
    Assertions.assertFalse(this.policy.allowed("127.0.0.1:25599:1"));
    Assertions.assertFalse(this.policy.allowed("user@127.0.0.1:25599"));
    Assertions.assertFalse(this.policy.allowed("127.0.0.1:25599/path"));
  }
}
