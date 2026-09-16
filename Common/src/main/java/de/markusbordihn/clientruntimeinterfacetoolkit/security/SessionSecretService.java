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

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class SessionSecretService {

  private final List<Consumer<SessionSecret>> rotationListeners = new CopyOnWriteArrayList<>();

  private volatile SessionSecret secret;

  public SessionSecretService() {
    this(SessionSecret.generate());
  }

  public SessionSecretService(SessionSecret secret) {
    this.secret = Objects.requireNonNull(secret, "secret");
  }

  public SessionSecret current() {
    return this.secret;
  }

  public boolean matches(String candidate) {
    return this.secret.matches(candidate);
  }

  public SessionSecret rotate() {
    SessionSecret rotated = SessionSecret.generate();
    this.secret = rotated;
    for (Consumer<SessionSecret> listener : this.rotationListeners) {
      listener.accept(rotated);
    }

    return rotated;
  }

  public void onRotated(Consumer<SessionSecret> listener) {
    this.rotationListeners.add(Objects.requireNonNull(listener, "listener"));
  }

  @Override
  public String toString() {
    return "SessionSecretService[secret hidden]";
  }
}
