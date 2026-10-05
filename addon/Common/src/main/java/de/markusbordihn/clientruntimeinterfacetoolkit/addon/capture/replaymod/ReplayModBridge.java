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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.replaymod;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.Optional;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ReplayModBridge implements ReplayModRecorder {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final String RECORDING_CLASS_NAME = "com.replaymod.recording.ReplayModRecording";
  private static final String INSTANCE_FIELD = "instance";
  private static final String CONNECTION_EVENT_HANDLER_METHOD = "getConnectionEventHandler";
  private static final String PACKET_LISTENER_METHOD = "getPacketListener";
  private static final String ADD_MARKER_METHOD = "addMarker";

  private final Object recordingMod;
  private final MethodHandle connectionEventHandler;
  private final MethodHandle packetListener;
  private final MethodHandle addMarker;

  private volatile String failure;

  private ReplayModBridge(
      Object recordingMod,
      MethodHandle connectionEventHandler,
      MethodHandle packetListener,
      MethodHandle addMarker) {
    this.recordingMod = recordingMod;
    this.connectionEventHandler = connectionEventHandler;
    this.packetListener = packetListener;
    this.addMarker = addMarker;
  }

  public static Optional<ReplayModBridge> discover() {
    Class<?> recordingClass;
    try {
      recordingClass =
          Class.forName(RECORDING_CLASS_NAME, false, ReplayModBridge.class.getClassLoader());
    } catch (ClassNotFoundException | LinkageError e) {
      return Optional.empty();
    }

    try {
      Object recordingMod = recordingClass.getField(INSTANCE_FIELD).get(null);
      if (recordingMod == null) {
        return Optional.empty();
      }

      MethodHandles.Lookup lookup = MethodHandles.lookup();
      Method handlerMethod = recordingClass.getMethod(CONNECTION_EVENT_HANDLER_METHOD);
      Method listenerMethod = handlerMethod.getReturnType().getMethod(PACKET_LISTENER_METHOD);
      Method markerMethod =
          listenerMethod.getReturnType().getMethod(ADD_MARKER_METHOD, String.class);

      return Optional.of(
          new ReplayModBridge(
              recordingMod,
              lookup.unreflect(handlerMethod),
              lookup.unreflect(listenerMethod),
              lookup.unreflect(markerMethod)));
    } catch (ReflectiveOperationException | LinkageError | SecurityException e) {
      log.warn("ReplayMod is installed but its recording API did not match.", e);

      return Optional.empty();
    }
  }

  @Override
  public boolean isRecording() {
    return this.listener() != null;
  }

  @Override
  public boolean addMarker(String label) {
    Object listener = this.listener();
    if (listener == null) {
      return false;
    }

    try {
      this.addMarker.invoke(listener, label);

      return true;
    } catch (Throwable throwable) {
      this.degrade(throwable);

      return false;
    }
  }

  @Override
  public String detail() {
    return this.failure;
  }

  private Object listener() {
    if (this.failure != null) {
      return null;
    }

    try {
      Object handler = this.connectionEventHandler.invoke(this.recordingMod);
      if (handler == null) {
        return null;
      }

      return this.packetListener.invoke(handler);
    } catch (Throwable throwable) {
      this.degrade(throwable);

      return null;
    }
  }

  private void degrade(Throwable throwable) {
    if (this.failure != null) {
      return;
    }

    this.failure = "The ReplayMod recording API failed: " + throwable;
    log.warn("ReplayMod could not be reached, the provider stays unavailable.", throwable);
  }
}
