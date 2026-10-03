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

package de.markusbordihn.clientruntimeinterfacetoolkit.network;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionAccessScope;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class SessionRegistry {

  public static final int MAX_SESSIONS = 8;
  public static final int MAX_UNAUTHENTICATED_BROWSER_SESSIONS = 2;

  private final Map<String, Session> sessions = new ConcurrentHashMap<>();
  private final AtomicLong sessionCounter = new AtomicLong();

  private static boolean isUnauthenticatedBrowserSession(Session session) {
    return session.origin() != null && !session.isAuthenticated();
  }

  public String nextSessionId() {
    return "s" + this.sessionCounter.incrementAndGet();
  }

  public boolean register(Session session) {
    synchronized (this.sessions) {
      if (this.sessions.size() >= MAX_SESSIONS) {
        return false;
      }

      if (isUnauthenticatedBrowserSession(session)
          && this.sessions.values().stream()
                  .filter(SessionRegistry::isUnauthenticatedBrowserSession)
                  .count()
              >= MAX_UNAUTHENTICATED_BROWSER_SESSIONS) {
        return false;
      }

      this.sessions.put(session.id(), session);
      return true;
    }
  }

  public void remove(String sessionId) {
    this.sessions.remove(sessionId);
  }

  public int size() {
    return this.sessions.size();
  }

  public Collection<Session> sessions() {
    return List.copyOf(this.sessions.values());
  }

  public int closeGranted(String origin) {
    int closed = 0;
    for (Session session : this.sessions()) {
      if (session.accessScope() == SessionAccessScope.OBSERVING
          && origin.equals(session.origin())) {
        this.sessions.remove(session.id());
        session.close();
        closed++;
      }
    }

    return closed;
  }

  public void closeAll() {
    for (Session session : this.sessions()) {
      session.close();
    }
    this.sessions.clear();
  }
}
