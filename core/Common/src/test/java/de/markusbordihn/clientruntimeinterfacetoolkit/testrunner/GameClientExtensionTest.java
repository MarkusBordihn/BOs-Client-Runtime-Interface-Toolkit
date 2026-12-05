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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session.SessionUnavailableException;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.ConnectionClosedException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.mockito.Mockito;
import org.opentest4j.TestAbortedException;

class GameClientExtensionTest {

  private static final String LOST_REQUEST = "The request state.player.get got no answer";

  private final Map<Object, Object> rootValues = new HashMap<>();
  private final ExtensionContext root = Mockito.mock(ExtensionContext.class);

  GameClientExtensionTest() {
    ExtensionContext.Store rootStore = Mockito.mock(ExtensionContext.Store.class);
    Mockito.doAnswer(
            invocation -> this.rootValues.put(invocation.getArgument(0), invocation.getArgument(1)))
        .when(rootStore)
        .put(Mockito.any(), Mockito.any());
    Mockito.when(rootStore.get(Mockito.any(), Mockito.eq(String.class)))
        .thenAnswer(invocation -> this.rootValues.get(invocation.getArgument(0)));
    Mockito.when(this.root.getStore(Mockito.any())).thenReturn(rootStore);
  }

  private static RuntimeException lostConnection() {
    return new IllegalStateException(
        LOST_REQUEST + "\nwithin 30 s.", new ConnectionClosedException("The client went away."));
  }

  private ExtensionContext classContext(Throwable failure) {
    ExtensionContext context = Mockito.mock(ExtensionContext.class);
    Mockito.when(context.getRoot()).thenReturn(this.root);
    Mockito.when(context.getExecutionException()).thenReturn(Optional.ofNullable(failure));
    Mockito.when(context.getTestMethod()).thenReturn(Optional.empty());
    Mockito.doReturn(GameClientExtensionTest.class).when(context).getRequiredTestClass();
    return context;
  }

  private ConditionEvaluationResult nextClassCondition(GameClientExtension extension) {
    return extension.evaluateExecutionCondition(this.classContext(null));
  }

  private ConditionEvaluationResult nextAttachedClassCondition() {
    return this.nextClassCondition(GameClientExtension.attachIfAvailable());
  }

  @Test
  @DisplayName("A lost client skips the later test classes and names the first line of the reason")
  void lostClientSkipsTheLaterTestClasses() {
    GameClientExtension.attachIfAvailable().afterAll(this.classContext(lostConnection()));

    ConditionEvaluationResult condition = this.nextAttachedClassCondition();

    Assertions.assertTrue(condition.isDisabled());
    Assertions.assertEquals(
        Optional.of("The client was lost: " + LOST_REQUEST), condition.getReason());
  }

  @Test
  @DisplayName("A client that failed to start counts as lost")
  void clientThatFailedToStartCountsAsLost() {
    GameClientExtension.attachIfAvailable()
        .afterAll(this.classContext(new SessionUnavailableException("The client failed to start")));

    Assertions.assertTrue(this.nextAttachedClassCondition().isDisabled());
  }

  @Test
  @DisplayName("A failed assertion or an aborted test does not count as a lost client")
  void failedAssertionOrAbortDoesNotCountAsLostClient() {
    GameClientExtension.attachIfAvailable()
        .afterAll(this.classContext(new AssertionError("expected: 1 but was: 2")));
    GameClientExtension.attachIfAvailable()
        .afterAll(
            this.classContext(
                new TestAbortedException(
                    "Skipped", new ConnectionClosedException("The client went away."))));

    Assertions.assertFalse(this.nextAttachedClassCondition().isDisabled());
  }

  @Test
  @DisplayName("A client of its own skips only the tests of its own extension")
  void ownClientSkipsOnlyItsOwnTests() {
    GameClientExtension ownClient = GameClientExtension.of(GameClient.attach());

    ownClient.afterAll(this.classContext(lostConnection()));

    Assertions.assertTrue(this.nextClassCondition(ownClient).isDisabled());
    Assertions.assertFalse(this.nextAttachedClassCondition().isDisabled());
  }
}
