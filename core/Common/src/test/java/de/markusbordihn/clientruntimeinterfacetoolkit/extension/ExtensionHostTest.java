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

package de.markusbordihn.clientruntimeinterfacetoolkit.extension;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractResponses;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilitySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilityStability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.RequiredEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CapabilityDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.Contributor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ExtensionEventDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunNote;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ExtensionHostTest {

  private static final String MOD_ID = "sample_addon";
  private static final Capability CORE_CAPABILITY = capability("status.get");
  private static final Capability EXTENSION_CAPABILITY = capability("sample_addon.ping");
  private static final RunDescriptor RUN =
      new RunDescriptor("run-1", "sample run", List.of(), "session-1", Instant.EPOCH);

  private CapabilityRegistry capabilityRegistry;
  private CommandDispatcher commandDispatcher;

  private static Capability capability(String id) {
    return new Capability(
        id,
        "1.0",
        CapabilityStability.EXPERIMENTAL,
        RequiredEnvironment.ANY,
        SubjectScope.SELF,
        CapabilitySource.CLIENT);
  }

  private static CommandHandler handler(boolean allowsUnauthenticatedSession) {
    return new CommandHandler() {
      @Override
      public Capability capability() {
        return CORE_CAPABILITY;
      }

      @Override
      public CommandResult handle(CommandContext context, JsonObject params) {
        return CommandResult.ok(new JsonObject());
      }

      @Override
      public boolean allowsUnauthenticatedSession() {
        return allowsUnauthenticatedSession;
      }
    };
  }

  private static ExtensionHost host(ToolkitExtension... extensions) {
    return new ExtensionHost(
        List.of(extensions), ToolkitConfig.DEFAULT, new ClientTaskExecutor(), Path.of("config"));
  }

  private static ExtensionCommand command(String id) {
    return new ExtensionCommand(CommandContract.of(id, "Answers."), handler(false));
  }

  @BeforeEach
  void setUp() {
    this.capabilityRegistry = new CapabilityRegistry();
    this.capabilityRegistry.register(CORE_CAPABILITY);
    this.commandDispatcher = new CommandDispatcher(new AccessPolicy(this.capabilityRegistry));
    this.commandDispatcher.register(CommandContract.of("status.get", "Reads."), handler(false));
  }

  @Test
  @DisplayName("Commands and capabilities of an extension name the extension as contributor")
  void contributionsNameTheirContributor() {
    ToolkitExtension extension =
        new SampleExtension(MOD_ID) {
          @Override
          public List<Capability> capabilities(ExtensionContext context) {
            return List.of(EXTENSION_CAPABILITY);
          }

          @Override
          public List<ExtensionCommand> commands(ExtensionContext context) {
            return List.of(command("sample_addon.ping"));
          }
        };

    this.install(extension);

    CommandDescriptor installed =
        this.commandDispatcher.describe().stream()
            .filter(descriptor -> descriptor.contract().command().equals("sample_addon.ping"))
            .findFirst()
            .orElseThrow();
    Assertions.assertEquals(Contributor.extension(MOD_ID), installed.contributor());
    Assertions.assertTrue(
        this.capabilityRegistry
            .describe()
            .contains(
                new CapabilityDescriptor(EXTENSION_CAPABILITY, Contributor.extension(MOD_ID))));
  }

  @Test
  @DisplayName("The contract names the contributor of an extension command only")
  void contractNamesTheContributorOfExtensionCommands() {
    this.install(new CommandExtension(MOD_ID, MOD_ID, "sample_addon.ping"));

    JsonObject contract =
        ContractResponses.contract(
            this.commandDispatcher.describe(), this.capabilityRegistry.describe());

    Assertions.assertEquals(
        Contributor.extension(MOD_ID).wireName(),
        this.describedCommand(contract, "sample_addon.ping").get("contributedBy").getAsString());
    Assertions.assertFalse(this.describedCommand(contract, "status.get").has("contributedBy"));
    Assertions.assertEquals(
        Contributor.CORE.wireName(),
        contract.getAsJsonObject("conventions").get("contributedBy").getAsString());
  }

  @Test
  @DisplayName("A set OBS setting counts as unclaimed until an extension claims it")
  void obsSettingIsUnclaimedWithoutAnExtension() {
    Properties properties = new Properties();
    properties.setProperty(ExtensionHost.OBS_WEBSOCKET_URL, "ws://127.0.0.1:4455");
    ToolkitConfig config = new ToolkitConfig(properties);
    ToolkitExtension claiming =
        new SampleExtension(MOD_ID) {
          @Override
          public Set<String> claimedConfigKeys() {
            return Set.of(ExtensionHost.OBS_WEBSOCKET_URL);
          }
        };

    Assertions.assertTrue(host().isUnclaimed(config, ExtensionHost.OBS_WEBSOCKET_URL));
    Assertions.assertFalse(host(claiming).isUnclaimed(config, ExtensionHost.OBS_WEBSOCKET_URL));
    Assertions.assertFalse(
        host().isUnclaimed(ToolkitConfig.DEFAULT, ExtensionHost.OBS_WEBSOCKET_URL));
  }

  @Test
  @DisplayName("A command outside the extension's prefix is ignored")
  void commandOutsideThePrefixIsIgnored() {
    this.install(new CommandExtension(MOD_ID, MOD_ID, "other_addon.ping", "sample_addon"));

    Assertions.assertFalse(this.commandDispatcher.commands().contains("other_addon.ping"));
    Assertions.assertFalse(this.commandDispatcher.commands().contains("sample_addon"));
  }

  @Test
  @DisplayName("An extension cannot claim a namespace of the toolkit or of another extension")
  void takenPrefixIsRefused() {
    this.install(
        new CommandExtension(MOD_ID, "status", "status.extra"),
        new CommandExtension("first_addon", "shared", "shared.first"),
        new CommandExtension("second_addon", "shared", "shared.second"));

    Assertions.assertFalse(this.commandDispatcher.commands().contains("status.extra"));
    Assertions.assertTrue(this.commandDispatcher.commands().contains("shared.first"));
    Assertions.assertFalse(this.commandDispatcher.commands().contains("shared.second"));
  }

  @Test
  @DisplayName("A read only toolkit installs no extension command or capability")
  void readOnlyInstallsNoExtensionCommand() {
    ToolkitExtension extension =
        new SampleExtension(MOD_ID) {
          @Override
          public List<Capability> capabilities(ExtensionContext context) {
            return List.of(EXTENSION_CAPABILITY);
          }

          @Override
          public List<ExtensionCommand> commands(ExtensionContext context) {
            return List.of(command("sample_addon.ping"));
          }
        };
    ToolkitConfig readOnly =
        ToolkitConfig.DEFAULT.with(ConfigKey.CONTROL_ACCESS, ControlAccess.NONE.wireName());

    new ExtensionHost(List.of(extension), readOnly, new ClientTaskExecutor(), Path.of("config"))
        .installCommands(this.commandDispatcher, this.capabilityRegistry);

    Assertions.assertFalse(this.commandDispatcher.commands().contains("sample_addon.ping"));
    Assertions.assertFalse(this.capabilityRegistry.find("sample_addon.ping").isPresent());
  }

  @Test
  @DisplayName("An extension command that skips authentication is refused")
  void unauthenticatedCommandIsRefused() {
    ToolkitExtension extension =
        new SampleExtension(MOD_ID) {
          @Override
          public List<ExtensionCommand> commands(ExtensionContext context) {
            CommandContract contract = CommandContract.of("sample_addon.open", "Opens.");
            return List.of(new ExtensionCommand(contract, handler(true)));
          }
        };

    this.install(extension);

    Assertions.assertFalse(this.commandDispatcher.commands().contains("sample_addon.open"));
  }

  @Test
  @DisplayName("A failing contribution leaves the other extensions installed")
  void failingContributionIsContained() {
    ToolkitExtension failing =
        new SampleExtension("failing_addon") {
          @Override
          public List<ExtensionCommand> commands(ExtensionContext context) {
            throw new IllegalStateException("broken");
          }
        };

    this.install(failing, new CommandExtension(MOD_ID, MOD_ID, "sample_addon.ping"));

    Assertions.assertTrue(this.commandDispatcher.commands().contains("sample_addon.ping"));
  }

  @Test
  @DisplayName("A failing run lifecycle listener neither breaks the run nor the other listeners")
  void failingListenerIsContained() {
    List<RunStatus> endings = new ArrayList<>();
    ToolkitExtension failing =
        new SampleExtension("failing_addon") {
          @Override
          public RunLifecycleListener runLifecycleListener(ExtensionContext context) {
            return new RunLifecycleListener() {
              @Override
              public void runEnded(RunDescriptor descriptor, RunStatus status) {
                throw new IllegalStateException("broken");
              }
            };
          }
        };
    ToolkitExtension recording =
        new SampleExtension(MOD_ID) {
          @Override
          public RunLifecycleListener runLifecycleListener(ExtensionContext context) {
            return new RunLifecycleListener() {
              @Override
              public void runEnded(RunDescriptor descriptor, RunStatus status) {
                endings.add(status);
              }
            };
          }
        };
    ExtensionHost host = host(failing, recording);

    Assertions.assertDoesNotThrow(() -> host.runEnded(RUN, RunStatus.PASS));
    Assertions.assertEquals(List.of(RunStatus.PASS), endings);
  }

  @Test
  @DisplayName("A client tick hook that throws is turned off")
  void failingTickHookIsTurnedOff() {
    AtomicInteger calls = new AtomicInteger();
    ToolkitExtension extension =
        new SampleExtension(MOD_ID) {
          @Override
          public ClientTickHook clientTickHook(ExtensionContext context) {
            return () -> {
              calls.incrementAndGet();
              throw new IllegalStateException("broken");
            };
          }
        };
    ExtensionHost host = host(extension);

    host.runClientTickHooks();
    host.runClientTickHooks();

    Assertions.assertEquals(1, calls.get());
  }

  @Test
  @DisplayName("A render frame hook receives the partial tick and is turned off when it throws")
  void renderFrameHookReceivesThePartialTick() {
    List<Float> partialTicks = new ArrayList<>();
    ToolkitExtension extension =
        new SampleExtension(MOD_ID) {
          @Override
          public RenderFrameHook renderFrameHook(ExtensionContext context) {
            return partialTick -> {
              partialTicks.add(partialTick);
              throw new IllegalStateException("broken");
            };
          }
        };
    ExtensionHost host = host(extension);

    host.runRenderFrameHooks(0.25F);
    host.runRenderFrameHooks(0.5F);

    Assertions.assertEquals(List.of(0.25F), partialTicks);
  }

  @Test
  @DisplayName("A render frame hook hears the frame end, even after a start that threw")
  void renderFrameHookHearsTheFrameEnd() {
    List<String> heard = new ArrayList<>();
    ToolkitExtension extension =
        new SampleExtension(MOD_ID) {
          @Override
          public RenderFrameHook renderFrameHook(ExtensionContext context) {
            return new RenderFrameHook() {
              @Override
              public void renderFrameStarting(float partialTick) {
                heard.add("start");
                if (partialTick > 0.5F) {
                  throw new IllegalStateException("broken");
                }
              }

              @Override
              public void renderFrameEnded() {
                heard.add("end");
              }
            };
          }
        };
    ExtensionHost host = host(extension);

    host.runRenderFrameHooks(0.25F);
    host.runRenderFrameEndHooks();
    host.runRenderFrameHooks(0.75F);
    host.runRenderFrameEndHooks();

    Assertions.assertEquals(List.of("start", "end", "start", "end"), heard);
  }

  @Test
  @DisplayName("A render frame hook whose frame end throws is turned off")
  void failingFrameEndIsTurnedOff() {
    AtomicInteger starts = new AtomicInteger();
    ToolkitExtension extension =
        new SampleExtension(MOD_ID) {
          @Override
          public RenderFrameHook renderFrameHook(ExtensionContext context) {
            return new RenderFrameHook() {
              @Override
              public void renderFrameStarting(float partialTick) {
                starts.incrementAndGet();
              }

              @Override
              public void renderFrameEnded() {
                throw new IllegalStateException("broken");
              }
            };
          }
        };
    ExtensionHost host = host(extension);

    host.runRenderFrameHooks(0.25F);
    host.runRenderFrameEndHooks();
    host.runRenderFrameHooks(0.5F);

    Assertions.assertEquals(1, starts.get());
  }

  @Test
  @DisplayName("A toolkit lifecycle listener hears of closed sessions and of the stop")
  void toolkitLifecycleListenerHearsSessionEndAndStop() {
    List<String> heard = new ArrayList<>();
    ToolkitExtension extension =
        new SampleExtension(MOD_ID) {
          @Override
          public ToolkitLifecycleListener toolkitLifecycleListener(ExtensionContext context) {
            return new ToolkitLifecycleListener() {
              @Override
              public void sessionClosed(String sessionId) {
                heard.add(sessionId);
              }

              @Override
              public void toolkitStopping() {
                heard.add("stopping");
              }
            };
          }
        };
    ExtensionHost host = host(extension);

    host.sessionClosed("session-1");
    host.toolkitStopping();

    Assertions.assertEquals(List.of("session-1", "stopping"), heard);
  }

  @Test
  @DisplayName("An extension runs commands through the dispatcher once the host is connected")
  void commandRunnerUsesTheDispatcher() {
    AtomicReference<ExtensionContext> captured = new AtomicReference<>();
    ExtensionHost host = host(new ContextCapturingExtension(captured));
    CommandContext commandContext = CommandFixtures.context();
    commandContext.session().markAuthenticated();

    CommandResult beforeConnect =
        captured.get().commandRunner().run(commandContext, "status.get", null);
    host.connect(this.commandDispatcher, (run, note) -> true);
    CommandResult unknown =
        captured.get().commandRunner().run(commandContext, "missing.command", null);

    Assertions.assertEquals(
        ApiErrorCode.INTERNAL,
        CommandFixtures.errorCodeOf(beforeConnect));
    Assertions.assertInstanceOf(
        CommandResult.Ok.class,
        captured.get().commandRunner().run(commandContext, "status.get", null));
    Assertions.assertNotEquals(
        ApiErrorCode.INTERNAL,
        CommandFixtures.errorCodeOf(unknown));
  }

  @Test
  @DisplayName("A run note names the extension and refuses a note without a name")
  void runNoteNamesTheExtension() {
    AtomicReference<ExtensionContext> captured = new AtomicReference<>();
    ExtensionHost host = host(new ContextCapturingExtension(captured));
    List<RunNote> notes = new ArrayList<>();
    host.connect(
        this.commandDispatcher,
        (run, note) -> {
          notes.add(note);
          return run.equals(RUN);
        });
    JsonObject data = new JsonObject();
    data.addProperty("frames", 3);

    Assertions.assertTrue(captured.get().runNotes().add(RUN, "stats", data));
    Assertions.assertFalse(captured.get().runNotes().add(RUN, " ", data));
    data.addProperty("frames", 4);

    Assertions.assertEquals(1, notes.size());
    Assertions.assertEquals(Contributor.extension(MOD_ID), notes.get(0).contributor());
    Assertions.assertEquals("stats", notes.get(0).name());
    Assertions.assertEquals(3, notes.get(0).data().get("frames").getAsInt());
  }

  private JsonObject describedCommand(JsonObject contract, String command) {
    for (JsonElement described : contract.getAsJsonArray("commands")) {
      if (described.getAsJsonObject().get("command").getAsString().equals(command)) {
        return described.getAsJsonObject();
      }
    }
    return Assertions.fail("The contract does not describe " + command);
  }

  @Test
  @DisplayName("A declared event is published under the prefix while something listens")
  void declaredEventIsPublishedWhileListening() {
    EventExtension extension = new EventExtension(MOD_ID, MOD_ID, "done");
    ExtensionHost host = host(extension);
    JsonObject data = new JsonObject();
    data.addProperty("hand", "bone");

    Assertions.assertFalse(extension.publisher().publish("done", data));
    host.connectEvents(() -> true);
    Assertions.assertTrue(extension.publisher().publish("done", data));
    Assertions.assertFalse(extension.publisher().publish("unknown", data));
    data.addProperty("hand", "drowned");

    List<ToolkitEvent> events = host.drainEvents(7L, 42L);
    Assertions.assertEquals(1, events.size());
    Assertions.assertEquals(EventName.EXTENSION_EVENT, events.get(0).name());
    Assertions.assertEquals("sample_addon.done", events.get(0).wireName());
    Assertions.assertEquals(7L, events.get(0).sequence());
    Assertions.assertEquals("bone", events.get(0).data().get("hand").getAsString());
    Assertions.assertTrue(host.drainEvents(8L, 43L).isEmpty());
  }

  @Test
  @DisplayName("An event with too much data or beyond the queue limit is dropped")
  void oversizedOrOverflowingEventIsDropped() {
    EventExtension extension = new EventExtension(MOD_ID, MOD_ID, "done");
    ExtensionHost host = host(extension);
    host.connectEvents(() -> true);
    JsonObject oversized = new JsonObject();
    oversized.addProperty("text", "x".repeat(ExtensionHost.MAX_EVENT_DATA_LENGTH));

    Assertions.assertFalse(extension.publisher().publish("done", oversized));
    for (int i = 0; i < ExtensionHost.MAX_QUEUED_EVENTS; i++) {
      Assertions.assertTrue(extension.publisher().publish("done", new JsonObject()));
    }
    Assertions.assertFalse(extension.publisher().publish("done", new JsonObject()));
    Assertions.assertEquals(ExtensionHost.MAX_QUEUED_EVENTS, host.drainEvents(1L, null).size());
  }

  @Test
  @DisplayName("Events with an invalid name, a core prefix or a taken prefix are ignored")
  void invalidEventDeclarationsAreIgnored() {
    EventExtension valid = new EventExtension(MOD_ID, MOD_ID, "done", "Bad Name", "hand.pointed");
    EventExtension corePrefix = new EventExtension("other_addon", "player", "mood");
    EventExtension takenPrefix = new EventExtension("third_addon", MOD_ID, "taken");

    ExtensionHost host = host(valid, corePrefix, takenPrefix);

    Assertions.assertEquals(
        List.of(
            new ExtensionEventDescriptor("sample_addon.done", Contributor.extension(MOD_ID)),
            new ExtensionEventDescriptor(
                "sample_addon.hand.pointed", Contributor.extension(MOD_ID))),
        host.declaredEvents());
    Assertions.assertTrue(host.isDeclaredEvent("sample_addon.hand.pointed"));
    Assertions.assertFalse(host.isDeclaredEvent("player.mood"));
    Assertions.assertFalse(host.isDeclaredEvent("sample_addon.taken"));
    host.connectEvents(() -> true);
    Assertions.assertFalse(takenPrefix.publisher().publish("taken", new JsonObject()));
  }

  @Test
  @DisplayName("The contract lists a declared event with its contributor")
  void contractListsDeclaredEvents() {
    ExtensionHost host = host(new EventExtension(MOD_ID, MOD_ID, "done"));

    JsonObject contract =
        ContractResponses.contract(
            this.commandDispatcher.describe(),
            this.capabilityRegistry.describe(),
            host.declaredEvents());

    JsonObject described = null;
    for (JsonElement event : contract.getAsJsonArray("events")) {
      if (event.getAsJsonObject().get("name").getAsString().equals("sample_addon.done")) {
        described = event.getAsJsonObject();
      }
    }
    Assertions.assertNotNull(described);
    Assertions.assertEquals("extension", described.get("family").getAsString());
    Assertions.assertEquals(
        Contributor.extension(MOD_ID).wireName(), described.get("contributedBy").getAsString());
  }

  private void install(ToolkitExtension... extensions) {
    host(extensions).installCommands(this.commandDispatcher, this.capabilityRegistry);
  }

  private static class SampleExtension implements ToolkitExtension {

    private final String modId;

    SampleExtension(String modId) {
      this.modId = modId;
    }

    @Override
    public String modId() {
      return this.modId;
    }
  }

  private static final class ContextCapturingExtension extends SampleExtension {

    private final AtomicReference<ExtensionContext> captured;

    ContextCapturingExtension(AtomicReference<ExtensionContext> captured) {
      super(MOD_ID);
      this.captured = captured;
    }

    @Override
    public ClientTickHook clientTickHook(ExtensionContext context) {
      this.captured.set(context);
      return ClientTickHook.NONE;
    }
  }

  private static final class CommandExtension extends SampleExtension {

    private final String commandPrefix;
    private final List<String> commandIds;

    CommandExtension(String modId, String commandPrefix, String... commandIds) {
      super(modId);
      this.commandPrefix = commandPrefix;
      this.commandIds = List.of(commandIds);
    }

    @Override
    public String commandPrefix() {
      return this.commandPrefix;
    }

    @Override
    public List<ExtensionCommand> commands(ExtensionContext context) {
      return this.commandIds.stream().map(ExtensionHostTest::command).toList();
    }
  }

  private static final class EventExtension extends SampleExtension {

    private final String commandPrefix;
    private final Set<String> events;
    private final AtomicReference<ExtensionContext> captured = new AtomicReference<>();

    EventExtension(String modId, String commandPrefix, String... events) {
      super(modId);
      this.commandPrefix = commandPrefix;
      this.events = Set.of(events);
    }

    EventPublisher publisher() {
      return this.captured.get().eventPublisher();
    }

    @Override
    public String commandPrefix() {
      return this.commandPrefix;
    }

    @Override
    public Set<String> events() {
      return this.events;
    }

    @Override
    public ClientTickHook clientTickHook(ExtensionContext context) {
      this.captured.set(context);
      return ClientTickHook.NONE;
    }
  }
}
