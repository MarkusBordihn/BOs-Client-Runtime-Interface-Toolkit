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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ObsAuthenticationTest {

  private static final String PASSWORD = "supersecretpassword";
  private static final String SALT = "lM1GncleQOaCu9lT1yeUZhFYnqhsLLP1G5lAGo3ixaI=";
  private static final String CHALLENGE = "+IxH4CnCiqpX1rM9scsNynZzbOe4KhDeYcTNS3PDaeY=";

  @Test
  @DisplayName("The authentication string follows the obs-websocket 5 recipe")
  void authenticationStringFollowsTheRecipe() {
    Assertions.assertEquals(
        "1Ct943GAT+6YQUUX47Ia/ncufilbe6+oD6lY+5kaCu4=",
        ObsAuthentication.authenticationString(PASSWORD, SALT, CHALLENGE));
  }

  @Test
  @DisplayName("A different challenge yields a different authentication string")
  void differentChallengeYieldsDifferentString() {
    Assertions.assertNotEquals(
        ObsAuthentication.authenticationString(PASSWORD, SALT, CHALLENGE),
        ObsAuthentication.authenticationString(PASSWORD, SALT, SALT));
  }

  @Test
  @DisplayName("Without a password no authentication string is built")
  void withoutAPasswordNoStringIsBuilt() {
    Assertions.assertEquals("", ObsAuthentication.authenticationString("", SALT, CHALLENGE));
    Assertions.assertEquals("", ObsAuthentication.authenticationString(null, SALT, CHALLENGE));
  }

  @Test
  @DisplayName("A hello without salt or challenge yields no authentication string")
  void helloWithoutSaltOrChallengeYieldsNoString() {
    Assertions.assertEquals("", ObsAuthentication.authenticationString(PASSWORD, null, CHALLENGE));
    Assertions.assertEquals("", ObsAuthentication.authenticationString(PASSWORD, SALT, null));
  }
}
